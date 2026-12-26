package com.fr3ts0n.ecu.gui.androbd;

import android.annotation.SuppressLint;

import java.io.PrintWriter;
import java.io.StringWriter;
import java.util.Date;
import java.util.logging.LogRecord;
import java.util.logging.SimpleFormatter;

/**
 * Formatter for the log file: one tab separated line per record,
 * followed by the stack trace if an exception was logged with it.
 */
class LogFileFormatter extends SimpleFormatter
{
    private static final String FORMAT = "%1$tF\t%1$tT.%1$tL\t%4$s\t%3$s\t%5$s%n";

    @SuppressLint("DefaultLocale")
    @Override
    public synchronized String format(LogRecord lr)
    {
        String line = String.format(FORMAT,
                new Date(lr.getMillis()),
                lr.getSourceClassName(),
                lr.getLoggerName(),
                lr.getLevel().getName(),
                lr.getMessage()
        );

        Throwable thrown = lr.getThrown();
        if (thrown == null) return line;

        StringWriter trace = new StringWriter();
        PrintWriter writer = new PrintWriter(trace);
        thrown.printStackTrace(writer);
        writer.flush();
        return line + trace;
    }
}
