package com.fr3ts0n.ecu.gui.androbd;

import com.fr3ts0n.ecu.gui.androbd.CommService.MEDIUM;
import com.fr3ts0n.ecu.gui.androbd.MainActivity.MODE;

import org.junit.Test;

import static org.junit.Assert.assertEquals;

/**
 * Local JVM unit tests for {@link MainActivity#effectiveMode} (issue #389)
 */
public class MainActivityModeTest
{
    @Test
    public void onlineWithDemoMediumIsDemoMode()
    {
        assertEquals(MODE.DEMO, MainActivity.effectiveMode(MODE.ONLINE, MEDIUM.DEMO));
    }

    @Test
    public void onlineWithRealMediumStaysOnline()
    {
        for (MEDIUM medium : MEDIUM.values())
        {
            if (medium != MEDIUM.DEMO)
            {
                assertEquals(MODE.ONLINE, MainActivity.effectiveMode(MODE.ONLINE, medium));
            }
        }
    }

    @Test
    public void otherModesDoNotDependOnMedium()
    {
        for (MEDIUM medium : MEDIUM.values())
        {
            assertEquals(MODE.OFFLINE, MainActivity.effectiveMode(MODE.OFFLINE, medium));
            assertEquals(MODE.DEMO, MainActivity.effectiveMode(MODE.DEMO, medium));
            assertEquals(MODE.FILE, MainActivity.effectiveMode(MODE.FILE, medium));
        }
    }
}
