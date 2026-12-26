package com.fr3ts0n.ecu.gui.androbd;

import com.fr3ts0n.ecu.EcuDataPv;
import com.fr3ts0n.pvs.PvList;

import org.junit.Test;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

import static org.junit.Assert.assertEquals;

public class ObdItemAdapterTest
{
    /** copy the keys as text, the same way the adapter reads them */
    private static Set<String> readKeys(PvList pvs)
    {
        Set<String> keys = new HashSet<>();
        for (String key : ObdItemAdapter.getItemKeys(pvs))
        {
            keys.add(key);
        }
        return keys;
    }

    @Test
    public void getItemKeys_placeholderOnly_returnsNoKeys()
    {
        // same entry as set by the ObdProt constructor
        PvList pvs = new PvList();
        pvs.put(0, new EcuDataPv());

        assertEquals(new HashSet<String>(), readKeys(pvs));
    }

    @Test
    public void getItemKeys_placeholderAndItems_returnsItemKeys()
    {
        PvList pvs = new PvList();
        pvs.put(0, new EcuDataPv());
        pvs.put("0C.0.0", new EcuDataPv());
        pvs.put("0D.0.0", new EcuDataPv());

        assertEquals(new HashSet<>(Arrays.asList("0C.0.0", "0D.0.0")), readKeys(pvs));
    }
}
