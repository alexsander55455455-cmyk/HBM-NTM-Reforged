package com.hbm.inventory;

import com.hbm.inventory.RecipesCommon.ComparableStack;
import com.hbm.inventory.recipes.CentrifugeRecipes;
import com.hbm.tileentity.machine.TileEntityMachineCentrifuge;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.HashMap;

import static org.junit.jupiter.api.Assertions.*;

class CentrifugeInputTest {
    @BeforeAll
    static void bootstrap() throws Exception {
        DataConsumerRecipeTest.bootstrap();
    }

    @Test
    void automatedInputOnlyAcceptsRegisteredRecipes() {
        HashMap<RecipesCommon.AStack, ItemStack[]> saved = CentrifugeRecipes.recipes;
        try {
            CentrifugeRecipes.recipes = new HashMap<>();
            ItemStack ore = new ItemStack(Blocks.IRON_ORE);
            ItemStack dirt = new ItemStack(Blocks.DIRT);
            CentrifugeRecipes.addRecipe(new ComparableStack(ore), new ItemStack[]{ new ItemStack(Items.IRON_INGOT) });
            TileEntityMachineCentrifuge machine = new TileEntityMachineCentrifuge();
            assertTrue(machine.canInsertItem(0, ore), "registered ore should be accepted");
            assertFalse(machine.canInsertItem(0, dirt), "unregistered item must not enter the input");
            assertFalse(machine.canInsertItem(0, ItemStack.EMPTY), "empty input must not be accepted");
            assertFalse(machine.canInsertItem(2, ore), "output must not accept input");
            assertTrue(machine.canExtractItem(2, new ItemStack(Items.IRON_INGOT), 1), "output must remain extractable");
        } finally {
            CentrifugeRecipes.recipes = saved;
        }
    }
}
