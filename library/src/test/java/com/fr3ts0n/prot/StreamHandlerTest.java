package com.fr3ts0n.prot;

import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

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
}
