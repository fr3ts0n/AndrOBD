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

	/**
	 * Translations are only found if the file name matches the name which
	 * Java builds from the locale: e.g. "zh_Hans" or "pt_BR", but not "pt-BR"
	 * @Verifies AndrOBD/#378
	 */
	@Test
	void regionalTranslationsAreFound()
	{
		assertTranslation("zh-CN", "zh-Hans", "messages");
		assertTranslation("zh-CN", "zh-Hans", "codes");
		assertTranslation("pt-BR", "pt-BR", "messages");
		assertTranslation("pt-BR", "pt-BR", "codes");
		assertTranslation("pt-PT", "pt-PT", "messages");
		assertTranslation("pt-PT", "pt-PT", "codes");
	}

	/**
	 * Check which translation is loaded
	 *
	 * @param language language tag selected by the user
	 * @param expected language tag of the translation to be loaded
	 * @param name     name of the resource bundle
	 */
	private static void assertTranslation(String language, String expected, String name)
	{
		ResourceBundle bundle = ResourceBundle.getBundle(
			"com.fr3ts0n.ecu.prot.obd.res." + name,
			Locale.forLanguageTag(language), new UTF8Control());
		assertEquals(expected, bundle.getLocale().toLanguageTag(), name + " for " + language);
	}
}
