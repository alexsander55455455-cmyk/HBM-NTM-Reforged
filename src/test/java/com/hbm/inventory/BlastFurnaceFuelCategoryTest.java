package com.hbm.inventory;
import com.hbm.modules.ModuleBurnTime;
import com.hbm.tileentity.machine.TileEntityMachineBlastFurnace;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntityFurnace;
import net.minecraftforge.fml.common.registry.ForgeRegistries;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledOnJre;
import org.junit.jupiter.api.condition.JRE;
import static org.junit.jupiter.api.Assertions.*;
@EnabledOnJre(JRE.JAVA_8)
class BlastFurnaceFuelCategoryTest {
 static Item scrapLike;
 @BeforeAll static void bootstrap() throws Exception {
  AutoCrystallizerOreDictionaryTest.bootstrap();
  scrapLike=new Item(){@Override public int getItemBurnTime(ItemStack stack){return 50;}}.setRegistryName("hbm","audited_scrap_fuel");
  ForgeRegistries.ITEMS.register(scrapLike);
 }
 @Test void uncategorizedFurnaceFuelIsRejectedByBlastFurnace(){ItemStack stack=new ItemStack(scrapLike);assertEquals(50,TileEntityFurnace.getItemBurnTime(stack));assertEquals(0,new TileEntityMachineBlastFurnace().getBurnTime(stack));}
 @Test void vanillaCoalStillWorks(){assertTrue(new TileEntityMachineBlastFurnace().getBurnTime(new ItemStack(Items.COAL))>0);}
 @Test void lavaBucketStillRejected(){assertEquals(0,new TileEntityMachineBlastFurnace().getBurnTime(new ItemStack(Items.LAVA_BUCKET)));}
 @Test void ordinaryBurnModuleRetainsGenericFuelDefault(){assertEquals(50,new ModuleBurnTime().getBurnTime(new ItemStack(scrapLike)));}
}