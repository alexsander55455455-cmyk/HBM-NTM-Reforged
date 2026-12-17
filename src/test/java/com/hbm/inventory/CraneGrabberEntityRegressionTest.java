package com.hbm.inventory;
import com.hbm.entity.item.EntityMovingItem;
import com.hbm.tileentity.network.TileEntityCraneGrabber;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.profiler.Profiler;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.WorldProviderSurface;
import net.minecraft.world.chunk.IChunkProvider;
import net.minecraft.world.storage.SaveHandlerMP;
import net.minecraft.world.storage.WorldInfo;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledOnJre;
import org.junit.jupiter.api.condition.JRE;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;
@EnabledOnJre(JRE.JAVA_8)
class CraneGrabberEntityRegressionTest {
 @BeforeAll static void bootstrap() throws Exception { AutoCrystallizerOreDictionaryTest.bootstrap(); }
 static class TestWorld extends World {
  final List<Entity> entries=new ArrayList<>();
  TestWorld(){super(new SaveHandlerMP(),new WorldInfo(new NBTTagCompound()),new WorldProviderSurface(),new Profiler(),false);chunkProvider=createChunkProvider();}
  @Override protected IChunkProvider createChunkProvider(){return (IChunkProvider)Proxy.newProxyInstance(IChunkProvider.class.getClassLoader(),new Class<?>[]{IChunkProvider.class},(p,m,a)->m.getReturnType()==boolean.class?true:null);}
  @Override protected boolean isChunkLoaded(int x,int z,boolean allowEmpty){return true;}
  @Override public IBlockState getBlockState(BlockPos pos){return Blocks.AIR.getDefaultState();}
  @Override public <T extends Entity> List<T> getEntitiesWithinAABB(Class<? extends T> type, AxisAlignedBB box){List<T> out=new ArrayList<>();for(Entity e:entries)if(type.isInstance(e))out.add((T)e);return out;}
 }
 static class Grabber extends TileEntityCraneGrabber {
  int calls, accepted;
  @Override public EnumFacing getInputSide(){return EnumFacing.NORTH;}
  @Override public boolean tryFillTe(ItemStack stack){calls++;accepted+=stack.getCount();stack.setCount(0);return true;}
  @Override public void networkPackNT(int range){}
 }
 private void check(boolean dead, boolean empty, int calls, int accepted, boolean expectedDead){
  TestWorld world=new TestWorld(); EntityMovingItem entity=new EntityMovingItem(world);
  entity.setItemStack(empty?ItemStack.EMPTY:new ItemStack(Items.IRON_INGOT,3));
  if(dead)entity.setDead();world.entries.add(entity);
  Grabber grabber=new Grabber();grabber.setWorld(world);grabber.setPos(new BlockPos(0,64,0));
  for(int i=0;i<20;i++)grabber.update();
  assertEquals(calls,grabber.calls);assertEquals(accepted,grabber.accepted);assertEquals(expectedDead,entity.isDead);
 }
 @Test void expiredItemCannotBeTransferred(){check(true,false,0,0,true);}
 @Test void emptyEntityIsRemovedWithoutTransfer(){check(false,true,0,0,true);}
 @Test void validItemStillTransfersOne(){check(false,false,1,1,false);}
}