package com.hbm.inventory;

import com.hbm.config.GeneralConfig;
import com.hbm.inventory.RecipesCommon.AStack;
import com.hbm.inventory.RecipesCommon.ComparableStack;
import com.hbm.inventory.RecipesCommon.OreDictStack;
import com.hbm.inventory.fluid.FluidStack;
import com.hbm.inventory.fluid.Fluids;
import com.hbm.inventory.fluid.trait.FluidTraitSimple;
import com.hbm.inventory.material.MaterialShapes;
import com.hbm.inventory.material.Mats;
import com.hbm.inventory.recipes.ArcFurnaceRecipes;
import com.hbm.inventory.recipes.AssemblyMachineRecipes;
import com.hbm.inventory.recipes.CentrifugeRecipes;
import com.hbm.inventory.recipes.ChemicalPlantRecipes;
import com.hbm.inventory.recipes.PlasmaForgeRecipes;
import com.hbm.inventory.recipes.PyroOvenRecipes;
import com.hbm.inventory.recipes.RotaryFurnaceRecipes;
import com.hbm.inventory.recipes.loader.GenericRecipe;
import com.hbm.items.ItemEnums.EnumChunkType;
import com.hbm.items.ItemEnums.EnumExpensiveType;
import com.hbm.items.ModItems;
import com.hbm.items.special.ItemBedrockOreNew;
import com.hbm.render.misc.EnumSymbol;
import net.minecraft.item.ItemStack;
import net.minecraftforge.oredict.OreDictionary;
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

public class IlmeniteAndExpensiveModeTest {

	@BeforeAll
	static void bootstrap() throws Exception {
		Method m = Class.forName("com.hbm.inventory.DataConsumerRecipeTest").getDeclaredMethod("bootstrap");
		m.setAccessible(true);
		m.invoke(null);
		OreDictManager.registerOres();
	}

	@Test
	void ilmeniteFluidMaterialEnumsAndLocalization() throws Exception {
		assertNotNull(Fluids.TITANIUM_TETRACHLORIDE);
		assertEquals(163, Fluids.TITANIUM_TETRACHLORIDE.getID());
		assertSame(Fluids.TITANIUM_TETRACHLORIDE, Fluids.fromID(163));
		assertSame(Fluids.TITANIUM_TETRACHLORIDE, Fluids.fromName("TITANIUM_TETRACHLORIDE"));
		assertEquals(EnumSymbol.NOWATER, Fluids.TITANIUM_TETRACHLORIDE.symbol);
		assertTrue(Fluids.TITANIUM_TETRACHLORIDE.hasTrait(FluidTraitSimple.FT_Liquid.class));
		int aluminaIdx = Fluids.metaOrder.indexOf(Fluids.ALUMINA);
		int ticl4Idx = Fluids.metaOrder.indexOf(Fluids.TITANIUM_TETRACHLORIDE);
		assertTrue(aluminaIdx >= 0 && ticl4Idx == aluminaIdx + 1, "TITANIUM_TETRACHLORIDE must follow ALUMINA in metaOrder");

		assertEquals(4, EnumChunkType.ILMENITE.ordinal());
		assertEquals(10, EnumExpensiveType.CMB_TUBES.ordinal());

		assertNotNull(Mats.MAT_ILMENITE);
		assertEquals(2201, Mats.MAT_ILMENITE.id);
		assertSame(Mats.MAT_ILMENITE, Mats.matById.get(2201));
		assertTrue(Mats.MAT_ILMENITE.autogen.contains(MaterialShapes.FRAGMENT));
		assertEquals(Mats.MAT_ILMENITE, ItemBedrockOreNew.BedrockOreType.LIGHT_METAL.byproductAcid1.mat);
		assertEquals(6, ItemBedrockOreNew.BedrockOreType.LIGHT_METAL.byproductAcid1.amount);

		ItemStack ilmeniteChunk = new ItemStack(ModItems.chunk_ore, 1, EnumChunkType.ILMENITE.ordinal());
		List<ItemStack> oreEntries = OreDictionary.getOres(OreDictManager.ILMENITE.ingot());
		assertTrue(oreEntries.stream().anyMatch(s -> s.getItem() == ModItems.chunk_ore && s.getMetadata() == EnumChunkType.ILMENITE.ordinal()),
				"ingotIlmenite must contain chunk_ore:ILMENITE");

		for (String res : Arrays.asList(
				"/assets/hbm/textures/gui/fluids/titanium_tetrachloride.png",
				"/assets/hbm/textures/models/tank/tank_titanium_tetrachloride.png",
				"/assets/hbm/textures/items/chunk_ore.ilmenite.png",
				"/assets/hbm/textures/items/item_expensive.cmb_tubes.png")) {
			assertNotNull(IlmeniteAndExpensiveModeTest.class.getResource(res), "Missing resource: " + res);
		}

		for (String lang : Arrays.asList("/assets/hbm/lang/en_us.lang", "/assets/hbm/lang/ru_ru.lang")) {
			Map<String, String> entries = loadLang(lang);
			assertTrue(entries.containsKey("hbmfluid.titanium_tetrachloride"), lang + " missing hbmfluid.titanium_tetrachloride");
			assertTrue(entries.containsKey("hbmmat.ilmenite"), lang + " missing hbmmat.ilmenite");
			assertTrue(entries.containsKey("item.chunk_ore.ilmenite.name"), lang + " missing item.chunk_ore.ilmenite.name");
			assertTrue(entries.containsKey("item.item_expensive.cmb_tubes.name"), lang + " missing item.item_expensive.cmb_tubes.name");
		}
	}

	@Test
	void ilmeniteProcessingChainAcrossMachines() {
		// Centrifuge: oreTitanium -> includes Ilmenite chunk
		CentrifugeRecipes cent = new CentrifugeRecipes();
		cent.deleteRecipes();
		cent.registerDefaults();
		ItemStack[] tiOutputs = CentrifugeRecipes.getOutput(new ItemStack(com.hbm.blocks.ModBlocks.ore_titanium));
		assertNotNull(tiOutputs);
		assertTrue(Arrays.stream(tiOutputs).anyMatch(s -> s.getItem() == ModItems.chunk_ore && s.getMetadata() == EnumChunkType.ILMENITE.ordinal()),
				"Titanium ore centrifuge output must include Ilmenite chunk");

		// Chemical plant: chem.ticl4
		ChemicalPlantRecipes.INSTANCE.deleteRecipes();
		ChemicalPlantRecipes.INSTANCE.registerDefaults();
		GenericRecipe ticl4 = ChemicalPlantRecipes.INSTANCE.recipeNameMap.get("chem.ticl4");
		assertNotNull(ticl4, "chem.ticl4 must be registered");
		assertNotNull(ticl4.outputFluid);
		assertEquals(Fluids.TITANIUM_TETRACHLORIDE, ticl4.outputFluid[0].type);
		assertEquals(4_000, ticl4.outputFluid[0].fill);

		// Arc furnace: Ilmenite -> 3 titanium solid, 3 Ti + 2 Fe fluid
		ArcFurnaceRecipes arc = new ArcFurnaceRecipes();
		arc.deleteRecipes();
		arc.registerDefaults();
		ItemStack ilmeniteChunk = new ItemStack(ModItems.chunk_ore, 1, EnumChunkType.ILMENITE.ordinal());
		ArcFurnaceRecipes.ArcFurnaceRecipe arcRecipe = ArcFurnaceRecipes.getOutput(ilmeniteChunk, false);
		assertNotNull(arcRecipe);
		assertEquals(ModItems.ingot_titanium, arcRecipe.solidOutput.getItem());
		assertEquals(3, arcRecipe.solidOutput.getCount());
		assertNotNull(arcRecipe.fluidOutput);
		assertEquals(2, arcRecipe.fluidOutput.length);
		assertEquals(Mats.MAT_TITANIUM, arcRecipe.fluidOutput[0].material);
		assertEquals(MaterialShapes.INGOT.q(3), arcRecipe.fluidOutput[0].amount);
		assertEquals(Mats.MAT_IRON, arcRecipe.fluidOutput[1].material);
		assertEquals(MaterialShapes.INGOT.q(2), arcRecipe.fluidOutput[1].amount);

		// Pyro oven: 1000 mB TiCl4 -> 125 mB Chlorine + 5 titanium ingots
		PyroOvenRecipes pyro = new PyroOvenRecipes();
		pyro.deleteRecipes();
		pyro.registerDefaults();
		PyroOvenRecipes.PyroOvenRecipe pyroRecipe = PyroOvenRecipes.recipes.stream()
				.filter(r -> r.inputFluid != null && r.inputFluid.type == Fluids.TITANIUM_TETRACHLORIDE)
				.findFirst().orElse(null);
		assertNotNull(pyroRecipe, "PyroOven TiCl4 recipe must exist");
		assertEquals(1_000, pyroRecipe.inputFluid.fill);
		assertEquals(Fluids.CHLORINE, pyroRecipe.outputFluid.type);
		assertEquals(125, pyroRecipe.outputFluid.fill);
		assertEquals(ModItems.ingot_titanium, pyroRecipe.outputItem.getItem());
		assertEquals(5, pyroRecipe.outputItem.getCount());

		// Rotary furnace: fluid-aware recipe lookup disambiguates powder_flux recipes
		RotaryFurnaceRecipes rotary = new RotaryFurnaceRecipes();
		rotary.deleteRecipes();
		rotary.registerDefaults();
		RotaryFurnaceRecipes.RotaryFurnaceRecipe tiRotary = RotaryFurnaceRecipes.getRecipe(
				Fluids.TITANIUM_TETRACHLORIDE, new ItemStack(ModItems.powder_flux, 2));
		assertNotNull(tiRotary, "TiCl4 rotary furnace recipe must match with TiCl4 fluid");
		assertEquals(Mats.MAT_TITANIUM, tiRotary.output.material);
		assertEquals(MaterialShapes.INGOT.q(4), tiRotary.output.amount);

		RotaryFurnaceRecipes.RotaryFurnaceRecipe alRotary = RotaryFurnaceRecipes.getRecipe(
				Fluids.SODIUM_ALUMINATE, new ItemStack(ModItems.powder_flux, 2));
		assertNotNull(alRotary, "Sodium aluminate rotary furnace recipe must still match");
		assertEquals(Mats.MAT_ALUMINIUM, alRotary.output.material);

		assertNull(RotaryFurnaceRecipes.getRecipe(Fluids.NONE, new ItemStack(ModItems.powder_flux, 2)),
				"Empty fluid tank must not match fluid-requiring rotary furnace recipes");
	}

	@Test
	void pyroOvenAndExpensiveModeRecipesInAssemblerAndPlasmaForge() {
		boolean prevEx = GeneralConfig.enableExpensiveMode;
		try {
			// Normal mode checks
			GeneralConfig.enableExpensiveMode = false;
			AssemblyMachineRecipes.INSTANCE.deleteRecipes();
			AssemblyMachineRecipes.INSTANCE.registerDefaults();
			GenericRecipe pyroNormal = AssemblyMachineRecipes.INSTANCE.recipeNameMap.get("ass.pyrooven");
			assertNotNull(pyroNormal);
			assertFalse(containsItem(pyroNormal.inputItem, ModItems.ingot_cft, -1),
					"Normal mode ass.pyrooven must not require fullerite (ingot_cft)");

			PlasmaForgeRecipes.INSTANCE.deleteRecipes();
			PlasmaForgeRecipes.INSTANCE.registerDefaults();
			for (String id : Arrays.asList(
					"plsm.exsteelplating", "plsm.exheavyframe", "plsm.excircuit",
					"plsm.exleadplating", "plsm.exferroplating", "plsm.excomputer",
					"plsm.bronzetubes", "plsm.explastic", "plsm.exgold", "plsm.cmbtubes")) {
				assertNotNull(PlasmaForgeRecipes.INSTANCE.recipeNameMap.get(id), "Missing plasma forge recipe: " + id);
			}

			// Expensive mode checks
			GeneralConfig.enableExpensiveMode = true;
			AssemblyMachineRecipes.INSTANCE.deleteRecipes();
			AssemblyMachineRecipes.INSTANCE.registerDefaults();
			GenericRecipe pyroEx = AssemblyMachineRecipes.INSTANCE.recipeNameMap.get("ass.pyrooven");
			assertNotNull(pyroEx);
			assertTrue(containsItem(pyroEx.inputItem, ModItems.ingot_cft, -1),
					"Expensive mode ass.pyrooven must still require fullerite (ingot_cft)");
			for (String paId : Arrays.asList("ass.quadrupole", "ass.dipole", "ass.source", "ass.detector")) {
				GenericRecipe r = AssemblyMachineRecipes.INSTANCE.recipeNameMap.get(paId);
				assertNotNull(r, "Missing PA recipe: " + paId);
				assertTrue(containsItem(r.inputItem, ModItems.item_expensive, EnumExpensiveType.CMB_TUBES.ordinal()),
						paId + " must require CMB_TUBES in expensive mode");
			}

			PlasmaForgeRecipes.INSTANCE.deleteRecipes();
			PlasmaForgeRecipes.INSTANCE.registerDefaults();
			for (String pfId : Arrays.asList("plsm.icfcell", "plsm.icfcontroller", "plsm.icfvessel", "plsm.icfcore", "ass.fensusan", "plsm.gerald", "plsm.gerald_data")) {
				GenericRecipe r = PlasmaForgeRecipes.INSTANCE.recipeNameMap.get(pfId);
				assertNotNull(r, "Missing PlasmaForge recipe: " + pfId);
				assertTrue(containsItem(r.inputItem, ModItems.item_expensive, EnumExpensiveType.CMB_TUBES.ordinal()),
						pfId + " must require CMB_TUBES in expensive mode");
			}
		} finally {
			GeneralConfig.enableExpensiveMode = prevEx;
		}
	}

	private static boolean containsItem(AStack[] inputs, net.minecraft.item.Item item, int meta) {
		if (inputs == null) return false;
		for (AStack stack : inputs) {
			if (stack instanceof ComparableStack) {
				ComparableStack cs = (ComparableStack) stack;
				if (cs.item == item && (meta < 0 || cs.meta == meta)) return true;
			}
		}
		return false;
	}

	private static Map<String, String> loadLang(String resource) throws Exception {
		Map<String, String> map = new HashMap<>();
		try (InputStream in = IlmeniteAndExpensiveModeTest.class.getResourceAsStream(resource)) {
			assertNotNull(in, "Missing lang resource: " + resource);
			try (BufferedReader br = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))) {
				String line;
				while ((line = br.readLine()) != null) {
					int eq = line.indexOf('=');
					if (eq > 0 && !line.startsWith("#")) {
						map.put(line.substring(0, eq).trim(), line.substring(eq + 1).trim());
					}
				}
			}
		}
		return map;
	}
}
