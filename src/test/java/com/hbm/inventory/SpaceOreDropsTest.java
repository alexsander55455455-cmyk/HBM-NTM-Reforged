package com.hbm.inventory;

import com.hbmspace.blocks.ModBlocksSpace;
import net.minecraft.block.Block;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.fml.common.registry.ForgeRegistries;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class SpaceOreDropsTest {
    @Test
    void harvestHandlersCanReplaceZincDropsWithOrWithoutFortune() throws Exception {
        AutoCrystallizerOreDictionaryTest.bootstrap();
        Block zinc = ModBlocksSpace.ore_zinc;
        ForgeRegistries.BLOCKS.register(zinc);
        ItemBlock item = new ItemBlock(zinc);
        ForgeRegistries.ITEMS.register(item.setRegistryName(zinc.getRegistryName()));
        for (int fortune : new int[]{0, 3}) {
            List<ItemStack> drops = zinc.getDrops(null, BlockPos.ORIGIN, zinc.getDefaultState(), fortune);
            assertEquals(1, drops.size());
            assertSame(item, drops.get(0).getItem());
            assertTrue(drops.removeAll(new ArrayList<>(drops)));
            drops.add(new ItemStack(item));
            assertEquals(1, drops.size());
        }
    }
}
