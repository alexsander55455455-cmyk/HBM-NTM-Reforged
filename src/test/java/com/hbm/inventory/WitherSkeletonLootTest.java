package com.hbm.inventory;

import com.hbm.handler.ability.IWeaponAbility;
import com.hbm.inventory.fluid.Fluids;
import com.hbm.items.ModItems;
import com.hbm.items.special.ItemCell;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.monster.EntityWitherSkeleton;
import net.minecraft.init.Items;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.profiler.Profiler;
import net.minecraft.world.World;
import net.minecraft.world.WorldProviderSurface;
import net.minecraft.world.chunk.IChunkProvider;
import net.minecraft.world.storage.SaveHandlerMP;
import net.minecraft.world.storage.WorldInfo;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class WitherSkeletonLootTest {
    @BeforeAll
    static void bootstrap() throws Exception {
        DataConsumerRecipeTest.bootstrap();
    }

    @Test
    void onlyTheOriginalChainsawRewardIsProtectedOnLanding() {
        World world = new TestWorld();
        EntityWitherSkeleton victim = new EntityWitherSkeleton(world);
        victim.captureDrops = true;
        victim.setHealth(0);
        IWeaponAbility.BEHEADER.onHit(0, world, null, victim, Items.IRON_AXE);
        assertFalse(victim.capturedDrops.stream().anyMatch(e -> ItemCell.isFullCell(e.getItem(), Fluids.AMAT)));

        victim.capturedDrops.clear();
        IWeaponAbility.BEHEADER.onHit(0, world, null, victim, ModItems.chainsaw);
        EntityItem loot = victim.capturedDrops.stream().filter(e -> ItemCell.isFullCell(e.getItem(), Fluids.AMAT)).findFirst().get();
        loot.onGround = true;
        assertFalse(ModItems.cell.onEntityItemUpdate(loot));
        assertFalse(loot.isDead);
        assertEquals(1, loot.getItem().getCount());
        EntityItem droppedAgain = new EntityItem(world, 0, 0, 0, loot.getItem());
        assertFalse(droppedAgain.getEntityData().getBoolean(ItemCell.LOOT_CELL));
    }

    private static class TestWorld extends World {
        TestWorld() {
            super(new SaveHandlerMP(), new WorldInfo(new NBTTagCompound()), new WorldProviderSurface(), new Profiler(), false);
        }

        @Override protected IChunkProvider createChunkProvider() { return null; }
        @Override protected boolean isChunkLoaded(int x, int z, boolean allowEmpty) { return true; }
    }
}
