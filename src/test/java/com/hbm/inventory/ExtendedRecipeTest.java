package com.hbm.inventory;

import com.hbm.inventory.fluid.Fluids;
import com.hbm.inventory.recipes.ChemicalPlantRecipes;
import com.hbm.inventory.recipes.CyclotronRecipes;
import com.hbm.inventory.recipes.loader.GenericRecipe;
import com.hbm.items.ModItems;
import com.hbm.items.special.ItemCell;
import net.minecraft.item.ItemStack;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ExtendedRecipeTest {
    @BeforeAll
    static void bootstrap() throws Exception {
        DataConsumerRecipeTest.bootstrap();
    }

    @Test
    void saturniteUsesRegisteredDustsAndFluids() {
        ChemicalPlantRecipes plant = ChemicalPlantRecipes.INSTANCE;
        plant.deleteRecipes();
        plant.registerDefaults();
        GenericRecipe recipe = plant.recipeNameMap.get("chem.saturnite");
        assertNotNull(recipe);
        assertTrue(recipe.inputItem[0].matchesRecipe(new ItemStack(ModItems.powder_dura_steel), true));
        assertTrue(recipe.inputItem[1].matchesRecipe(new ItemStack(ModItems.powder_fire), true));
        assertSame(Fluids.PEROXIDE, recipe.inputFluid[0].type);
        assertEquals(100, recipe.inputFluid[0].fill);
        assertSame(Fluids.MERCURY, recipe.inputFluid[1].type);
        assertEquals(50, recipe.inputFluid[1].fill);
        ItemStack out = recipe.outputItem[0].getSingle();
        assertSame(ModItems.ingot_saturnite, out.getItem());
        assertEquals(2, out.getCount());
    }

    @Test
    void cyclotronRequiresTheFilledCellAndCorrectParticle() {
        CyclotronRecipes cyclotron = new CyclotronRecipes();
        cyclotron.deleteRecipes();
        cyclotron.registerDefaults();
        ItemStack particle = new ItemStack(ModItems.part_plutonium);
        ItemStack cell = ItemCell.getFullCell(Fluids.AMAT);
        assertFalse(cell.isEmpty());
        assertNull(CyclotronRecipes.getOutput(new ItemStack(ModItems.cell), particle));
        assertNull(CyclotronRecipes.getOutput(cell, ItemStack.EMPTY));
        Object[] out = CyclotronRecipes.getOutput(cell, particle);
        assertNotNull(out);
        assertTrue(ItemCell.isFullCell((ItemStack) out[0], Fluids.ASCHRAB));
        assertEquals(0, out[1]);
    }
}
