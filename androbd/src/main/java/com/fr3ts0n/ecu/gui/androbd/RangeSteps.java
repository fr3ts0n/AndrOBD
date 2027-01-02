package com.fr3ts0n.ecu.gui.androbd;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Divides a physical value range into round steps (1, 2 or 5 times a power of ten),
 * so that a slider can be moved to round numbers.
 * <p>
 * The first and last positions are the exact limits of the range.
 */
class RangeSteps
{
    /** Most steps a range is divided into: more can't be selected reliably by finger */
    private static final int MAX_STEPS = 200;
    private static final Pattern DECIMALS = Pattern.compile("%\\.(\\d+)f");

    private final double min;
    private final double max;
    private final double step;
    /** Number of the first position, counted in steps from zero */
    private final long first;
    private final int count;

    /**
     * @param limit1 one limit of the range
     * @param limit2 other limit of the range
     * @param format display format, steps are never finer than the decimals it shows
     */
    RangeSteps(double limit1, double limit2, String format)
    {
        min = Math.min(limit1, limit2);
        // A slider needs a range greater than zero
        max = limit1 == limit2 ? min + 1 : Math.max(limit1, limit2);
        step = Math.max(roundStep((max - min) / MAX_STEPS), smallestShown(format));
        first = (long) Math.floor(min / step);
        count = (int) Math.max(1, (long) Math.ceil(max / step) - first);
    }

    /** @return number of the last position, the first one is 0 */
    int getCount()
    {
        return count;
    }

    /** @return physical value at a position */
    float valueAt(int position)
    {
        if (position <= 0) return (float) min;
        if (position >= count) return (float) max;
        return (float) ((first + position) * step);
    }

    /** @return position closest to a physical value */
    int positionOf(double value)
    {
        if (value <= min) return 0;
        if (value >= max) return count;
        return (int) Math.max(0, Math.min(count, Math.round(value / step) - first));
    }

    /** Smallest round step which is not below the given one */
    private static double roundStep(double atLeast)
    {
        double power = Math.pow(10, Math.floor(Math.log10(atLeast)));
        for (int factor : new int[]{1, 2, 5})
        {
            if (factor * power >= atLeast) return factor * power;
        }
        return 10 * power;
    }

    /** Smallest difference which is visible in the given format */
    private static double smallestShown(String format)
    {
        Matcher matcher = DECIMALS.matcher(String.valueOf(format));
        return matcher.find() ? Math.pow(10, -Integer.parseInt(matcher.group(1))) : 1;
    }
}
