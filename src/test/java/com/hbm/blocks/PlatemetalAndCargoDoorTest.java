package com.hbm.blocks;

import com.hbm.blocks.BlockEnums.PlatemetalType;
import com.hbm.blocks.generic.BlockDoorGeneric;
import com.hbm.blocks.generic.BlockPlatemetal;
import com.hbm.interfaces.IDoor.DoorState;
import com.hbm.inventory.recipes.AssemblyMachineRecipes;
import com.hbm.inventory.recipes.anvil.AnvilRecipes;
import com.hbm.inventory.recipes.loader.GenericRecipe;
import com.hbm.items.ModItems;
import com.hbm.lib.HBMSoundHandler;
import com.hbm.tileentity.DoorDecl;
import net.minecraft.block.Block;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Method;

import static org.junit.jupiter.api.Assertions.*;

public class PlatemetalAndCargoDoorTest {

	@BeforeAll
	static void bootstrap() throws Exception {
		Method m = Class.forName("com.hbm.inventory.DataConsumerRecipeTest").getDeclaredMethod("bootstrap");
		m.setAccessible(true);
		m.invoke(null);
	}

	@Test
	void platemetalEnumHas15ColorsExcludingBrown() {
		assertEquals(15, PlatemetalType.VALUES.length);
		assertEquals(PlatemetalType.BASE, PlatemetalType.VALUES[0]);
		assertEquals(PlatemetalType.ORANGE, PlatemetalType.VALUES[14]);
		for (PlatemetalType t : PlatemetalType.VALUES) {
			assertNotEquals("BROWN", t.name());
		}
	}

	@Test
	void platemetalBlockSoundTypeAndTranslationKeys() {
		assertInstanceOf(BlockPlatemetal.class, ModBlocks.platemetal);
		BlockPlatemetal block = (BlockPlatemetal) ModBlocks.platemetal;
		assertEquals(ModSoundTypes.platemetal, block.getSoundType());
		assertEquals(HBMSoundHandler.platemetalPlace, ModSoundTypes.platemetal.getPlaceSound());
		assertEquals(HBMSoundHandler.platemetalPlace, ModSoundTypes.platemetal.getBreakSound());
		assertEquals(HBMSoundHandler.platemetalStep, ModSoundTypes.platemetal.getStepSound());
		assertEquals("tile.platemetal.base", block.enumToTranslationKey(PlatemetalType.BASE));
		assertEquals("tile.platemetal.orange", block.enumToTranslationKey(PlatemetalType.ORANGE));
	}

	@Test
	void cargoDoorBlockDeclAnimationsAndBounds() {
		assertInstanceOf(BlockDoorGeneric.class, ModBlocks.cargo_door);
		BlockDoorGeneric door = (BlockDoorGeneric) ModBlocks.cargo_door;
		assertSame(DoorDecl.CARGO_DOOR, door.type);
		assertFalse(door.isRadResistant);

		assertEquals(60, DoorDecl.CARGO_DOOR.timeToOpen());
		assertArrayEquals(new int[] {2, 0, 0, 0, 1, 1}, DoorDecl.CARGO_DOOR.getDimensions());
		assertEquals(1, DoorDecl.CARGO_DOOR.getDoorOpenRanges().length);
		assertArrayEquals(new int[] {-1, -1, 0, 3, 3, 1}, DoorDecl.CARGO_DOOR.getDoorOpenRanges()[0]);
		assertEquals(HBMSoundHandler.garage, DoorDecl.CARGO_DOOR.getOpenSoundLoop());
		assertEquals(HBMSoundHandler.garage_stop, DoorDecl.CARGO_DOOR.getOpenSoundEnd());
		assertEquals(HBMSoundHandler.garage, DoorDecl.CARGO_DOOR.getCloseSoundLoop());
		assertEquals(HBMSoundHandler.garage_stop, DoorDecl.CARGO_DOOR.getCloseSoundEnd());
		assertEquals(2.0F, DoorDecl.CARGO_DOOR.getSoundVolume());

		assertNotNull(DoorDecl.CARGO_DOOR.getBusAnimation(DoorState.OPENING, (byte) 0));
		assertNotNull(DoorDecl.CARGO_DOOR.getBusAnimation(DoorState.CLOSING, (byte) 0));
		assertNull(DoorDecl.CARGO_DOOR.getBusAnimation(DoorState.OPEN, (byte) 0));
		assertEquals(1, DoorDecl.CARGO_DOOR.getSkinCount());

		assertEquals(new AxisAlignedBB(0, 0, 0.375, 1, 1, 0.625),
				DoorDecl.CARGO_DOOR.getBlockBound(new BlockPos(0, 1, 0), false));
		assertEquals(new AxisAlignedBB(0, 0.25, 0.375, 1, 1, 0.625),
				DoorDecl.CARGO_DOOR.getBlockBound(new BlockPos(0, 2, 0), true));
		assertEquals(new AxisAlignedBB(0, 0, 0.375, 1, 0.125, 0.625),
				DoorDecl.CARGO_DOOR.getBlockBound(new BlockPos(0, 0, 0), true));
	}

	@Test
	void cargoDoorAssemblyRecipeAndPlatemetalAnvilRecipes() {
		AssemblyMachineRecipes.INSTANCE.recipeOrderedList.clear();
		AssemblyMachineRecipes.INSTANCE.recipeNameMap.clear();
		AssemblyMachineRecipes.INSTANCE.registerDefaults();
		GenericRecipe cargo = AssemblyMachineRecipes.INSTANCE.recipeNameMap.get("ass.cargodoor");
		assertNotNull(cargo, "ass.cargodoor must be registered");
		assertEquals(ModBlocks.cargo_door, Block.getBlockFromItem(cargo.getIcon().getItem()));
		assertEquals(5, cargo.inputItem.length);

		AnvilRecipes.constructionRecipes.clear();
		AnvilRecipes.registerConstruction();
		boolean hasMake = AnvilRecipes.getConstruction().stream().anyMatch(r ->
				r.tierLower == 1
						&& r.output.size() == 1
						&& r.output.get(0).stack.getItem() == net.minecraft.item.Item.getItemFromBlock(ModBlocks.platemetal)
						&& r.output.get(0).stack.getCount() == 4
						&& r.output.get(0).stack.getItemDamage() == 0);
		boolean hasRecycle = AnvilRecipes.getConstruction().stream().anyMatch(r ->
				r.tierLower == 1
						&& r.input.size() == 1
						&& r.input.get(0).matchesRecipe(new ItemStack(ModBlocks.platemetal, 4, 0), true)
						&& r.output.size() == 1
						&& r.output.get(0).stack.getItem() == ModItems.plate_iron
						&& r.output.get(0).stack.getCount() == 1);
		assertTrue(hasMake, "Tier 1 iron plate -> 4x platemetal anvil recipe must exist");
		assertTrue(hasRecycle, "Tier 1 4x platemetal -> 1x plate_iron anvil recipe must exist");
	}
}
