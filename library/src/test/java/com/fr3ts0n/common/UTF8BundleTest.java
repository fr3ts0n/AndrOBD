package com.fr3ts0n.common;

import org.junit.jupiter.api.Test;

import java.util.Locale;
import java.util.ResourceBundle;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Verify that UTF8Bundle loads UTF-8 properties files by default.
 */
class UTF8BundleTest
{
	@Test
	void defaultControlReadsUtf8WithoutExplicitInit()
	{
		ResourceBundle bundle = ResourceBundle.getBundle(
			"com.fr3ts0n.ecu.prot.obd.res.messages", Locale.GERMAN, new UTF8Control());
		assertEquals("Sekundärluft-Überwachung beendet", bundle.getString("AIRCOMP"));
	}
}
