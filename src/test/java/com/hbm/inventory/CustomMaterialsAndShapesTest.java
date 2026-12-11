package com.hbm.inventory;

import com.hbm.inventory.material.MaterialShapes;
import com.hbm.inventory.material.Mats;
import com.hbm.inventory.material.NTMMaterial;
import com.hbm.items.ModItems;
import com.hbm.items.machine.ItemMold;
import com.hbm.items.special.ItemAutogen;
import com.hbm.main.MainRegistry;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraftforge.oredict.OreDictionary;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

public class CustomMaterialsAndShapesTest {

	@BeforeAll
	static void bootstrap() throws Exception {
		Method m = Class.forName("com.hbm.inventory.DataConsumerRecipeTest").getDeclaredMethod("bootstrap");
		m.setAccessible(true);
		m.invoke(null);
	}

	@Test
	void nuggetAutogenCoversSevenMetalsWithoutDuplicatingExistingNuggets() {
		assertInstanceOf(ItemAutogen.class, ModItems.nugget_raw);
		assertEquals(MaterialShapes.NUGGET, ((ItemAutogen) ModItems.nugget_raw).getShape());

		Set<NTMMaterial> expected = new HashSet<>(Arrays.asList(
				Mats.MAT_TITANIUM, Mats.MAT_COPPER, Mats.MAT_TUNGSTEN,
				Mats.MAT_ALUMINIUM, Mats.MAT_BORON, Mats.MAT_SODIUM, Mats.MAT_LITHIUM));
		for (NTMMaterial mat : expected) {
			assertTrue(mat.autogen.contains(MaterialShapes.NUGGET), mat.names[0] + " must autogen NUGGET");
		}
		// Existing hand-made nugget metals must NOT be duplicated by nugget_raw
		assertFalse(Mats.MAT_GOLD.autogen.contains(MaterialShapes.NUGGET));
		assertFalse(Mats.MAT_LEAD.autogen.contains(MaterialShapes.NUGGET));
		assertFalse(Mats.MAT_URANIUM.autogen.contains(MaterialShapes.NUGGET));
		assertFalse(Mats.MAT_STRONTIUM.autogen.contains(MaterialShapes.NUGGET));

		// Existing extension IDs preserved
		assertSame(Mats.MAT_METEOR, Mats.matById.get(20006));
		assertSame(Mats.MAT_TUNGCAR, Mats.matById.get(20007));
	}

	@Test
	void customMatsAndMultiMoldShapesLoadFromJson(@TempDir Path tmpDir) throws Exception {
		File prevDir = MainRegistry.configHbmDir;
		try {
			MainRegistry.configHbmDir = tmpDir.toFile();
			Mats.customMatsInit();
			File matsFile = tmpDir.resolve("hbmMats.json").toFile();
			assertTrue(matsFile.exists(), "hbmMats.json default must be generated");
			NTMMaterial demo = Mats.matByName.get("DemoMat");
			assertNotNull(demo, "DemoMat must be registered");
			assertEquals(20100, demo.id);
			assertTrue(demo.autogen.contains(MaterialShapes.DENSEWIRE));

			// Custom shapes JSON with MULTIPLE molds (1x S and 9x L) for one shape
			File shapesFile = tmpDir.resolve("hbmShapes.json").toFile();
			String customJson = "{\n"
					+ "  \"demoshape\": {\n"
					+ "    \"quantity\": 288,\n"
					+ "    \"materials\": [\"Iron\", \"Steel\", \"DemoMat\"],\n"
					+ "    \"molds\": [\n"
					+ "      { \"size\": \"S\", \"castAmount\": 1 },\n"
					+ "      { \"size\": \"L\", \"castAmount\": 9 }\n"
					+ "    ]\n"
					+ "  }\n"
					+ "}";
			Files.write(shapesFile.toPath(), customJson.getBytes(StandardCharsets.UTF_8));

			MaterialShapes.customShapesInit();
			ModItems.registerCustomShapeItems();

			MaterialShapes demoShape = MaterialShapes.prefixByName.get("demoshape");
			assertNotNull(demoShape, "demoshape must be registered");
			assertEquals(288, demoShape.q(1));
			assertTrue(Mats.MAT_IRON.autogen.contains(demoShape));
			assertTrue(demo.autogen.contains(demoShape));

			boolean hasSmallMold = ItemMold.moldById.values().stream()
					.anyMatch(m -> m instanceof ItemMold.MoldShape && ((ItemMold.MoldShape) m).shape == demoShape && m.size == 0 && ((ItemMold.MoldShape) m).amount == 1 && m.id >= 100 && m.id < 200);
			boolean hasLargeMold = ItemMold.moldById.values().stream()
					.anyMatch(m -> m instanceof ItemMold.MoldShape && ((ItemMold.MoldShape) m).shape == demoShape && m.size == 1 && ((ItemMold.MoldShape) m).amount == 9 && m.id >= 200);
			assertTrue(hasSmallMold, "Small 1x mold for demoshape must be registered in ID range 100..199");
			assertTrue(hasLargeMold, "Large 9x mold for demoshape must be registered in ID range 200+");

			boolean hasCustomItem = MaterialShapes.customShapesItem.stream()
					.anyMatch(i -> i instanceof ItemAutogen && ((ItemAutogen) i).getShape() == demoShape);
			assertTrue(hasCustomItem, "Custom shape ItemAutogen must be registered");
		} finally {
			MainRegistry.configHbmDir = prevDir;
		}
	}

	@Test
	void oreDictRegistersNuggetRawForTargetMetals() {
		OreDictManager.registerOres();
		for (String oreName : new String[] {"nuggetTungsten", "nuggetCopper", "nuggetAluminum", "nuggetBoron", "nuggetTitanium", "nuggetSodium", "nuggetLithium"}) {
			boolean found = OreDictionary.getOres(oreName).stream().anyMatch(s -> s.getItem() == ModItems.nugget_raw);
			assertTrue(found, "Expected OreDict " + oreName + " to include nugget_raw");
		}
	}

	@Test
	void moldNuggetProducesNuggetRawForTungstenCopperAluminiumBoron() {
		OreDictManager.registerOres();
		ItemMold.Mold nuggetMold = ItemMold.moldById.get(0);
		assertNotNull(nuggetMold);
		for (NTMMaterial mat : new NTMMaterial[] {Mats.MAT_TUNGSTEN, Mats.MAT_COPPER, Mats.MAT_ALUMINIUM, Mats.MAT_TITANIUM, Mats.MAT_SODIUM, Mats.MAT_LITHIUM}) {
			ItemStack out = nuggetMold.getOutput(mat);
			assertFalse(out.isEmpty(), "Nugget mold must cast " + mat.names[0]);
			assertEquals(ModItems.nugget_raw, out.getItem());
			assertEquals(mat.id, out.getMetadata());
		}
		ItemStack boronOut = nuggetMold.getOutput(Mats.MAT_BORON);
		assertFalse(boronOut.isEmpty(), "Nugget mold must cast Boron");
		assertTrue(boronOut.getItem() == ModItems.fragment_boron || boronOut.getItem() == ModItems.nugget_raw);
	}
}
