package com.hbm.inventory;

import com.hbm.blocks.ModBlocks;
import com.hbm.entity.missile.EntitySoyuzCapsule;
import com.hbm.tileentity.machine.TileEntitySoyuzCapsule;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.profiler.Profiler;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.WorldProviderSurface;
import net.minecraft.world.chunk.IChunkProvider;
import net.minecraft.world.storage.SaveHandlerMP;
import net.minecraft.world.storage.WorldInfo;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import java.util.HashMap;
import java.util.Map;
import static org.junit.jupiter.api.Assertions.*;

class SoyuzCapsuleLandingTest {
    @BeforeAll static void bootstrap() throws Exception { DataConsumerRecipeTest.bootstrap(); }

    private static final class TestCargo extends TileEntitySoyuzCapsule {
        @Override public void markDirty() { }
    }
    private static final class TestWorld extends World {
        final Map<BlockPos,IBlockState> blocks = new HashMap<>();
        final Map<BlockPos,TileEntity> tiles = new HashMap<>();
        boolean allowPlacement = true, createTile = true;
        int writes;
        TestWorld(boolean client) { super(new SaveHandlerMP(), new WorldInfo(new NBTTagCompound()), new WorldProviderSurface(), new Profiler(), client); }
        @Override protected IChunkProvider createChunkProvider() { return null; }
        @Override protected boolean isChunkLoaded(int x, int z, boolean allowEmpty) { return true; }
        @Override public IBlockState getBlockState(BlockPos pos) { return blocks.getOrDefault(pos, Blocks.AIR.getDefaultState()); }
        @Override public TileEntity getTileEntity(BlockPos pos) { return tiles.get(pos); }
        @Override public boolean setBlockState(BlockPos pos, IBlockState state, int flags) {
            writes++;
            if (!allowPlacement) return false;
            blocks.put(pos, state); tiles.remove(pos);
            if (state.getBlock() == ModBlocks.soyuz_capsule && createTile) {
                TestCargo tile = new TestCargo(); tile.setWorld(this); tile.setPos(pos); tiles.put(pos, tile);
            }
            return true;
        }
    }
    private static EntitySoyuzCapsule capsule(TestWorld world, double x, double y, double z) {
        EntitySoyuzCapsule result = new EntitySoyuzCapsule(world); result.setPosition(x, y, z);
        result.payload[0] = new ItemStack(Items.IRON_INGOT, 6);
        result.payload[17] = new ItemStack(Items.PAPER, 2);
        return result;
    }
    private static final BlockPos GROUND = new BlockPos(-1, 4, -3);

    @Test void negativeCoordinatesLandAboveTheActualGroundAndKeepAllCargo() {
        TestWorld world = new TestWorld(false); world.blocks.put(GROUND, Blocks.STONE.getDefaultState());
        EntitySoyuzCapsule entity = capsule(world, -0.25, 4.2, -2.75); entity.onUpdate();
        assertTrue(entity.isDead); assertSame(ModBlocks.soyuz_capsule, world.getBlockState(GROUND.up()).getBlock());
        TestCargo tile = (TestCargo) world.getTileEntity(GROUND.up()); assertNotNull(tile);
        assertEquals(6, tile.inventory.getStackInSlot(0).getCount()); assertEquals(2, tile.inventory.getStackInSlot(17).getCount());
        assertFalse(tile.inventory.getStackInSlot(18).isEmpty()); entity.payload[0].setCount(1); assertEquals(6, tile.inventory.getStackInSlot(0).getCount());
    }
    @Test void positiveCoordinatesStillLandNormally() {
        TestWorld world = new TestWorld(false); BlockPos floor = new BlockPos(2,4,3); world.blocks.put(floor, Blocks.STONE.getDefaultState());
        EntitySoyuzCapsule entity = capsule(world, 2.25,4.2,3.8); entity.onUpdate(); assertTrue(entity.isDead); assertNotNull(world.getTileEntity(floor.up()));
    }
    @Test void occupiedLandingNeverOverwritesBlockAndKeepsCargoUntilCleared() {
        TestWorld world = new TestWorld(false); BlockPos floor = new BlockPos(2,4,3); world.blocks.put(floor, Blocks.STONE.getDefaultState()); world.blocks.put(floor.up(), Blocks.OBSIDIAN.getDefaultState());
        EntitySoyuzCapsule entity = capsule(world, 2.25,4.2,3.8); entity.onUpdate(); assertFalse(entity.isDead);
        assertSame(Blocks.OBSIDIAN, world.getBlockState(floor.up()).getBlock()); assertEquals(0, world.writes); assertEquals(6, entity.payload[0].getCount());
        world.blocks.remove(floor.up()); entity.onUpdate(); assertTrue(entity.isDead); assertNotNull(world.getTileEntity(floor.up()));
    }
    @Test void missingTileRollsBackNewBlockAndRetriesWithoutDeletingCargo() {
        TestWorld world = new TestWorld(false); BlockPos floor = new BlockPos(2,4,3); world.blocks.put(floor, Blocks.STONE.getDefaultState()); world.createTile = false;
        EntitySoyuzCapsule entity = capsule(world, 2.25,4.2,3.8); assertDoesNotThrow(entity::onUpdate); assertFalse(entity.isDead);
        assertSame(Blocks.AIR, world.getBlockState(floor.up()).getBlock()); assertEquals(6, entity.payload[0].getCount());
        world.createTile = true; entity.onUpdate(); assertTrue(entity.isDead); assertEquals(6, ((TestCargo) world.getTileEntity(floor.up())).inventory.getStackInSlot(0).getCount());
    }
    @Test void failedPlacementAndClientPredictionCannotDeleteCargo() {
        TestWorld world = new TestWorld(false); BlockPos floor = new BlockPos(2,4,3); world.blocks.put(floor, Blocks.STONE.getDefaultState()); world.allowPlacement = false;
        EntitySoyuzCapsule entity = capsule(world, 2.25,4.2,3.8); assertDoesNotThrow(entity::onUpdate); assertFalse(entity.isDead); assertEquals(6, entity.payload[0].getCount());
        world.allowPlacement = true; entity.onUpdate(); assertTrue(entity.isDead);
        TestWorld client = new TestWorld(true);client.blocks.put(floor, Blocks.STONE.getDefaultState()); EntitySoyuzCapsule ghost = capsule(client, 2.25,4.2,3.8); ghost.onUpdate(); assertFalse(ghost.isDead); assertEquals(0, client.writes);
    }
}