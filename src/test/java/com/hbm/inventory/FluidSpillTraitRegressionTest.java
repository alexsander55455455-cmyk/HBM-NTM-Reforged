package com.hbm.inventory;
import com.hbm.inventory.fluid.*;
import com.hbm.inventory.fluid.tank.FluidTankNTM;
import com.hbm.inventory.fluid.trait.FluidTrait;
import com.hbm.render.misc.EnumSymbol;
import com.hbm.tileentity.machine.TileEntityMachineDrain;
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
class FluidSpillTraitRegressionTest {
 @BeforeAll static void bootstrap() throws Exception{AutoCrystallizerOreDictionaryTest.bootstrap();if(Fluids.NONE==null)Fluids.NONE=new FluidType("NONE",0,0,0,0,EnumSymbol.NONE);}
 static class TestWorld extends World {
  TestWorld(){super(new SaveHandlerMP(),new WorldInfo(new NBTTagCompound()),new WorldProviderSurface(),new Profiler(),false);}
  @Override public long getTotalWorldTime(){return 1;}
  @Override protected IChunkProvider createChunkProvider(){return (IChunkProvider)Proxy.newProxyInstance(IChunkProvider.class.getClassLoader(),new Class<?>[]{IChunkProvider.class},(p,m,a)->m.getReturnType()==boolean.class?true:null);}
  @Override protected boolean isChunkLoaded(int x,int z,boolean allowEmpty){return true;}
  @Override public IBlockState getBlockState(BlockPos pos){return Blocks.AIR.getDefaultState();}
 }
 static class TraitA extends FluidTrait {
  int calls,amount;FluidReleaseType kind;FluidTankNTM seen;
  @Override public void onFluidRelease(World w,int x,int y,int z,FluidTankNTM tank,int n,FluidReleaseType type){calls++;amount+=n;kind=type;seen=tank;}
 }
 static class TraitB extends TraitA {}
 static class Drain extends TileEntityMachineDrain {
  @Override public void networkPackNT(int range){}
  @Override public void markDirty(){}
 }
 Drain fixture(int fill,TraitA a,TraitB b){Drain d=new Drain();d.setWorld(new TestWorld());d.setPos(new BlockPos(0,64,0));d.tank=new FluidTankNTM(new FluidType("test_spill",0,0,0,0,EnumSymbol.NONE).addTraits(a,b),1000);d.tank.setFill(fill);return d;}
 @Test void drainDispatchesBothTraitsExactlyOnceWithActualSpillAmount(){TraitA a=new TraitA();TraitB b=new TraitB();Drain d=fixture(80,a,b);d.update();assertEquals(40,d.tank.getFill());assertEquals(1,a.calls);assertEquals(1,b.calls);assertEquals(40,a.amount);assertEquals(40,b.amount);assertSame(d.tank,a.seen);assertEquals(FluidTrait.FluidReleaseType.SPILL,b.kind);}
 @Test void emptyDrainDoesNotDispatchTraits(){TraitA a=new TraitA();TraitB b=new TraitB();Drain d=fixture(0,a,b);d.update();assertEquals(0,a.calls);assertEquals(0,b.calls);}
}