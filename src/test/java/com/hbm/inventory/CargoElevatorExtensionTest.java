package com.hbm.inventory;

import com.hbm.blocks.BlockDummyable;
import com.hbm.blocks.ModBlocks;
import com.hbm.tileentity.machine.TileEntityCargoElevator;
import com.mojang.authlib.GameProfile;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.profiler.Profiler;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.*;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.*;
import net.minecraft.world.chunk.IChunkProvider;
import net.minecraft.world.storage.*;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledOnJre;
import org.junit.jupiter.api.condition.JRE;
import java.lang.reflect.Proxy;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;

@EnabledOnJre(JRE.JAVA_8)
class CargoElevatorExtensionTest {
    private static IBlockState root() { return ModBlocks.cargo_elevator.getDefaultState().withProperty(BlockDummyable.META, 12); }
    private static IBlockState extension() { return root().withProperty(BlockDummyable.META, 1); }

    @BeforeAll static void bootstrap() throws Exception { AutoCrystallizerOreDictionaryTest.bootstrap(); }

    static class TestWorld extends World {
        final Map<BlockPos,IBlockState> blocks = new HashMap<>();
        final TileEntityCargoElevator lift = new TileEntityCargoElevator() {
            @Override public void markDirty() {}
            @Override public void markChanged() {}
        };
        final BlockPos core;
        BlockPos reject;
        TestWorld(int y) {
            super(new SaveHandlerMP(), new WorldInfo(new NBTTagCompound()), new WorldProviderSurface(), new Profiler(), false);
            core = new BlockPos(0, y, 0);
            blocks.put(core, root());
            lift.setWorld(this);
            lift.setPos(core);
        }
        @Override protected IChunkProvider createChunkProvider() {
            return (IChunkProvider) Proxy.newProxyInstance(IChunkProvider.class.getClassLoader(), new Class<?>[]{IChunkProvider.class},
                    (proxy, method, args) -> method.getReturnType()==boolean.class ? true : null);
        }
        @Override protected boolean isChunkLoaded(int x,int z,boolean allowEmpty) {return true;}
        @Override public BlockPos getSpawnPoint() { return new BlockPos(0,64,0); }
        @Override public IBlockState getBlockState(BlockPos pos) { return blocks.getOrDefault(pos,Blocks.AIR.getDefaultState()); }
        @Override public TileEntity getTileEntity(BlockPos pos) { return pos.equals(core) ? lift : null; }
        @Override public void removeTileEntity(BlockPos pos) { /* tiles are fixed in the world fixture */ }
        @Override public boolean setBlockState(BlockPos pos, IBlockState state, int flags) {
            if (isOutsideBuildHeight(pos) || pos.equals(reject)) return false;
            IBlockState old = getBlockState(pos);
            if (state.getBlock() == Blocks.AIR) blocks.remove(pos); else blocks.put(pos.toImmutable(),state);
            // Exercise the real dummy-removal callback, including cascade to the core.
            if (old.getBlock() == ModBlocks.cargo_elevator && old.getValue(BlockDummyable.META) < 12 && state.getBlock() != old.getBlock())
                old.getBlock().breakBlock(this, pos, old);
            return old != state;
        }
    }

    static class Player extends EntityPlayer {
        Player(World world) { super(world,new GameProfile(new UUID(0,1),"elevator-test")); }
        @Override public boolean isSpectator() { return false; }
        @Override public boolean isCreative() { return false; }
    }

    static ItemStack extend(TestWorld world) {
        Player player = new Player(world);
        ItemStack held = new ItemStack(ModBlocks.cargo_elevator,2);
        player.setHeldItem(EnumHand.MAIN_HAND, held);
        ModBlocks.cargo_elevator.onBlockActivated(world, world.core, root(), player, EnumHand.MAIN_HAND, EnumFacing.UP, .5F,.5F,.5F);
        return held;
    }

    @Test void cannotBuyAPhantomFloorAboveBuildHeight() {
        TestWorld world = new TestWorld(255);
        assertEquals(2,extend(world).getCount());
        assertEquals(0,world.lift.height);
        assertEquals(Collections.singletonMap(world.core,root()),world.blocks);
    }

    @Test void finalLegalFloorStillConsumesExactlyOneSegment() {
        TestWorld world = new TestWorld(254);
        assertEquals(1,extend(world).getCount());
        assertEquals(1,world.lift.height);
        assertEquals(root(),world.getBlockState(world.core));
        for (int x=-1;x<=1;x++) for (int z=-1;z<=1;z++)
            assertEquals(extension(),world.getBlockState(world.core.add(x,1,z)));
    }

    @Test void rejectedWritePreservesOriginalBlocksBaseAndSurvivalStack() {
        TestWorld world = new TestWorld(70);
        world.blocks.put(world.core.add(-1,1,-1),Blocks.TALLGRASS.getDefaultState());
        world.reject = world.core.add(1,1,1); // fail after the centre dummy was placed
        Map<BlockPos,IBlockState> before = new HashMap<>(world.blocks);
        assertEquals(2,extend(world).getCount());
        assertEquals(0,world.lift.height);
        assertEquals(before,world.blocks);
    }
}
