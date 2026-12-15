package com.hbm.world.gen.nbt;

import com.hbm.compat.StructureLegacyRemap;
import com.hbm.config.StructureConfig;
import com.hbm.items.special.ItemBedrockOreBase;
import com.hbm.items.special.ItemBedrockOreNew;
import com.hbm.items.tool.ItemOreDensityScanner;
import com.hbm.main.StructureManager;
import com.hbm.world.gen.NTMWorldGenerator;
import net.minecraft.init.Biomes;
import net.minecraft.nbt.CompressedStreamTools;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagInt;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.text.TextFormatting;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.io.BufferedReader;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Random;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

public class WorldgenAndBedrockScanningTest {

	@BeforeAll
	static void bootstrap() throws Exception {
		Method m = Class.forName("com.hbm.inventory.DataConsumerRecipeTest").getDeclaredMethod("bootstrap");
		m.setAccessible(true);
		m.invoke(null);
	}

	@Test
	void bedrockOreDensitySnapsPerChunkIncludingNegativeCoordsAndFortuneColor() {
		for (int chunkX : new int[]{-5, -1, 0, 1, 13}) {
			for (int chunkZ : new int[]{-3, -1, 0, 4}) {
				int cx = (chunkX << 4) + 8;
				int cz = (chunkZ << 4) + 8;
				for (ItemBedrockOreNew.BedrockOreType type : ItemBedrockOreNew.BedrockOreType.VALUES) {
					double centerVal = ItemBedrockOreBase.getOreLevel(cx, cz, type);
					assertEquals(centerVal, ItemBedrockOreBase.getOreLevel(chunkX << 4, chunkZ << 4, type), 1e-12);
					assertEquals(centerVal, ItemBedrockOreBase.getOreLevel((chunkX << 4) + 15, (chunkZ << 4) + 15, type), 1e-12);
					assertEquals(centerVal, ItemBedrockOreBase.getOreLevel((chunkX << 4) + 3, (chunkZ << 4) + 12, type), 1e-12);
				}
			}
		}

		// Negative boundary: -16..-1 is chunk -1, -17 is chunk -2
		Set<Double> distinctAcrossNeighbors = new HashSet<>();
		for (int cx = -4; cx <= 4; cx++) {
			distinctAcrossNeighbors.add(ItemBedrockOreBase.getOreLevel((cx << 4) + 8, 8, ItemBedrockOreNew.BedrockOreType.LIGHT_METAL));
		}
		assertTrue(distinctAcrossNeighbors.size() > 1, "Neighboring chunks should produce distinct bedrock ore densities");

		assertEquals(TextFormatting.LIGHT_PURPLE, ItemOreDensityScanner.getColor(2.01D));
		assertEquals(TextFormatting.AQUA, ItemOreDensityScanner.getColor(2.0D));
		assertEquals(TextFormatting.AQUA, ItemOreDensityScanner.getColor(1.9D));
		assertEquals(TextFormatting.DARK_RED, ItemOreDensityScanner.getColor(0.05D));
	}

	@Test
	void nbtStructureSafelyHandlesMissingAndCorruptSizeFiles() throws Exception {
		NBTStructure missing = new NBTStructure(new ResourceLocation("hbm", "structures/nonexistent_test_file_xyz.nbt"));
		Field loadedField = NBTStructure.class.getDeclaredField("isLoaded");
		loadedField.setAccessible(true);
		Field nameField = NBTStructure.class.getDeclaredField("name");
		nameField.setAccessible(true);
		assertFalse(loadedField.getBoolean(missing), "Missing NBT file must leave isLoaded=false");
		assertEquals("structures/nonexistent_test_file_xyz.nbt", nameField.get(missing));

		// Constructing a Start with an unloaded structure must not throw NPE
		SpawnCondition cond = new SpawnCondition("test_missing_struct_w03") {{
			structure = new JigsawPiece("test_missing_piece_w03", missing, 0);
		}};
		NBTStructure.Start start = new NBTStructure.Start(null, new Random(1L), cond, 0, 0);
		assertTrue(start.getComponents().isEmpty(), "Unloaded structure must produce zero components safely");

		// Out-of-bounds block in NBT must be skipped without ArrayIndexOutOfBoundsException
		NBTTagCompound root = new NBTTagCompound();
		NBTTagList sizeTag = new NBTTagList();
		sizeTag.appendTag(new NBTTagInt(2));
		sizeTag.appendTag(new NBTTagInt(2));
		sizeTag.appendTag(new NBTTagInt(2));
		root.setTag("size", sizeTag);

		NBTTagList palette = new NBTTagList();
		NBTTagCompound p0 = new NBTTagCompound();
		p0.setString("Name", "minecraft:stone");
		NBTTagCompound props = new NBTTagCompound();
		props.setString("meta", "0");
		p0.setTag("Properties", props);
		palette.appendTag(p0);
		root.setTag("palette", palette);

		NBTTagList blocks = new NBTTagList();
		NBTTagCompound badBlock = new NBTTagCompound();
		badBlock.setInteger("state", 0);
		NBTTagList badPos = new NBTTagList();
		badPos.appendTag(new NBTTagInt(99));
		badPos.appendTag(new NBTTagInt(0));
		badPos.appendTag(new NBTTagInt(0));
		badBlock.setTag("pos", badPos);
		blocks.appendTag(badBlock);
		root.setTag("blocks", blocks);

		ByteArrayOutputStream baos = new ByteArrayOutputStream();
		CompressedStreamTools.writeCompressed(root, baos);

		Method loadMethod = NBTStructure.class.getDeclaredMethod("loadStructure", InputStream.class);
		loadMethod.setAccessible(true);
		loadMethod.invoke(missing, new ByteArrayInputStream(baos.toByteArray()));
		assertTrue(loadedField.getBoolean(missing), "Structure with out-of-bounds block should still load safely by skipping bad block");
	}

	@Test
	void eightNewStructuresLoadAndRegisterWithExpectedBiomesAndLegacyRemaps() throws Exception {
		Field loadedField = NBTStructure.class.getDeclaredField("isLoaded");
		loadedField.setAccessible(true);
		Field nameField = NBTStructure.class.getDeclaredField("name");
		nameField.setAccessible(true);

		NBTStructure[] newStructs = {
				StructureManager.water_pump,
				StructureManager.dead_dish_small,
				StructureManager.tower_base,
				StructureManager.repeater_radio,
				StructureManager.falloutshelter_house,
				StructureManager.abandoned_arcticstation,
				StructureManager.military_base,
				StructureManager.submarine
		};
		for (NBTStructure s : newStructs) {
			assertNotNull(s);
			String sName = String.valueOf(nameField.get(s));
			assertTrue(loadedField.getBoolean(s), "Structure failed to load: " + sName);
			assertNotNull(s.size, "Structure size null: " + sName);
			assertTrue(s.size.x > 0 && s.size.y > 0 && s.size.z > 0, "Invalid dimensions for " + sName);
		}

		// Legacy block substitutions for blocks used in the new 1.7.10 NBT files
		assertEquals("hbm:hev_battery_block", StructureLegacyRemap.remapLegacyBlockName("hbm:tile.hev_battery"));
		assertEquals("hbm:concrete_smooth_stairs", StructureLegacyRemap.remapLegacyBlockName("hbm:tile.asphalt_stairs"));
		assertEquals("minecraft:planks", StructureLegacyRemap.remapLegacyBlockName("hbm:tile.wood_structure"));

		// Register worldgen structures and verify spawn conditions (including REL-156 tower_base non-sandy)
		Field namedMapField = NBTStructure.class.getDeclaredField("namedMap");
		namedMapField.setAccessible(true);
		@SuppressWarnings("unchecked")
		Map<String, SpawnCondition> namedMap = (Map<String, SpawnCondition>) namedMapField.get(null);
		if (!namedMap.containsKey("tower_base")) {
			new NTMWorldGenerator();
		}
		for (String name : Arrays.asList("water_pump", "dead_dish_small", "tower_base", "falloutshelter_house", "abandoned_arcticstation", "military_base", "submarine")) {
			assertTrue(namedMap.containsKey(name), "Missing registered structure: " + name);
		}

		SpawnCondition towerBase = namedMap.get("tower_base");
		assertFalse(towerBase.isValid(Biomes.DESERT), "tower_base must NOT spawn in sandy biomes (REL-156)");
		assertTrue(towerBase.isValid(Biomes.PLAINS), "tower_base should spawn in plains");

		SpawnCondition house = namedMap.get("falloutshelter_house");
		assertTrue(house.isValid(Biomes.PLAINS), "falloutshelter_house must spawn in plains");
		assertFalse(house.isValid(Biomes.DESERT), "falloutshelter_house must not spawn in desert");

		SpawnCondition milBase = namedMap.get("military_base");
		assertTrue(milBase.isValid(Biomes.ICE_PLAINS), "military_base must spawn in snowy biomes");
		assertFalse(milBase.isValid(Biomes.PLAINS), "military_base must not spawn in plains");

		SpawnCondition sub = namedMap.get("submarine");
		assertTrue(sub.isValid(Biomes.OCEAN) && sub.isValid(Biomes.DEEP_OCEAN), "submarine must spawn in ocean/deep ocean");
		assertFalse(sub.isValid(Biomes.PLAINS));

		assertTrue(StructureConfig.towerBaseSpawnWeight > 0);
		assertTrue(StructureConfig.militaryBaseSpawnWeight > 0);
		assertTrue(StructureConfig.submarineSpawnWeight > 0);

		for (String lang : Arrays.asList("/assets/hbm/lang/en_us.lang", "/assets/hbm/lang/ru_ru.lang")) {
			Map<String, String> map = loadLang(lang);
			assertTrue(map.containsKey("chat.surveyscanner.bedrock_oil"), lang + " missing chat.surveyscanner.bedrock_oil");
		}
	}

	private static Map<String, String> loadLang(String resource) throws Exception {
		Map<String, String> map = new HashMap<>();
		try (InputStream in = WorldgenAndBedrockScanningTest.class.getResourceAsStream(resource)) {
			assertNotNull(in);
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
