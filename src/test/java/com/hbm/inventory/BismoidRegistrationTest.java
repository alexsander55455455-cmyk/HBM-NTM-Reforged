package com.hbm.inventory;

import com.hbm.main.MainRegistry;
import com.hbm.testutil.ForgeTestBootstrap;
import net.minecraft.init.Bootstrap;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraftforge.oredict.OreDictionary;
import org.apache.logging.log4j.LogManager;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertTrue;

class BismoidRegistrationTest {
    @Test
    void groupAcceptsEarlyOreEventsBeforeHbmRegistersItsOres() {
        ForgeTestBootstrap.ensureServerSide();
        if (!Bootstrap.isRegistered()) Bootstrap.register();
        MainRegistry.logger = LogManager.getLogger("BismoidRegistrationTest");
        OreDictManager.registerGroups();
        OreDictManager listener = new OreDictManager();
        for (String prefix : new String[]{"nugget", "ingot", "block"}) {
            for (String metal : new String[]{"Bismuth", "Arsenic"}) {
                ItemStack sample = new ItemStack(Items.PAPER, 1, metal.equals("Bismuth") ? 1 : 2);
                listener.onRegisterOre(new OreDictionary.OreRegisterEvent(prefix + metal, sample));
                assertTrue(OreDictionary.getOres(prefix + "AnyBismoid", false).stream()
                        .anyMatch(stack -> stack.isItemEqual(sample)), prefix + metal);
            }
        }
    }
}
