package com.hbm.inventory;
import com.hbm.tileentity.network.RTTYSystem;
import com.hbm.tileentity.network.TileEntityRadioTorchSender;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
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
import org.junit.jupiter.api.condition.EnabledOnJre;
import org.junit.jupiter.api.condition.JRE;
import java.lang.reflect.Proxy;
import static org.junit.jupiter.api.Assertions.*;
@EnabledOnJre(JRE.JAVA_8)
class RadioSenderMappingRegressionTest {
 @BeforeAll static void bootstrap() throws Exception{AutoCrystallizerOreDictionaryTest.bootstrap();}
 static class TestWorld extends World {
  TestWorld(){super(new SaveHandlerMP(),new WorldInfo(new NBTTagCompound()),new WorldProviderSurface(),new Profiler(),false);}
  @Override protected IChunkProvider createChunkProvider(){return (IChunkProvider)Proxy.newProxyInstance(IChunkProvider.class.getClassLoader(),new Class<?>[]{IChunkProvider.class},(p,m,a)->m.getReturnType()==boolean.class?true:null);}
  @Override protected boolean isChunkLoaded(int x,int z,boolean allowEmpty){return true;}
  @Override public IBlockState getBlockState(BlockPos pos){return Blocks.AIR.getDefaultState();}
  @Override public int getRedstonePower(BlockPos pos,EnumFacing face){return 0;}
 }
 static class Sender extends TileEntityRadioTorchSender{
  @Override protected EnumFacing getTorchFacing(){return EnumFacing.NORTH;}
  @Override public void networkPackNT(int range){}
 }
 void check(boolean custom,String value,String expected){RTTYSystem.newMessages.clear(); Sender s=new Sender();s.setWorld(new TestWorld());s.setPos(new BlockPos(0,64,0));s.polling=true;s.channel="audit";s.customMap=custom;s.mapping[0]=value;s.update();if(expected==null)assertTrue(RTTYSystem.newMessages.isEmpty());else{assertEquals(1,RTTYSystem.newMessages.size());assertEquals(expected,RTTYSystem.newMessages.values().iterator().next());}RTTYSystem.newMessages.clear();}
 @Test void unusedEmptyMappingDoesNotBroadcast(){check(true,"",null);}
 @Test void uninitializedMappingDoesNotBroadcast(){check(true,null,null);}
 @Test void configuredMappingStillBroadcasts(){check(true,"ok","ok");}
 @Test void ordinaryNumericZeroStillBroadcasts(){check(false,null,"0");}
}