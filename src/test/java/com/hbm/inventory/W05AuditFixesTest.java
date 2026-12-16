package com.hbm.inventory;

import com.hbm.blocks.ModBlocks;
import com.hbm.blocks.generic.BlockPedestal;
import com.hbm.crafting.MineralRecipes;
import com.hbm.crafting.PowderRecipes;
import com.hbm.inventory.fluid.FluidStack;
import com.hbm.inventory.fluid.Fluids;
import com.hbm.inventory.material.Mats;
import com.hbm.inventory.recipes.AssemblyMachineRecipes;
import com.hbm.inventory.recipes.ChemicalPlantRecipes;
import com.hbm.inventory.recipes.CrucibleRecipe;
import com.hbm.inventory.recipes.CrucibleRecipes;
import com.hbm.inventory.recipes.CrystallizerRecipes;
import com.hbm.inventory.recipes.LiquefactionRecipes;
import com.hbm.inventory.recipes.MixerRecipes;
import com.hbm.inventory.recipes.PUREXRecipes;
import com.hbm.inventory.recipes.ShredderRecipes;
import com.hbm.inventory.recipes.loader.GenericRecipe;
import com.hbm.items.ItemEnums;
import com.hbm.items.ModItems;
import com.hbm.items.weapon.sedna.factory.XFactoryEnergy;
import com.hbm.tileentity.machine.TileEntityCargoElevator;
import com.hbm.tileentity.machine.TileEntityCondenserPowered;
import com.hbm.tileentity.machine.TileEntityFireboxBase;
import com.hbm.tileentity.machine.TileEntityFurnaceBrick;
import com.hbm.tileentity.machine.TileEntityMachineDiesel;
import com.hbm.tileentity.machine.oil.TileEntityMachineLiquefactor;
import com.hbm.tileentity.machine.oil.TileEntityMachineSolidifier;
import com.hbm.util.DamageResistanceHandler;
import com.hbm.util.Tuple;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.IRecipe;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ITickable;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.common.registry.ForgeRegistries;
import net.minecraftforge.fml.common.registry.GameRegistry;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

public class W05AuditFixesTest {

    @BeforeAll
    static void bootstrap() throws Exception {
        Method m = Class.forName("com.hbm.inventory.DataConsumerRecipeTest").getDeclaredMethod("bootstrap");
        m.setAccessible(true);
        m.invoke(null);
        OreDictManager.registerOres();
        if (TileEntity.getKey(TileEntityMachineLiquefactor.class) == null) {
            GameRegistry.registerTileEntity(TileEntityMachineLiquefactor.class, new ResourceLocation("hbm", "tileentity_liquefactor_test"));
        }
        if (TileEntity.getKey(TileEntityMachineSolidifier.class) == null) {
            GameRegistry.registerTileEntity(TileEntityMachineSolidifier.class, new ResourceLocation("hbm", "tileentity_solidifier_test"));
        }
    }

    @Test
    void flashMetalsHaveNoCraftingTableShortcut() {
        MineralRecipes.register();
        for (IRecipe recipe : ForgeRegistries.RECIPES.getValuesCollection()) {
            ItemStack out = recipe.getRecipeOutput();
            assertNotSame(ModItems.billet_balefire_gold, out.getItem());
            assertNotSame(ModItems.billet_flashlead, out.getItem());
        }
    }

    @Test
    void recipeAndOreDictFixes() {
        // REL-043, REL-291, REL-292, REL-294: ChemicalPlantRecipes
        ChemicalPlantRecipes.INSTANCE.deleteRecipes();
        ChemicalPlantRecipes.INSTANCE.registerDefaults();
        GenericRecipe he3 = ChemicalPlantRecipes.INSTANCE.recipeNameMap.get("chem.helium3");
        assertNotNull(he3);
        assertEquals(25, he3.duration);
        assertEquals(1, he3.inputItem[0].stacksize);
        assertEquals(500, he3.outputFluid[0].fill);
        assertNotNull(ChemicalPlantRecipes.INSTANCE.recipeNameMap.get("chem.aggregate"));
        assertNotNull(ChemicalPlantRecipes.INSTANCE.recipeNameMap.get("chem.obsidian"));
        assertNotNull(ChemicalPlantRecipes.INSTANCE.recipeNameMap.get("chem.napalm"));

        // REL-053, REL-054: LiquefactionRecipes
        LiquefactionRecipes liq = new LiquefactionRecipes();
        liq.deleteRecipes();
        liq.registerDefaults();
        FluidStack melonEth = LiquefactionRecipes.getOutput(new ItemStack(Items.MELON));
        assertNotNull(melonEth);
        assertEquals(Fluids.ETHANOL, melonEth.type);
        assertEquals(100, melonEth.fill);
        FluidStack coalOil = LiquefactionRecipes.getOutput(new ItemStack(Items.COAL));
        assertNotNull(coalOil);
        assertEquals(Fluids.COALOIL, coalOil.type);
        assertEquals(250, coalOil.fill);

        // REL-126: CrystallizerRecipes rebar concrete gives 1 not 10
        CrystallizerRecipes crys = new CrystallizerRecipes();
        crys.deleteRecipes();
        crys.registerDefaults();
        CrystallizerRecipes.CrystallizerRecipe rebarRec = CrystallizerRecipes.getOutput(new ItemStack(ModBlocks.rebar), Fluids.CONCRETE);
        assertNotNull(rebarRec);
        assertEquals(1, rebarRec.output.getCount());

        // REL-215: AssemblyMachineRecipes ass.chemplantAlt
        AssemblyMachineRecipes.INSTANCE.deleteRecipes();
        AssemblyMachineRecipes.INSTANCE.registerDefaults();
        assertNotNull(AssemblyMachineRecipes.INSTANCE.recipeNameMap.get("ass.chemplantAlt"));

        // REL-216: PUREXRecipes flashgold/flashlead
        PUREXRecipes.INSTANCE.deleteRecipes();
        PUREXRecipes.INSTANCE.registerDefaults();
        GenericRecipe fg = PUREXRecipes.INSTANCE.recipeNameMap.get("purex.flashgold");
        assertNotNull(fg);
        assertEquals(2, fg.outputItem[0].getSingle().getCount());
        assertNotNull(PUREXRecipes.INSTANCE.recipeNameMap.get("purex.flashlead"));

        // REL-278: MixerRecipes LYE from wood ash
        MixerRecipes mix = new MixerRecipes();
        mix.deleteRecipes();
        mix.registerDefaults();
        MixerRecipes.MixerRecipe[] lyeRecs = MixerRecipes.getOutput(Fluids.LYE);
        assertNotNull(lyeRecs);
        assertTrue(Arrays.stream(lyeRecs).anyMatch(r -> r.output == 100 && r.input1 != null && r.input1.fill == 100));

        // REL-302: CrucibleRecipes steel requires flux & duration 20
        CrucibleRecipes.INSTANCE.deleteRecipes();
        CrucibleRecipes.INSTANCE.registerDefaults();
        CrucibleRecipe steel = CrucibleRecipes.INSTANCE.recipeNameMap.get("crucible.steel");
        assertNotNull(steel);
        assertEquals(20, steel.frequency);
        assertTrue(Arrays.stream(steel.input).anyMatch(m -> m.material == Mats.MAT_FLUX));

        // REL-241: the validated recipe must survive registration.
        assertNotNull(AssemblyMachineRecipes.INSTANCE.recipeNameMap.get("ass.machineschrabidiumbattery"));

        // REL-114: white crayon (meta 15) craftable
        PowderRecipes.register();
        boolean foundWhiteCrayon = false;
        for (IRecipe r : ForgeRegistries.RECIPES.getValuesCollection()) {
            ItemStack out = r.getRecipeOutput();
            if (!out.isEmpty() && out.getItem() == ModItems.crayon && out.getMetadata() == 15) {
                foundWhiteCrayon = true;
                break;
            }
        }
        assertTrue(foundWhiteCrayon, "White crayon (meta 15) must have a crafting recipe");

        // REL-238: Shredder lapis dust oredict
        ShredderRecipes shredder = new ShredderRecipes();
        shredder.deleteRecipes();
        shredder.registerDefaults();
        ItemStack cobaltTiny = ShredderRecipes.getShredderResult(new ItemStack(ModItems.powder_lapis));
        assertNotNull(cobaltTiny);
        assertEquals(ModItems.powder_cobalt_tiny, cobaltTiny.getItem());
    }

    @Test
    void machineAndEntityFixes() {
        // REL-052 + REL-115: Liquefactor & Solidifier 60t + NBT power/progress
        assertEquals(60, TileEntityMachineLiquefactor.processTimeBase);
        assertEquals(60, TileEntityMachineSolidifier.processTimeBase);

        TileEntityMachineLiquefactor liq = new TileEntityMachineLiquefactor();
        liq.power = 12345L;
        liq.progress = 37;
        NBTTagCompound liqTag = liq.writeToNBT(new NBTTagCompound());
        TileEntityMachineLiquefactor liq2 = new TileEntityMachineLiquefactor();
        liq2.readFromNBT(liqTag);
        assertEquals(12345L, liq2.power);
        assertEquals(37, liq2.progress);

        TileEntityMachineSolidifier sol = new TileEntityMachineSolidifier();
        sol.power = 54321L;
        sol.progress = 41;
        NBTTagCompound solTag = sol.writeToNBT(new NBTTagCompound());
        TileEntityMachineSolidifier sol2 = new TileEntityMachineSolidifier();
        sol2.readFromNBT(solTag);
        assertEquals(54321L, sol2.power);
        assertEquals(41, sol2.progress);

        // REL-069: charcoal -> WOOD ash
        assertEquals(ItemEnums.EnumAshType.WOOD, TileEntityFireboxBase.getAshFromFuel(new ItemStack(Items.COAL, 1, 1)));

        // REL-102: Powered condenser 0.95 tolerance
        TileEntityCondenserPowered cond = new TileEntityCondenserPowered();
        cond.power = 950L; // 95% of 100 * 10 = 1000
        assertTrue(cond.extraCondition(100));
        cond.power = 900L;
        assertFalse(cond.extraCondition(100));

        // REL-177: Diesel tank 16,000 mB
        TileEntityMachineDiesel diesel = new TileEntityMachineDiesel();
        assertEquals(16_000, diesel.tank.getMaxFill());

        // REL-232: Pedestal is tickable for golden defuser
        assertTrue(ITickable.class.isAssignableFrom(BlockPedestal.TileEntityPedestal.class));

        // REL-261: Cargo elevator render distance > 100 blocks
        TileEntityCargoElevator elev = new TileEntityCargoElevator();
        assertEquals(65536.0D, elev.getMaxRenderDistanceSquared(), 0.001D);

        // REL-315: Bricked furnace canExtractItem
        TileEntityFurnaceBrick brick = new TileEntityFurnaceBrick();
        assertFalse(brick.canExtractItem(0, ItemStack.EMPTY, 1));
        assertFalse(brick.canExtractItem(1, ItemStack.EMPTY, 1));
        assertTrue(brick.canExtractItem(2, ItemStack.EMPTY, 1));
    }

    @Test
    void combatTooltipAndLangFixes() throws Exception {
        // REL-076: Morning glory damage & emerald DT negation
        assertEquals(30F, XFactoryEnergy.GUN_MORNING_GLORY_DAMAGE.get(), 0.001F);

        // REL-058: RPA damage resistance
        DamageResistanceHandler.init();
        java.lang.reflect.Field setStatsField = DamageResistanceHandler.class.getDeclaredField("setStats");
        setStatsField.setAccessible(true);
        Map<?, ?> setStats = (Map<?, ?>) setStatsField.get(null);
        Object rpa = setStats.get(new Tuple.Quartet<>(ModItems.rpa_helmet, ModItems.rpa_plate, ModItems.rpa_legs, ModItems.rpa_boots));
        assertNotNull(rpa);
        java.lang.reflect.Field catResField = rpa.getClass().getDeclaredField("categoryResistances");
        catResField.setAccessible(true);
        Map<?, ?> catRes = (Map<?, ?>) catResField.get(rpa);
        DamageResistanceHandler.Resistance phys = (DamageResistanceHandler.Resistance) catRes.get("EXPL"); // sanity non-null map check
        java.lang.reflect.Field fPhys = DamageResistanceHandler.class.getDeclaredField("CATEGORY_PHYSICAL");
        java.lang.reflect.Field fFire = DamageResistanceHandler.class.getDeclaredField("CATEGORY_FIRE");
        java.lang.reflect.Field fEnergy = DamageResistanceHandler.class.getDeclaredField("CATEGORY_ENERGY");
        fPhys.setAccessible(true);
        fFire.setAccessible(true);
        fEnergy.setAccessible(true);
        DamageResistanceHandler.Resistance rPhys = (DamageResistanceHandler.Resistance) catRes.get(fPhys.get(null));
        DamageResistanceHandler.Resistance rFire = (DamageResistanceHandler.Resistance) catRes.get(fFire.get(null));
        DamageResistanceHandler.Resistance rEnergy = (DamageResistanceHandler.Resistance) catRes.get(fEnergy.get(null));
        assertEquals(50F, rPhys.threshold, 0.001F);
        assertEquals(0.75F, rPhys.resistance, 0.001F);
        assertEquals(25F, rFire.threshold, 0.001F);
        assertEquals(30F, rEnergy.threshold, 0.001F);

        // REL-213: item.battery_sc.desc present in EN and RU lang
        for (String path : new String[]{"/assets/hbm/lang/en_US.lang", "/assets/hbm/lang/ru_RU.lang"}) {
            Map<String, String> lang = loadLang(path);
            assertTrue(lang.containsKey("item.battery_sc.desc"), "Missing item.battery_sc.desc in " + path);
        }
    }

    private static Map<String, String> loadLang(String resourcePath) throws Exception {
        Map<String, String> map = new HashMap<>();
        try (InputStream is = W05AuditFixesTest.class.getResourceAsStream(resourcePath)) {
            assertNotNull(is, "Missing lang file " + resourcePath);
            BufferedReader br = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8));
            String line;
            while ((line = br.readLine()) != null) {
                int idx = line.indexOf('=');
                if (idx > 0) map.put(line.substring(0, idx).trim(), line.substring(idx + 1).trim());
            }
        }
        return map;
    }
}
