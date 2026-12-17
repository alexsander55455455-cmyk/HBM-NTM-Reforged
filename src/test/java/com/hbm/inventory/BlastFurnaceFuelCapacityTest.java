package com.hbm.inventory;

import com.hbm.tileentity.machine.TileEntityMachineBlastFurnace;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class BlastFurnaceFuelCapacityTest {
    @Test
    void fuelBufferMatchesX5846() throws Exception {
        Class<?> furnace = TileEntityMachineBlastFurnace.class;
        int coal = furnace.getField("FUEL_COAL").getInt(null);
        int buffer = furnace.getField("MAX_FUEL").getInt(null);
        assertEquals(24 * coal, buffer, "X5846 stores the fuel equivalent of 24 coal");
    }
}
