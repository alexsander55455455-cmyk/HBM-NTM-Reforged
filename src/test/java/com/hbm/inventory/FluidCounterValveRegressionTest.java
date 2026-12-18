package com.hbm.inventory;
import com.hbm.api.fluidmk2.*;
import com.hbm.inventory.fluid.*;
import com.hbm.render.misc.EnumSymbol;
import com.hbm.tileentity.network.TileEntityFluidCounterValve;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.profiler.Profiler;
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
import static org.junit.jupiter.api.Assertions.*;
@EnabledOnJre(JRE.JAVA_8)
class FluidCounterValveRegressionTest {
 @BeforeAll static void bootstrap() throws Exception {AutoCrystallizerOreDictionaryTest.bootstrap();if(Fluids.NONE==null)Fluids.NONE=new FluidType("NONE",0,0,0,0,EnumSymbol.NONE);if(Fluids.WATER==null)Fluids.WATER=new FluidType("WATER",0,0,0,0,EnumSymbol.NONE);}
 static class TestWorld extends World {
  long tick=1;
  TestWorld(){super(new SaveHandlerMP(),new WorldInfo(new NBTTagCompound()),new WorldProviderSurface(),new Profiler(),false);}
  @Override public long getTotalWorldTime(){return tick;}
  @Override protected IChunkProvider createChunkProvider(){return (IChunkProvider)Proxy.newProxyInstance(IChunkProvider.class.getClassLoader(),new Class<?>[]{IChunkProvider.class},(p,m,a)->m.getReturnType()==boolean.class?true:null);}
  @Override protected boolean isChunkLoaded(int x,int z,boolean allowEmpty){return true;}
  @Override public IBlockState getBlockState(BlockPos pos){return Blocks.AIR.getDefaultState();}
 }
 static class TestValve extends TileEntityFluidCounterValve {
  TestWorld w;
  FluidNetMK2 metric;
  TestValve(){w=new TestWorld();setWorld(w);setPos(new BlockPos(0,64,0));type=Fluids.WATER;metric=new FluidNetMK2(type);node=new FluidNode(type.getNetworkProvider(),getPos());metric.joinLink(node);metric.fluidTracker=7;}
  @Override public void markDirty(){}
  @Override public int getBlockMetadata(){return 0;}
  boolean disconnected(){return node==null;}
 }
 @Test void pendingLastTickIsVisibleBeforeClosureAndRetainedExactlyOnce(){TestValve v=new TestValve();assertEquals(7,v.getCounter());v.updateState();assertTrue(v.disconnected());assertEquals(7,v.getCounter());v.updateState();assertEquals(7,v.getCounter());}
 @Test void radioResetClearsPendingTickInsteadOfRecountingIt(){TestValve v=new TestValve();assertEquals(7,v.getCounter());v.runRORFunction("FUN:reset",new String[0]);assertEquals(0,v.getCounter());v.w.tick++;v.metric.fluidTracker=3;assertEquals(3,v.getCounter());}
 @Test void ocResetAlsoClearsPendingTick(){TestValve v=new TestValve();v.resetCounter(null,null);assertEquals(0,v.getCounter());v.w.tick++;v.metric.fluidTracker=2;assertEquals(2,v.getCounter());}
 @Test void openComputersAndRadioExposeTheSamePendingVolume() {
  TestValve valve = new TestValve();
  String radioValue = TileEntityFluidCounterValve.PREFIX_VALUE + "value";
  assertEquals("7", valve.provideRORValue(radioValue));
  assertEquals(7L, valve.getCounter(null, null)[0], "OC must include this tick's volume");
  assertEquals(7L, valve.getCounter(null, null)[0], "reading twice must not consume or double-count volume");
  valve.resetCounter(null, null);
  assertEquals(0L, valve.getCounter(null, null)[0]);
  assertEquals("0", valve.provideRORValue(radioValue));
  valve.w.tick++;
  valve.metric.fluidTracker = 3;
  assertEquals(3L, valve.getCounter(null, null)[0]);
  assertEquals("3", valve.provideRORValue(radioValue));
  valve.updateState(); // commits the pending tick and closes the valve
  assertEquals(3L, valve.getCounter(null, null)[0]);
  assertEquals("3", valve.provideRORValue(radioValue));
 }

}