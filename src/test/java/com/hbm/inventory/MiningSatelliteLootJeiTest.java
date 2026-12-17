package com.hbm.inventory;

import com.hbm.handler.WeightedRandomChestContentFrom1710;
import com.hbm.handler.jei.MiningSatelliteLootHandler;
import com.hbm.handler.jei.MiningSatelliteLootHandler.LootRecipe;
import com.hbm.itempool.ItemPool;
import com.hbm.itempool.ItemPoolsSatellite;
import com.hbm.items.ModItems;
import com.hbm.items.machine.ItemSatellitePayload.EnumSatelliteType;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class MiningSatelliteLootJeiTest {
    @BeforeAll static void bootstrap() throws Exception {
        DataConsumerRecipeTest.bootstrap();
        ItemPoolsSatellite.init();
    }

    @Test void catalogHasExactCurrentPoolEntriesForBothMiningVariants() {
        List<LootRecipe> recipes = MiningSatelliteLootHandler.getRecipes();
        int index = 0;
        for (String pool : new String[]{ItemPoolsSatellite.POOL_SAT_MINER, ItemPoolsSatellite.POOL_SAT_LUNAR}) {
            int meta = pool.equals(ItemPoolsSatellite.POOL_SAT_MINER) ? EnumSatelliteType.MINER_ASTRO.ordinal() : EnumSatelliteType.MINER_LUNAR.ordinal();
            WeightedRandomChestContentFrom1710[] entries = ItemPool.getPool(pool);
            long total = 0; for (WeightedRandomChestContentFrom1710 entry : entries) total += entry.itemWeight;
            for (WeightedRandomChestContentFrom1710 entry : entries) {
                LootRecipe recipe = recipes.get(index++);
                assertSame(ModItems.satellite, recipe.getInput().getItem()); assertEquals(meta, recipe.getInput().getMetadata());
                assertTrue(ItemStack.areItemsEqual(entry.theItemId, recipe.getOutput()));
                assertEquals(entry.theMinimumChanceToGenerateItem, recipe.getMinimum());
                assertEquals(entry.theMaximumChanceToGenerateItem, recipe.getMaximum());
                assertEquals((double) entry.itemWeight / total, recipe.getChancePerRoll(), 0.000001D);
            }
        }
        assertEquals(index, recipes.size()); assertTrue(index > 4);
    }

    @Test void outputCopiesDoNotMutateSharedConfiguredPool() {
        ItemStack original = new ItemStack(Items.PAPER, 7);
        WeightedRandomChestContentFrom1710 entry = new WeightedRandomChestContentFrom1710(original, 2, 4, 5);
        List<LootRecipe> recipes = MiningSatelliteLootHandler.fromPool(new ItemStack(Items.STICK), new WeightedRandomChestContentFrom1710[]{entry});
        assertEquals(1, recipes.size()); LootRecipe recipe = recipes.get(0);
        assertEquals(2, recipe.getOutput().getCount()); assertEquals(7, original.getCount());
        recipe.getOutput().setCount(50); assertEquals(2, recipe.getOutput().getCount()); assertEquals(7, original.getCount());
    }

    @Test void invalidAndEmptyEntriesAreNotAdvertisedButWeightRemainsHonest() {
        WeightedRandomChestContentFrom1710 valid = new WeightedRandomChestContentFrom1710(Items.PAPER, 0, 1, 2, 2);
        WeightedRandomChestContentFrom1710 invalid = new WeightedRandomChestContentFrom1710(Items.STICK, 0, 4, 1, 6);
        WeightedRandomChestContentFrom1710 disabled = new WeightedRandomChestContentFrom1710(Items.APPLE, 0, 1, 1, 0);
        List<LootRecipe> recipes = MiningSatelliteLootHandler.fromPool(new ItemStack(Items.STICK), new WeightedRandomChestContentFrom1710[]{null, invalid, valid, disabled});
        assertEquals(1, recipes.size()); assertEquals(0.25D, recipes.get(0).getChancePerRoll(), 0.000001D);
        assertTrue(MiningSatelliteLootHandler.fromPool(new ItemStack(Items.STICK), null).isEmpty());
        assertTrue(MiningSatelliteLootHandler.fromPool(ItemStack.EMPTY, new WeightedRandomChestContentFrom1710[]{valid}).isEmpty());
    }
}