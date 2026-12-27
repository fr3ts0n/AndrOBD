package com.fr3ts0n.ecu.gui.androbd;

import org.junit.Test;

import java.io.IOException;
import java.util.logging.Level;
import java.util.logging.LogRecord;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class LogFileFormatterTest
{
    private static LogRecord newRecord()
    {
        LogRecord lr = new LogRecord(Level.SEVERE, "TX error");
        lr.setLoggerName("stream");
        return lr;
    }

    @Test
    public void format_withoutException_writesOneLine()
    {
        String text = new LogFileFormatter().format(newRecord());

        String eol = System.lineSeparator();
        assertTrue(text, text.endsWith("\tSEVERE\tstream\tTX error" + eol));
        assertEquals(text.length() - eol.length(), text.indexOf(eol));
    }

    @Test
    public void format_withException_appendsStackTraceAndCause()
    {
        LogRecord lr = newRecord();
        lr.setThrown(new IOException("Broken pipe", new IllegalStateException("socket closed")));

        String text = new LogFileFormatter().format(lr);

        String eol = System.lineSeparator();
        assertTrue(text, text.contains("\tTX error" + eol + "java.io.IOException: Broken pipe" + eol));
        assertTrue(text, text.contains("at " + LogFileFormatterTest.class.getName()));
        assertTrue(text, text.contains("Caused by: java.lang.IllegalStateException: socket closed"));
    }
}
