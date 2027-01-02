package com.fr3ts0n.ecu.prot.obd;

import com.fr3ts0n.ecu.EcuDataItem;
import com.fr3ts0n.pvs.PvChangeEvent;
import com.fr3ts0n.pvs.PvChangeListener;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.logging.Handler;
import java.util.logging.Level;
import java.util.logging.LogRecord;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ElmProtTest
	implements PvChangeListener
{
	static final ElmProt prot = new ElmProt();
	static final Object[] result = new Object[1];

	@Override
	public void pvChanged(PvChangeEvent event)
	{
		result[0] = event.getValue();
	}

	@Test
	void handleTelegram_MessageCount()
	{
		prot.setService(ObdProt.OBD_SVC_VEH_INFO);
		// PID message includes optional message counter
		prot.handleTelegram("490001F0000000>".toCharArray());

		// F0000000 -> PID's 1,2,3,4 set
		assertEquals(1, prot.getNextSupportedPid());
		assertEquals(2, prot.getNextSupportedPid());
		assertEquals(3, prot.getNextSupportedPid());
		assertEquals(4, prot.getNextSupportedPid());
		// PIDs repeat again
		// assertEquals(1, prot.getNextSupportedPid());
	}

	@Test
	void handleTelegram_NoMessageCount()
	{
		prot.setService(ObdProt.OBD_SVC_VEH_INFO);
		// PID message without optional message counter
		prot.handleTelegram("4900A5000000".toCharArray());

		// F0000000 -> PID's 1,3,6,8 set
		assertEquals(1, prot.getNextSupportedPid());
		assertEquals(3, prot.getNextSupportedPid());
		assertEquals(6, prot.getNextSupportedPid());
		assertEquals(8, prot.getNextSupportedPid());
		// PIDs repeat again
		// assertEquals(1, prot.getNextSupportedPid());
	}

	/**
	 * PID message with trailing padding response bytes
	 * - either from Adapter, or from vehicle OBD?
	 * @Verifies AndrOBD/#283
	 */
	@Test
	void handleTelegram_Clio2023_Data()
	{
		prot.setService(ObdProt.OBD_SVC_DATA);
		// PID message without optional message counter
		prot.handleTelegram("4100BE3EA817AA".toCharArray());
		// ensure, trailing padding bytes are detected and cut off
		// BE3EA817 -> PID's 1,3,4,5,6,7 ... set
		assertEquals(1, prot.getNextSupportedPid());
		assertEquals(3, prot.getNextSupportedPid());
		assertEquals(4, prot.getNextSupportedPid());
		assertEquals(5, prot.getNextSupportedPid());
		assertEquals(6, prot.getNextSupportedPid());
		assertEquals(7, prot.getNextSupportedPid());
		assertEquals(11, prot.getNextSupportedPid());
		assertEquals(12, prot.getNextSupportedPid());
		assertEquals(13, prot.getNextSupportedPid());
		assertEquals(14, prot.getNextSupportedPid());
		assertEquals(15, prot.getNextSupportedPid());
		assertEquals(17, prot.getNextSupportedPid());
		assertEquals(19, prot.getNextSupportedPid());
		assertEquals(21, prot.getNextSupportedPid());
		assertEquals(28, prot.getNextSupportedPid());
		assertEquals(30, prot.getNextSupportedPid());
		assertEquals(31, prot.getNextSupportedPid());
		// PIDs repeat again
		// assertEquals(1, prot.getNextSupportedPid());
	}

	/**
	 * PID message with trailing padding response bytes
	 * - either from Adapter, or from vehicle OBD?
	 * @Verifies AndrOBD/#283
	 */
	@Test
	void handleTelegram_Clio2023_VehicleInfo()
	{
		prot.setService(ObdProt.OBD_SVC_VEH_INFO);
		// PID message without optional message counter
		prot.handleTelegram("490055430280AA".toCharArray());
		// ensure, trailing padding bytes are detected and cut off
		// 55430280 -> PID's 2,4,6,8 ... set
		assertEquals(2, prot.getNextSupportedPid());
		assertEquals(4, prot.getNextSupportedPid());
		assertEquals(6, prot.getNextSupportedPid());
		assertEquals(8, prot.getNextSupportedPid());
		assertEquals(10, prot.getNextSupportedPid());
		assertEquals(15, prot.getNextSupportedPid());
		assertEquals(16, prot.getNextSupportedPid());
		assertEquals(23, prot.getNextSupportedPid());
		assertEquals(25, prot.getNextSupportedPid());
		// PIDs repeat again
		// assertEquals(1, prot.getNextSupportedPid());
	}

	@Test
	void handleTelegram_Vin_ISO_Multiline()
	{
		EcuDataItem itm = prot.dataItems.getPidDataItems(0x09, 0x02).get(1);
		itm.pv.addPvChangeListener(this);

		prot.setService(ObdProt.OBD_SVC_VEH_INFO);

		prot.sendTelegram("0902".toCharArray());
		// PID message without optional message counter
		prot.handleTelegram("49020100000057".toCharArray());
		prot.handleTelegram("49020241555A5A".toCharArray());
		prot.handleTelegram("4902035A385034".toCharArray());
		prot.handleTelegram("49020436413030".toCharArray());
		prot.handleTelegram("49020535353434".toCharArray());
		prot.handleTelegram(">".toCharArray());
		// VIN should match expected one ...
		assertEquals("WAUZZZ8P46A005544", result[0].toString());

		itm.pv.removePvChangeListener(this);
	}

	/**
	 * VIN via multiline messages
	 * @Verifies AndrOBD/#174
	 */
	@Test
	void handleTelegram_Vin_Multiline()
	{
		EcuDataItem itm = prot.dataItems.getPidDataItems(0x09, 0x02).get(1);
		itm.pv.addPvChangeListener(this);

		prot.setService(ObdProt.OBD_SVC_VEH_INFO);

		// PID message without optional message counter
		// send VIN "0123456789ABCDEFG"
		prot.handleTelegram("014".toCharArray());
		prot.handleTelegram("1:49020130313233".toCharArray());
		prot.handleTelegram("2:343536373839".toCharArray());
		prot.handleTelegram("3:41424344454647".toCharArray());

		// VIN should match expected one ...
		assertEquals("0123456789ABCDEFG", result[0].toString());

		itm.pv.removePvChangeListener(this);
	}

	/**
	 * CAL-ID via multiline messages
	 * @Verifies AndrOBD/#174
	 */
	@Test
	void handleTelegram_CalId_Multiline()
	{
		EcuDataItem itm = prot.dataItems.getPidDataItems(0x09, 0x04).get(1);
		itm.pv.addPvChangeListener(this);

		prot.setService(ObdProt.OBD_SVC_VEH_INFO);

		// PID message without optional message counter
		// send CAL-IDs "GSPA..." without length id
		prot.handleTelegram("0:490401475350".toCharArray());
		prot.handleTelegram("1:412D3132333435".toCharArray());
		prot.handleTelegram("2:363738393030".toCharArray());
		prot.handleTelegram(">".toCharArray());

		// VIN should match expected one ...
		assertEquals("GSPA-12345678900", result[0].toString());

		itm.pv.removePvChangeListener(this);
	}

	/**
	 * Read empty DFCs with normal header (DFC count)
	 * @Verifies AndrOBD #178
	 */
	@Test
	void handleTelegram_ReadDfc_Empty()
	{
		prot.setService(ObdProt.OBD_SVC_READ_CODES);
		ObdProt.tCodes.clear();

		// PID message without optional message counter
		// send CAL-IDs "GSPA..." without length id
		prot.handleTelegram("430000000000".toCharArray());

		assertEquals(1, ObdProt.tCodes.size());
		assertEquals(true, ObdProt.tCodes.containsKey(0x0000));
	}

	/**
	 * Read empty DFCs with minimal short header
	 * @Verifies AndrOBD #178
	 */
	@Test
	void handleTelegram_ReadDfc_ShortEmpty()
	{
		prot.setService(ObdProt.OBD_SVC_READ_CODES);
		ObdProt.tCodes.clear();

		// PID message without optional message counter
		// send CAL-IDs "GSPA..." without length id
		prot.handleTelegram("43000000".toCharArray());

		assertEquals(1, ObdProt.tCodes.size());
		assertEquals(true, ObdProt.tCodes.containsKey(0x0000));
	}

	/**
	 * Read empty DFCs with ISO header (message count)and DFC count
	 * @Verifies AndrOBD #178
	 */
	@Test
	void handleTelegram_ReadDfc_ISO_Empty()
	{
		prot.setService(ObdProt.OBD_SVC_READ_CODES);
		ObdProt.tCodes.clear();

		// PID message without optional message counter
		// send CAL-IDs "GSPA..." without length id
		prot.handleTelegram("43000000000000".toCharArray());

		assertEquals(1, ObdProt.tCodes.size());
		assertEquals(true, ObdProt.tCodes.containsKey(0x0000));
	}
	/**
	 * Read 3 DFCs with DFC count
	 * @Verifies AndrOBD #178
	 */
	@Test
	void handleTelegram_ReadDfc_ISO()
	{
		prot.setService(ObdProt.OBD_SVC_READ_CODES);
		ObdProt.tCodes.clear();

		// 3 DFCs with dfc count
		prot.handleTelegram("430301230456".toCharArray());
		prot.handleTelegram("4307890000".toCharArray());

		assertEquals(3, ObdProt.tCodes.size());
		assertEquals(true, ObdProt.tCodes.containsKey(0x0123));
		assertEquals(true, ObdProt.tCodes.containsKey(0x0456));
		assertEquals(true, ObdProt.tCodes.containsKey(0x0789));
	}

	@Test
	/**
	 * Read PID support telegram with ISO header
	 * Independent of current service in ECU detection mode
	 * - ISO ECU address shall be detected
	 * - DATA (Mode 1) PID's shall be detected
	 * @Verifies AndrOBD #348
	 */
	void handleTgmReadObdData_ISO_Header()
	{
		prot.setStatus(ElmProt.STAT.ECU_DETECT);
		// OBD data pid list with ISO header bytes
		prot.handleTelegram("86F1104100BE3EB8118D".toCharArray());
		prot.setStatus(ElmProt.STAT.ECU_DETECTED);

		// ensure address 0x10 detected
		assertEquals(0x10, prot.ecuAddresses.first());

		// ensure, trailing padding bytes are detected and cut off
		// BE3EB811 -> PID's 1,5,12,13,14 ... set
		assertEquals(1, prot.getNextSupportedPid());
		assertEquals(3, prot.getNextSupportedPid());
		assertEquals(4, prot.getNextSupportedPid());
		assertEquals(5, prot.getNextSupportedPid());
		assertEquals(6, prot.getNextSupportedPid());
		assertEquals(7, prot.getNextSupportedPid());
		assertEquals(11, prot.getNextSupportedPid());
		assertEquals(12, prot.getNextSupportedPid());
		assertEquals(13, prot.getNextSupportedPid());
		assertEquals(14, prot.getNextSupportedPid());
		assertEquals(15, prot.getNextSupportedPid());
		assertEquals(17, prot.getNextSupportedPid());
		assertEquals(19, prot.getNextSupportedPid());
		assertEquals(20, prot.getNextSupportedPid());
		assertEquals(21, prot.getNextSupportedPid());
		assertEquals(28, prot.getNextSupportedPid());
	}

	@Test
	/**
	 * Same ISO-header telegram as handleTgmReadObdData_ISO_Header(), but with a
	 * header type byte (0x79) whose correct checksum (0x80) exposes the old
	 * isValidIsoTelegram()/fromHex() bug: BigInteger(str,16).toByteArray() drops
	 * or adds a leading byte depending on the first hex pair's high bit, and the
	 * checksum comparison never masked to unsigned - together these silently
	 * rejected ~25% of otherwise-valid ISO telegrams as bad checksums (verified
	 * by sweeping all 256 header-type values), so the header was never stripped
	 * and PID decoding broke.
	 * @Verifies AndrOBD #348
	 */
	void handleTgmReadObdData_ISO_Header_HighBitType()
	{
		prot.setService(ObdProt.OBD_SVC_DATA);
		// same payload as handleTgmReadObdData_ISO_Header(), different header type/checksum
		prot.handleTelegram("79F1104100BE3EB81180".toCharArray());
		assertEquals(1, prot.getNextSupportedPid());
		assertEquals(3, prot.getNextSupportedPid());
		assertEquals(4, prot.getNextSupportedPid());
		assertEquals(5, prot.getNextSupportedPid());
		assertEquals(6, prot.getNextSupportedPid());
		assertEquals(7, prot.getNextSupportedPid());
		assertEquals(11, prot.getNextSupportedPid());
		assertEquals(12, prot.getNextSupportedPid());
		assertEquals(13, prot.getNextSupportedPid());
		assertEquals(14, prot.getNextSupportedPid());
		assertEquals(15, prot.getNextSupportedPid());
		assertEquals(17, prot.getNextSupportedPid());
		assertEquals(19, prot.getNextSupportedPid());
		assertEquals(20, prot.getNextSupportedPid());
		assertEquals(21, prot.getNextSupportedPid());
		assertEquals(28, prot.getNextSupportedPid());
	}

	@Test
	/**
	 * Handle NRC response in ECU detection
	 * Independent of current service in ECU detection mode
	 * - CAN ECU address shall be detected
	 * @Verifies AndrOBD-Plugin #10
	 */
	void handleTgm_EcuDetect_NRC_CAN() {
		prot.setStatus(ElmProt.STAT.ECU_DETECT);
		// test case for issue AndrOBD-Plugin/#10 (NRC22 on detect)
		prot.handleTelegram("7E8037F0122".toCharArray());
		prot.setStatus(ElmProt.STAT.ECU_DETECTED);

		// ensure CAN address 0x7E8 detected
		assertEquals(0x7E8, prot.ecuAddresses.first());
	}

	/**
	 * Repeated PID support message must not duplicate supported PIDs
	 * @Verifies AndrOBD #371
	 */
	@Test
	void handleTelegram_RepeatedPidBlock()
	{
		prot.setService(ObdProt.OBD_SVC_DATA);
		prot.handleTelegram("410080000001".toCharArray());
		prot.handleTelegram("4120C0000000".toCharArray());
		prot.handleTelegram("4120C0000000".toCharArray());

		// each PID is requested once, before the list wraps around
		assertEquals(0x01, prot.getNextSupportedPid());
		assertEquals(0x21, prot.getNextSupportedPid());
		assertEquals(0x22, prot.getNextSupportedPid());
		assertEquals(false, prot.pidsWrapped);
		prot.getNextSupportedPid();
		assertEquals(true, prot.pidsWrapped);
	}

	/**
	 * Adapter messages after a multiline response must not be handled as data
	 * @Verifies AndrOBD #371
	 */
	@Test
	void handleTelegram_NoDataAfterMultiline()
	{
		final List<String> warnings = new ArrayList<>();
		Logger logger = Logger.getLogger("com.fr3ts0n.prot");
		Handler handler = new Handler()
		{
			@Override
			public void publish(LogRecord record)
			{
				if (record.getLevel().intValue() >= Level.WARNING.intValue())
				{
					warnings.add(record.getMessage());
				}
			}

			@Override
			public void flush() {}

			@Override
			public void close() {}
		};

		prot.setService(ObdProt.OBD_SVC_VEH_INFO);
		prot.handleTelegram("0:490401475350".toCharArray());
		prot.handleTelegram("1:412D3132333435".toCharArray());
		prot.handleTelegram("2:363738393939".toCharArray());
		prot.handleTelegram(">".toCharArray());

		logger.addHandler(handler);
		try
		{
			prot.handleTelegram("NODATA".toCharArray());
			prot.handleTelegram(">".toCharArray());
		}
		finally
		{
			logger.removeHandler(handler);
		}
		assertEquals(Collections.emptyList(), warnings);
	}

	/**
	 * A headerless data reply whose last byte happens to match the sum of the
	 * others must not be taken for an ISO telegram: with header echo switched
	 * off there is no header to strip.
	 * @Verifies AndrOBD/#373
	 */
	@Test
	void handleTelegram_HeaderlessReplyWithMatchingChecksum()
	{
		ElmProt local = new ElmProt();
		local.setStatus(ElmProt.STAT.CONNECTED);
		// headers off, as set by setEcuAddress() and after the ECU detection query
		local.sendCommand(ElmProt.CMD.SETHEADER, 0);
		local.setService(ObdProt.OBD_SVC_DATA);

		// 0x41 + 0x00 + 0xBE + 0x3E + 0xA8 + 0x17 = 0x1FC, last byte 0xFC
		local.handleTelegram("4100BE3EA817FC".toCharArray());
		// PID's 1,3,4,5,6,7 set
		assertEquals(1, local.getNextSupportedPid());
		assertEquals(3, local.getNextSupportedPid());
		assertEquals(4, local.getNextSupportedPid());
		assertEquals(5, local.getNextSupportedPid());
		assertEquals(6, local.getNextSupportedPid());
		assertEquals(7, local.getNextSupportedPid());
	}

	/**
	 * With header echo switched on, the same checksum match identifies a real
	 * ISO telegram and the 3 byte header plus checksum are stripped.
	 * @Verifies AndrOBD/#373
	 */
	@Test
	void handleTelegram_IsoHeaderStrippedWithHeadersEnabled()
	{
		ElmProt local = new ElmProt();
		local.setStatus(ElmProt.STAT.CONNECTED);
		local.sendCommand(ElmProt.CMD.SETHEADER, 1);
		local.setService(ObdProt.OBD_SVC_DATA);

		// ISO header 86F110, payload 4100BE3EB811, checksum 8D
		local.handleTelegram("86F1104100BE3EB8118D".toCharArray());
		// PID's 1,3,4,5,6,7 set
		assertEquals(1, local.getNextSupportedPid());
		assertEquals(3, local.getNextSupportedPid());
		assertEquals(4, local.getNextSupportedPid());
	}

	/**
	 * While the header state is unknown - no ATH0/ATH1 was sent - the previous
	 * checksum-only detection is kept, so adapters driven without those
	 * commands behave as before.
	 * @Verifies AndrOBD/#373
	 */
	@Test
	void handleTelegram_IsoHeaderStrippedWhileHeaderStateUnknown()
	{
		ElmProt local = new ElmProt();
		local.setStatus(ElmProt.STAT.CONNECTED);
		local.setService(ObdProt.OBD_SVC_DATA);

		// ISO header 86F110, payload 4100BE3EB811, checksum 8D
		local.handleTelegram("86F1104100BE3EB8118D".toCharArray());
		// PID's 1,3,4,5,6,7 set
		assertEquals(1, local.getNextSupportedPid());
		assertEquals(3, local.getNextSupportedPid());
		assertEquals(4, local.getNextSupportedPid());
	}

	/** @return number of running demo threads, after giving stopped ones time to finish */
	private static long countDemoThreads() throws InterruptedException
	{
		Thread.sleep(1000);
		return Thread.getAllStackTraces().keySet().stream()
			.filter(thread -> "ElmProt demo".equals(thread.getName()))
			.count();
	}

	/**
	 * Stopping the demo has to work even before its thread got to run
	 * @Verifies AndrOBD/#389
	 */
	@Test
	void stopDemo_RightAfterStart() throws InterruptedException
	{
		ElmProt demo = new ElmProt();
		demo.startDemo();
		demo.stopDemo();
		assertEquals(0, countDemoThreads());
	}

	/**
	 * A quick restart must not leave the previous demo thread running
	 * @Verifies AndrOBD/#389
	 */
	@Test
	void startDemo_RestartKeepsSingleThread() throws InterruptedException
	{
		ElmProt demo = new ElmProt();
		demo.startDemo();
		// let the demo loop get started
		Thread.sleep(200);
		demo.stopDemo();
		demo.startDemo();
		long running = countDemoThreads();
		demo.stopDemo();
		assertEquals(1, running);
		assertEquals(0, countDemoThreads());
	}
}
