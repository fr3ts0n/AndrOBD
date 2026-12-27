package com.fr3ts0n.prot;

import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class StreamHandlerTest
{
	/**
	 * Run handler on specified input until end of stream
	 *
	 * @param input characters to be received
	 * @return list of received telegrams
	 */
	private static List<String> receive(String input)
	{
		final List<String> received = new ArrayList<>();
		// always report available data, to let the handler read the end of stream (-1)
		ByteArrayInputStream in =
			new ByteArrayInputStream(input.getBytes(StandardCharsets.ISO_8859_1))
			{
				@Override
				public synchronized int available()
				{
					return 1;
				}
			};
		StreamHandler handler = new StreamHandler(in, new ByteArrayOutputStream());
		handler.setMessageHandler(new TelegramListener()
		{
			@Override
			public int handleTelegram(char[] buffer)
			{
				received.add(new String(buffer));
				return 1;
			}
		});
		// returns on end of stream
		handler.run();
		return received;
	}

	@Test
	void run_StopsAtEndOfStream()
	{
		assertEquals(Arrays.asList("4100", "4105"), receive("4100\r4105\r"));
	}

	/**
	 * Zero byte is not the end of stream, and not part of the message
	 * @Verifies AndrOBD/#374
	 */
	@Test
	void run_IgnoresZeroBytes()
	{
		assertEquals(Arrays.asList("4100", "4105"), receive("4100\r\00041\00005\r"));
	}

	/** input of an idle, or lost connection: never any data, but no error */
	private static InputStream idleInput()
	{
		return new ByteArrayInputStream(new byte[0]);
	}

	/** output of a lost connection: every send fails */
	private static OutputStream brokenOutput()
	{
		return new OutputStream()
		{
			@Override
			public void write(int b) throws IOException
			{
				throw new IOException("Broken pipe");
			}
		};
	}

	/**
	 * Start handler as daemon thread, to not block the tests if it does not stop
	 */
	private static Thread start(StreamHandler handler)
	{
		Thread thread = new Thread(handler);
		thread.setDaemon(true);
		thread.start();
		return thread;
	}

	/**
	 * Failed send has to end the receive loop, since the input of a lost
	 * connection may never report an error
	 * @Verifies AndrOBD/#371
	 */
	@Test
	void run_StopsAfterFailedSend() throws InterruptedException
	{
		StreamHandler handler = new StreamHandler(idleInput(), brokenOutput());
		Thread thread = start(handler);
		handler.writeTelegram("0100".toCharArray());
		thread.join(5000);
		assertFalse(thread.isAlive());
	}

	/**
	 * Receive loop has to end when the connection is closed, since the input
	 * of a closed connection may never report an error
	 * @Verifies AndrOBD/#371
	 */
	@Test
	void run_StopsOnRequest() throws InterruptedException
	{
		StreamHandler handler = new StreamHandler(idleInput(), new ByteArrayOutputStream());
		Thread thread = start(handler);
		thread.join(200);
		assertTrue(thread.isAlive());
		handler.stop();
		thread.join(5000);
		assertFalse(thread.isAlive());
	}

	/**
	 * New streams have to work after a failed send on the previous ones
	 * @Verifies AndrOBD/#371
	 */
	@Test
	void run_ContinuesWithNewStreams() throws InterruptedException
	{
		StreamHandler handler = new StreamHandler(idleInput(), brokenOutput());
		Thread thread = start(handler);
		handler.writeTelegram("0100".toCharArray());
		thread.join(5000);
		assertFalse(thread.isAlive());

		ByteArrayOutputStream out = new ByteArrayOutputStream();
		handler.setStreams(idleInput(), out);
		thread = start(handler);
		handler.writeTelegram("0100".toCharArray());
		thread.join(500);
		assertTrue(thread.isAlive());
		assertEquals("0100\r", out.toString());
		thread.interrupt();
	}
}
