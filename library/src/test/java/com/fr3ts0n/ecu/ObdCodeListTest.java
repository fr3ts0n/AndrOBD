package com.fr3ts0n.ecu;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

/**
 * Tests for ObdCodeItem code string formatting and ObdCodeList lookup.
 */
class ObdCodeListTest
{
	@Test
	void getPCode_formatsFourDigitHexWithoutSpaces()
	{
		// Raw mode 03 payload bytes 01 01 -> 0x0101 -> P0101
		assertEquals("P0101", ObdCodeItem.getPCode(0x0101));
		assertEquals("P0001", ObdCodeItem.getPCode(0x0001));
		// codeType 1 (C), 2 (B), 3 (U) in bits 14..15
		assertEquals("C0101", ObdCodeItem.getPCode(0x4101));
		assertEquals("B0101", ObdCodeItem.getPCode(0x8101));
		assertEquals("U0101", ObdCodeItem.getPCode(0xC101));
	}

	@Test
	void codeListLookup_findsKnownDtcDescription()
	{
		ObdCodeList list = new ObdCodeList();
		EcuCodeItem item = list.get(0x0101);
		assertEquals("P0101", item.get(EcuCodeItem.FID_CODE));
		String desc = item.get(EcuCodeItem.FID_DESCRIPT).toString();
		assertFalse(desc.startsWith("Customer specific"),
			"P0101 should resolve from codes.properties instead of falling back to generic message: " + desc);
	}
}

