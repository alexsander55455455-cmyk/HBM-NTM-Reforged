package com.hbm.inventory;
import com.hbm.blocks.ModBlocks;
import com.hbm.blocks.BlockDummyable;
import com.hbm.tileentity.machine.TileEntityCargoElevator;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.NonNullList;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import java.lang.reflect.Proxy;
import static org.junit.jupiter.api.Assertions.*;
@org.junit.jupiter.api.condition.EnabledOnJre(org.junit.jupiter.api.condition.JRE.JAVA_8)
class CargoDropRegressionTest {
 @BeforeAll static void bootstrap() throws Exception { AutoCrystallizerOreDictionaryTest.bootstrap(); }
 private void check(int height, boolean dummy) {
  BlockPos core=new BlockPos(0,64,0), upper=core.up();
  TileEntityCargoElevator lift=new TileEntityCargoElevator(); lift.height=height;
  IBlockState root=ModBlocks.cargo_elevator.getDefaultState().withProperty(BlockDummyable.META,12);
  IBlockState top=root.withProperty(BlockDummyable.META,1);
  IBlockAccess world=(IBlockAccess)Proxy.newProxyInstance(IBlockAccess.class.getClassLoader(),new Class<?>[]{IBlockAccess.class},(p,m,a)-> {
   if(m.getName().equals("getBlockState")) return core.equals(a[0])?root:upper.equals(a[0])?top:Blocks.AIR.getDefaultState();
   if(m.getName().equals("getTileEntity")) return core.equals(a[0])?lift:null;
   return m.getReturnType()==boolean.class?false:m.getReturnType()==int.class?0:null;
  });
  NonNullList<ItemStack> drops=NonNullList.create();
  ModBlocks.cargo_elevator.getDrops(drops,world,dummy?upper:core,dummy?top:root,0);
  int total=0; for(ItemStack item:drops){assertSame(Item.getItemFromBlock(ModBlocks.cargo_elevator),item.getItem());assertTrue(item.getCount()<=64);total+=item.getCount();}
  assertEquals(height+1,total);
 }
 @Test void coreReturnsEverySegment(){check(6,false);}
 @Test void extensionReturnsEverySegment(){check(6,true);}
 @Test void longLiftSplitsStack(){check(70,false);}
}