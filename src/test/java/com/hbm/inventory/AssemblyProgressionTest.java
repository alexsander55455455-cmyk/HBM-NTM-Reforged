package com.hbm.inventory;

import com.hbm.inventory.material.MaterialShapes;
import com.hbm.inventory.material.Mats;
import com.hbm.inventory.material.NTMMaterial;
import com.hbm.inventory.recipes.AssemblyMachineRecipes;
import com.hbm.inventory.recipes.ShredderRecipes;
import com.hbm.inventory.recipes.loader.GenericRecipe;
import com.hbm.items.ModItems;
import net.minecraft.item.ItemStack;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class AssemblyProgressionTest {
    @BeforeAll
    static void bootstrap() throws Exception {
        DataConsumerRecipeTest.bootstrap();
        AssemblyMachineRecipes.INSTANCE.deleteRecipes();
        AssemblyMachineRecipes.INSTANCE.registerDefaults();
    }

    @Test
    void electroniumBatteryHasAnObtainableOsmiridiumDustInput() {
        assertTrue(AssemblyMachineRecipes.INSTANCE.recipeNameMap.containsKey("ass.machineelectroniumbattery"));
        ShredderRecipes shredder = new ShredderRecipes();
        shredder.deleteRecipes();
        shredder.registerDefaults();
        shredder.registerPost();
        assertSame(ModItems.powder_osmiridium, ShredderRecipes.getShredderResult(new ItemStack(ModItems.ingot_osmiridium)).getItem());
    }

    @Test
    void heavyComponentsUseFourStacksOfMatchingCastPlates() {
        for (NTMMaterial mat : Mats.orderedList) {
            if (!mat.autogen.contains(MaterialShapes.HEAVY_COMPONENT)) continue;
            GenericRecipe recipe = AssemblyMachineRecipes.INSTANCE.recipeNameMap.get("ass.heavy_component." + mat.id);
            assertNotNull(recipe, mat.names[0]);
            assertEquals(4, recipe.inputItem.length);
            for (RecipesCommon.AStack in : recipe.inputItem) {
                assertEquals(64, in.stacksize);
                assertTrue(in.matchesRecipe(new ItemStack(ModItems.plate_cast, 64, mat.id), true));
            }
            ItemStack out = recipe.outputItem[0].getSingle();
            assertSame(ModItems.heavy_component, out.getItem());
            assertEquals(mat.id, out.getMetadata());
            assertEquals(1, out.getCount());
        }
        for (String id : new String[]{"ass.fwatz_core", "ass.ams_emitter", "ass.uugigafactory"}) {
            assertTrue(AssemblyMachineRecipes.INSTANCE.recipeNameMap.containsKey(id), id);
        }
    }
}
