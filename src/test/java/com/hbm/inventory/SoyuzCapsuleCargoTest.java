package com.hbm.inventory;

import com.hbm.tileentity.machine.TileEntitySoyuzCapsule;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.items.CapabilityItemHandler;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.fml.common.registry.GameRegistry;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class SoyuzCapsuleCargoTest {
    @BeforeAll static void bootstrap() throws Exception {
        AutoCrystallizerOreDictionaryTest.bootstrap();
        net.minecraftforge.fml.common.discovery.ASMDataTable caps = new net.minecraftforge.fml.common.discovery.ASMDataTable();
        caps.addASMData(null, net.minecraftforge.common.capabilities.CapabilityInject.class.getName(), CapabilityItemHandler.class.getName(), "ITEM_HANDLER_CAPABILITY",
                java.util.Collections.<String, Object>singletonMap("value", org.objectweb.asm.Type.getType(IItemHandler.class)));
        net.minecraftforge.common.capabilities.CapabilityManager.INSTANCE.injectCapabilities(caps);
        CapabilityItemHandler.register();
        assertNotNull(CapabilityItemHandler.ITEM_HANDLER_CAPABILITY);
        GameRegistry.registerTileEntity(Capsule.class, new ResourceLocation("hbm", "test_soyuz_capsule_cargo"));
    }
    public static final class Capsule extends TileEntitySoyuzCapsule {
        int changes;
        @Override public void markDirty() { changes++; }
    }
    private static IItemHandler port(Capsule capsule, EnumFacing side) {
        assertTrue(capsule.hasCapability(CapabilityItemHandler.ITEM_HANDLER_CAPABILITY, side));
        return capsule.getCapability(CapabilityItemHandler.ITEM_HANDLER_CAPABILITY, side);
    }
    @Test void allNineteenSlotsAccessibleFromEachFace() {
        for (EnumFacing side : EnumFacing.values()) {
            Capsule capsule = new Capsule();
            IItemHandler port = port(capsule, side); assertEquals(19, port.getSlots());
            for(int i = 0; i < 19; i++) {
                capsule.inventory.setStackInSlot(i, new ItemStack(Items.IRON_INGOT, 2));
                assertEquals(2, port.extractItem(i, 2, false).getCount(), "face=" + side + " slot=" + i);
                assertTrue(capsule.inventory.getStackInSlot(i).isEmpty());
            }
        }
    }
    @Test void automationCannotInsertCargoButManualInventoryIsUnchanged() {
        Capsule capsule = new Capsule();
        ItemStack cargo = new ItemStack(Items.IRON_INGOT, 4);
        for (EnumFacing side : EnumFacing.values()) {
            IItemHandler port = port(capsule, side);
            for (int i = 0; i < 19; i++) {
                assertEquals(4, port.insertItem(i, cargo, false).getCount());
                assertFalse(port.isItemValid(i, cargo));
                assertTrue(capsule.inventory.getStackInSlot(i).isEmpty());
            }
        }
        assertEquals(4, port(capsule, null).insertItem(18, cargo, false).getCount());
        capsule.inventory.setStackInSlot(18, cargo); assertEquals(4, capsule.inventory.getStackInSlot(18).getCount());
    }
    @Test void simulatedExtractionDoesNotMutateOrMarkDirtyButRealExtractionDoes() {
        Capsule capsule = new Capsule();
        capsule.inventory.setStackInSlot(17, new ItemStack(Items.IRON_INGOT, 10));
        IItemHandler port = port(capsule, EnumFacing.DOWN); int before = capsule.changes;
        assertEquals(3, port.extractItem(17, 3, true).getCount());
        assertEquals(10, capsule.inventory.getStackInSlot(17).getCount()); assertEquals(before, capsule.changes);
        assertEquals(3, port.extractItem(17, 3, false).getCount());
        assertEquals(7, capsule.inventory.getStackInSlot(17).getCount()); assertTrue(capsule.changes > before);
        Capsule restored = new Capsule(); restored.readFromNBT(capsule.writeToNBT(new NBTTagCompound()));
        assertEquals(7, restored.inventory.getStackInSlot(17).getCount());
    }
}