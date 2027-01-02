package com.fr3ts0n.ecu.gui.androbd;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class RangeStepsTest
{
    private static final float DELTA = 0.0001f;

    @Test
    public void engineSpeedMovesInHundreds()
    {
        RangeSteps steps = new RangeSteps(0, 16383.75, "%.0f");
        assertEquals(164, steps.getCount());
        assertEquals(1000f, steps.valueAt(10), DELTA);
        assertEquals(6000f, steps.valueAt(60), DELTA);
        assertEquals(80, steps.positionOf(8000));
    }

    @Test
    public void limitsStayExact()
    {
        RangeSteps steps = new RangeSteps(-64, 63.5, "%.1f");
        assertEquals(-64f, steps.valueAt(0), DELTA);
        assertEquals(63.5f, steps.valueAt(steps.getCount()), DELTA);
        assertEquals(0, steps.positionOf(-64));
        assertEquals(steps.getCount(), steps.positionOf(63.5));
        assertEquals(0f, steps.valueAt(steps.positionOf(0)), DELTA);
    }

    @Test
    public void lowerLimitBetweenStepsStaysExact()
    {
        RangeSteps steps = new RangeSteps(-273.15, 6280.35, "%.1f");
        assertEquals(-273.15f, steps.valueAt(0), DELTA);
        assertEquals(-250f, steps.valueAt(1), DELTA);
        assertEquals(6280.35f, steps.valueAt(steps.getCount()), DELTA);
    }

    @Test
    public void stepsAreNotFinerThanTheDisplay()
    {
        assertEquals(3, new RangeSteps(0, 3, "%.0f").getCount());
        assertEquals(30, new RangeSteps(0, 3, "%.1f").getCount());
        assertEquals(3, new RangeSteps(0, 3, "%s").getCount());
        assertEquals(3, new RangeSteps(0, 3, null).getCount());
    }

    @Test
    public void everyPositionIsFoundAgain()
    {
        for (RangeSteps steps : new RangeSteps[]{
            new RangeSteps(0, 16383.75, "%.0f"),
            new RangeSteps(-40, 215, "%.1f"),
            new RangeSteps(0, 1.99, "%.3f"),
            new RangeSteps(0, 4294967295.0, "%.0f")})
        {
            for (int i = 0; i <= steps.getCount(); i++)
            {
                assertEquals(i, steps.positionOf(steps.valueAt(i)));
            }
        }
    }

    @Test
    public void outOfRangeValuesAreLimited()
    {
        RangeSteps steps = new RangeSteps(0, 255, "%.0f");
        assertEquals(0, steps.positionOf(-5));
        assertEquals(steps.getCount(), steps.positionOf(1000));
    }

    @Test
    public void reversedAndEmptyRangesWork()
    {
        assertEquals(-10f, new RangeSteps(10, -10, "%.0f").valueAt(0), DELTA);
        assertEquals(1, new RangeSteps(5, 5, "%.0f").getCount());
    }
}
