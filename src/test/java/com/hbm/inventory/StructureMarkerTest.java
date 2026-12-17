package com.hbm.inventory;

import com.hbm.blocks.ModBlocks;
import com.hbm.tileentity.machine.TileEntityStructureMarker;
import com.hbm.world.FWatz;
import net.minecraft.block.state.IBlockState;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.profiler.Profiler;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.WorldProviderSurface;
import net.minecraft.world.chunk.IChunkProvider;
import net.minecraft.world.storage.SaveHandlerMP;
import net.minecraft.world.storage.WorldInfo;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class StructureMarkerTest {
    @BeforeAll
    static void bootstrap() throws Exception {
        DataConsumerRecipeTest.bootstrap();
    }

    @Test
    void markerProjectsAwayFromThePlayerAndLeavesRoomForTheWholeHull() {
        TestWorld world = new TestWorld();
        TileEntityStructureMarker marker = new TileEntityStructureMarker();
        marker.setWorld(world);
        marker.setPos(new BlockPos(25, 80, -5));
        EnumFacing[] front = {EnumFacing.EAST, EnumFacing.WEST, EnumFacing.SOUTH, EnumFacing.NORTH};
        for (int meta = 1; meta <= 4; meta++) {
            world.state = ModBlocks.marker_structure.getStateFromMeta(meta);
            assertEquals(meta, ModBlocks.marker_structure.getMetaFromState(world.state));
            assertEquals(marker.getPos().offset(front[meta - 1].getOpposite(), 10), marker.getBaseCenter());
        }
    }

    @Test
    void projectionIncludesEveryRequiredBlockAndSkipsAir() {
        int count = 0;
        for (String[] layer : FWatz.fwatz) {
            for (String row : layer) {
                for (char symbol : row.toCharArray()) {
                    if (symbol == ' ') assertNull(FWatz.getHullBlock(symbol));
                    else {
                        assertNotNull(FWatz.getHullBlock(symbol));
                        count++;
                    }
                }
            }
        }
        assertEquals(1331, count);
        assertSame(ModBlocks.fwatz_core, FWatz.getHullBlock(FWatz.fwatz[4][9].charAt(9)));
        assertSame(ModBlocks.fwatz_hatch, FWatz.getHullBlock(FWatz.fwatz[5][3].charAt(9)));
    }

    private static class TestWorld extends World {
        IBlockState state;

        TestWorld() {
            super(new SaveHandlerMP(), new WorldInfo(new NBTTagCompound()), new WorldProviderSurface(), new Profiler(), false);
        }

        @Override protected IChunkProvider createChunkProvider() { return null; }
        @Override protected boolean isChunkLoaded(int x, int z, boolean allowEmpty) { return true; }
        @Override public IBlockState getBlockState(BlockPos pos) { return state; }
    }
}
