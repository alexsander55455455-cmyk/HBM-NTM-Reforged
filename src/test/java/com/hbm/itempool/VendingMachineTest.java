package com.hbm.itempool;

import com.hbm.blocks.BlockDummyable;
import com.hbm.blocks.IBlockMulti;
import com.hbm.blocks.ModBlocks;
import com.hbm.handler.BobmazonOfferFactory;
import com.hbm.handler.WeightedRandomChestContentFrom1710;
import com.hbm.inventory.RecipesCommon.AStack;
import com.hbm.inventory.gui.GUIScreenBobmazon.Offer;
import com.hbm.inventory.gui.GUIScreenBobmazon.Requirement;
import com.hbm.items.ModItems;
import com.hbm.items.block.ItemBlockBase;
import com.hbm.items.food.ItemConserve.EnumFoodType;
import com.hbm.tileentity.IRepairable;
import com.hbm.tileentity.TileMappings;
import com.hbm.tileentity.deco.TileEntityLanternBehemoth;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.World;
import net.minecraftforge.fml.common.registry.GameRegistry;
import org.junit.jupiter.api.*;

import java.io.InputStream;
import java.lang.reflect.Method;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

class VendingMachineTest {
    Map<String, ItemPool> pools;
    @BeforeAll static void bootstrap() throws Exception {
        Method m=Class.forName("com.hbm.inventory.DataConsumerRecipeTest").getDeclaredMethod("bootstrap");
        m.setAccessible(true);m.invoke(null);
        com.hbm.items.weapon.sedna.factory.GunFactory.init();
        if(TileEntity.getKey(TileEntityLanternBehemoth.class)==null)
            GameRegistry.registerTileEntity(TileEntityLanternBehemoth.class,new ResourceLocation("hbm","vending_test_lantern"));
    }
    @BeforeEach void remember() { pools=new HashMap<>(ItemPool.pools); }
    @AfterEach void restore() { ItemPool.pools.clear();ItemPool.pools.putAll(pools); }
    static Item token() throws Exception { return (Item)ModItems.class.getField("coin_token").get(null); }
    static BlockDummyable block() throws Exception { return (BlockDummyable)ModBlocks.class.getField("vending_machine").get(null); }
    static void vendingPools() throws Exception { Class.forName("com.hbm.itempool.ItemPoolsVendingMachine").getMethod("init").invoke(null); }
    static String row(WeightedRandomChestContentFrom1710 e) {
        return e.theItemId.getItem().getRegistryName()+":"+e.theItemId.getMetadata()+":"+e.theMinimumChanceToGenerateItem+":"+e.theMaximumChanceToGenerateItem+":"+e.itemWeight;
    }
    static List<String> rows(String name) { List<String> out=new ArrayList<>();for(WeightedRandomChestContentFrom1710 e:ItemPool.pools.get(name).pool)out.add(row(e));return out; }
    static void tokenLoot(String name,int weight) throws Exception {
        ItemPoolsLegacy.init();ItemPoolsComponent.init();int matches=0;
        for(WeightedRandomChestContentFrom1710 e:ItemPool.pools.get(name).pool)if(e.theItemId.getItem()==token()) {
            matches++;assertEquals(0,e.theItemId.getMetadata());assertEquals(1,e.theMinimumChanceToGenerateItem);assertEquals(1,e.theMaximumChanceToGenerateItem);assertEquals(weight,e.itemWeight);
        }
        assertEquals(1,matches);
    }
    static void reputationRoundtrip(int reputation) throws Exception {
        TileEntityLanternBehemoth tile=new TileEntityLanternBehemoth();tile.isBroken=true;tile.comTimer=217;
        tile.getClass().getField("reputation").setInt(tile,reputation);
        NBTTagCompound saved=tile.writeToNBT(new NBTTagCompound());TileEntityLanternBehemoth copy=new TileEntityLanternBehemoth();copy.readFromNBT(saved);
        assertEquals(reputation,copy.getClass().getField("reputation").getInt(copy));assertEquals(217,copy.comTimer);assertTrue(copy.isBroken);
    }
    @Test void tokenIsVisibleAndStackableCurrency() throws Exception { assertEquals(64,new ItemStack(token()).getMaxStackSize());assertNotNull(token().getCreativeTab()); }
    @Test void tokenItemNbtRetainsCountAndIdentity() throws Exception { ItemStack copy=new ItemStack(new ItemStack(token(),23).serializeNBT());assertSame(token(),copy.getItem());assertEquals(23,copy.getCount()); }
    @Test void tokenHasNoContainerRefund() throws Exception { assertFalse(token().hasContainerItem(new ItemStack(token()))); }
    @Test void sodaPoolHasExactOriginalProductsAndWeights() throws Exception {
        vendingPools();assertEquals(Arrays.asList("hbm:bottle_nuka:0:1:1:10","hbm:bottle_cherry:0:1:1:5","hbm:bottle_quantum:0:1:1:1","hbm:can_bepis:0:1:1:10","hbm:can_luna:0:1:1:10","hbm:can_mug:0:1:1:10","hbm:can_breen:0:1:1:1"),rows("POOL_SODA"));
    }
    @Test void snackPoolHasExactOriginalProductsAndOwnConserveMetadata() throws Exception {
        vendingPools();assertEquals(Arrays.asList("hbm:definitelyfood:0:1:1:10","hbm:canned_conserve:"+EnumFoodType.BEEF.ordinal()+":1:1:5","hbm:canned_conserve:"+EnumFoodType.TUBE.ordinal()+":1:1:5","hbm:twinkie:0:1:1:10","hbm:chocolate:0:1:1:10"),rows("POOL_SNACKS"));
    }
    @Test void everySodaProductCanActuallyBeDrawn() throws Exception { assertAllProductsDrawn("POOL_SODA"); }
    @Test void everySnackProductCanActuallyBeDrawn() throws Exception { assertAllProductsDrawn("POOL_SNACKS"); }
    static void assertAllProductsDrawn(String name) throws Exception {
        vendingPools();Set<String> expected=new HashSet<>(),actual=new HashSet<>();for(WeightedRandomChestContentFrom1710 e:ItemPool.pools.get(name).pool)expected.add(e.theItemId.getItem().getRegistryName()+":"+e.theItemId.getMetadata());
        Random random=new Random(5846);for(int i=0;i<1000;i++){ItemStack stack=ItemPool.getStack(name,random);assertEquals(1,stack.getCount());actual.add(stack.getItem().getRegistryName()+":"+stack.getMetadata());}assertEquals(expected,actual);
    }
    @Test void vendingPoolInitializationPreservesOtherPools() throws Exception { ItemPool existing=new ItemPool("VENDING_TEST_EXISTING");vendingPools();assertSame(existing,ItemPool.pools.get("VENDING_TEST_EXISTING")); }
    @Test void reinitializationDoesNotDuplicateVendingProducts() throws Exception { vendingPools();vendingPools();assertEquals(7,ItemPool.pools.get("POOL_SODA").pool.length);assertEquals(5,ItemPool.pools.get("POOL_SNACKS").pool.length); }
    @Test void genericLootContainsOneWeightTwoTokenEntry() throws Exception { tokenLoot("POOL_GENERIC",2); }
    @Test void officeLootContainsOneWeightTwoTokenEntry() throws Exception { tokenLoot("POOL_OFFICE_TRASH",2); }
    @Test void filingCabinetContainsOneWeightThirtyTokenEntry() throws Exception { tokenLoot("POOL_FILING_CABINET",30); }
    @Test void vaultLockersContainOneWeightFiveTokenEntry() throws Exception { tokenLoot("POOL_VAULT_LOCKERS",5); }
    @Test void bothVariantsAreObtainableFromBobmazonAtOriginalCost() throws Exception {
        BobmazonOfferFactory.init();Set<Integer> variants=new HashSet<>();for(Offer offer:BobmazonOfferFactory.standard)if(offer.offer.getItem()==Item.getItemFromBlock(block())){assertEquals(64,offer.cost);assertEquals(Requirement.CHEMICS,offer.requirement);assertEquals(1,offer.offer.getCount());assertTrue(variants.add(offer.offer.getMetadata()));}assertEquals(new HashSet<>(Arrays.asList(0,1)),variants);
    }
    @Test void bobmazonInitializationDoesNotDuplicateVendingOffers() throws Exception {
        BobmazonOfferFactory.init();BobmazonOfferFactory.init();int count=0;for(Offer offer:BobmazonOfferFactory.standard)if(offer.offer.getItem()==Item.getItemFromBlock(block()))count++;assertEquals(2,count);
    }
    @Test void itemBlockRetainsBothVariantMetadata() throws Exception { ItemBlockBase item=new ItemBlockBase(block());assertTrue(item.getHasSubtypes());assertEquals(0,item.getMetadata(0));assertEquals(1,item.getMetadata(1)); }
    @Test void machineHasTwoItemVariants() throws Exception { assertEquals(2,((IBlockMulti)block()).getSubCount()); }
    @Test void machineRequiresOnlyTwoVerticallyAdjacentCells() throws Exception { assertArrayEquals(new int[]{1,0,0,0,0,0},block().getDimensions());assertEquals(0,block().getOffset()); }
    @Test void onlyCoreMetadataCreatesATile() throws Exception { for(int meta=0;meta<12;meta++)assertNull(block().createNewTileEntity(null,meta));for(int meta=12;meta<16;meta++)assertEquals("TileEntityVendingMachine",block().createNewTileEntity(null,meta).getClass().getSimpleName()); }
    @Test void legacyNamespacedTileIdLoads() { assertLegacyTile("hbm:tileentity_vending_machine"); }
    @Test void legacyUnqualifiedTileIdLoads() { assertLegacyTile("tileentity_vending_machine"); }
    static void assertLegacyTile(String id) { NBTTagCompound data=new NBTTagCompound();data.setString("id",id);data.setInteger("x",12);data.setInteger("y",64);data.setInteger("z",-7);TileEntity tile=TileMappings.create(null,data);assertNotNull(tile);assertEquals("TileEntityVendingMachine",tile.getClass().getSimpleName());assertEquals(12,tile.getPos().getX());assertEquals(-7,tile.getPos().getZ()); }
    @Test void oldRepairImplementersStillReceiveExactlyOneNoArgumentRepair() throws Exception {
        final int[] calls={0};IRepairable old=new IRepairable(){public boolean isDamaged(){return true;}public List<AStack> getRepairMaterials(){return Collections.emptyList();}public void repair(){calls[0]++;}public void tryExtinguish(World w,int x,int y,int z,EnumExtinguishType type){}};
        IRepairable.class.getMethod("repair",EntityPlayer.class).invoke(old,(Object)null);assertEquals(1,calls[0]);
    }
    @Test void oldNoArgumentLanternRepairStillStartsItsOwnCountdown() { TileEntityLanternBehemoth tile=new TileEntityLanternBehemoth();tile.isBroken=true;tile.repair();assertFalse(tile.isBroken);assertEquals(400,tile.comTimer); }
    @Test void negativeRepairerReputationSurvivesSaving() throws Exception { reputationRoundtrip(-25); }
    @Test void neutralRepairerReputationSurvivesSaving() throws Exception { reputationRoundtrip(0); }
    @Test void belowBonusRepairerReputationSurvivesSaving() throws Exception { reputationRoundtrip(9); }
    @Test void bonusThresholdRepairerReputationSurvivesSaving() throws Exception { reputationRoundtrip(10); }
    @Test void highRepairerReputationSurvivesSaving() throws Exception { reputationRoundtrip(25); }
    @Test void legacyLanternWithoutSnapshotDefaultsToNeutral() throws Exception { TileEntityLanternBehemoth tile=new TileEntityLanternBehemoth();NBTTagCompound old=new NBTTagCompound();old.setInteger("comTimer",217);tile.readFromNBT(old);assertEquals(0,tile.getClass().getField("reputation").getInt(tile));assertEquals(217,tile.comTimer); }
    @Test void originalTokenTextureIsPackaged() throws Exception { try(InputStream input=getClass().getResourceAsStream("/assets/hbm/textures/items/coin_token.png")){assertNotNull(input);assertEquals(137,input.read());assertEquals(80,input.read());} }
    @Test void originalVendingModelAndTextureArePackaged() throws Exception { for(String path:new String[]{"models/machines/vending_machine.obj","textures/models/machines/vending_machine.png"})try(InputStream input=getClass().getResourceAsStream("/assets/hbm/"+path)){assertNotNull(input,path);} }
}
