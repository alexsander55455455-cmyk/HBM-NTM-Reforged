package com.hbm.tileentity;

import com.hbm.blocks.BlockDummyable;
import com.hbm.blocks.ModBlocks;
import com.hbm.blocks.machine.MachineBigAssTank;
import com.hbm.config.GeneralConfig;
import com.hbm.inventory.fluid.Fluids;
import com.hbm.inventory.material.Mats;
import com.hbm.inventory.recipes.AssemblyMachineRecipes;
import com.hbm.inventory.recipes.anvil.AnvilRecipes;
import com.hbm.inventory.recipes.loader.GenericRecipe;
import com.hbm.items.ModItems;
import com.hbm.lib.ForgeDirection;
import com.hbm.tileentity.TilePort.PortDef;
import com.hbm.tileentity.machine.TileEntityBarrel;
import com.hbm.tileentity.machine.TileEntityMachineBigAssTank;
import com.hbm.tileentity.machine.TileEntityMachineFluidTank;
import net.minecraft.init.Bootstrap;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.fml.common.Optional;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

public class MachineBigAssTankTest {

	@BeforeAll
	static void bootstrap() throws Exception {
		java.lang.reflect.Method m = Class.forName("com.hbm.inventory.DataConsumerRecipeTest").getDeclaredMethod("bootstrap");
		m.setAccessible(true);
		m.invoke(null);
	}

	@Test
	void blockDimensionsOffsetAndPortsMatchX5846() {
		assertInstanceOf(MachineBigAssTank.class, ModBlocks.machine_bigasstank);
		MachineBigAssTank block = (MachineBigAssTank) ModBlocks.machine_bigasstank;
		assertArrayEquals(new int[] {5, 0, 4, 4, 4, 4}, block.getDimensions());
		assertEquals(6, block.getOffset());
		assertEquals(7, block.getAllDimensions().length);

		for (ForgeDirection dir : new ForgeDirection[] {ForgeDirection.NORTH, ForgeDirection.SOUTH, ForgeDirection.EAST, ForgeDirection.WEST}) {
			int[][] ports = block.getAllPorts(dir);
			assertEquals(2, ports.length);
			assertArrayEquals(new int[] {dir.offsetX * 6, 0, dir.offsetZ * 6, dir.ordinal()}, ports[0]);
			assertArrayEquals(new int[] {-dir.offsetX * 6, 0, -dir.offsetZ * 6, dir.getOpposite().ordinal()}, ports[1]);
		}
	}

	@Test
	void createNewTileEntityMatchesDummyableRanges() {
		MachineBigAssTank block = (MachineBigAssTank) ModBlocks.machine_bigasstank;
		assertNull(block.createNewTileEntity(null, 0));
		assertNull(block.createNewTileEntity(null, 5));
		assertInstanceOf(TileEntityProxyCombo.class, block.createNewTileEntity(null, 6));
		assertInstanceOf(TileEntityProxyCombo.class, block.createNewTileEntity(null, 11));
		assertInstanceOf(TileEntityMachineBigAssTank.class, block.createNewTileEntity(null, 12));
	}

	@Test
	void capacityNameFloorGeometryAndBoundsMatchX5846() {
		TileEntityMachineBigAssTank te = new TileEntityMachineBigAssTank();
		te.setPos(new BlockPos(100, 64, 200));
		assertEquals(16_000_000, te.tankNew.getMaxFill());
		assertEquals("container.bigAssTank", te.getDefaultName());
		assertEquals(16, te.getFloorCount());

		Set<BlockPos> floorPositions = new HashSet<>();
		for (int i = 0; i < te.getFloorCount(); i++) {
			BlockPos p = te.getFloorPosFromIndex(i);
			assertEquals(63, p.getY());
			assertTrue(p.getX() >= 97 && p.getX() <= 103);
			assertTrue(p.getZ() >= 197 && p.getZ() <= 203);
			floorPositions.add(p);
		}
		assertEquals(16, floorPositions.size());

		assertEquals(new net.minecraft.util.math.AxisAlignedBB(94, 64, 194, 107, 69, 207), te.getRenderBoundingBox());
	}

	@Test
	void receiverAndProviderSpeedsHonorModesFillAndTilt() {
		TileEntityMachineBigAssTank te = new TileEntityMachineBigAssTank();
		te.tankNew.setTankType(Fluids.WATER);
		te.tankNew.setFill(0);

		// mode 0: fill only; empty tank -> max(50_000, 16_000_000 / 100) = 160_000
		te.mode = 0;
		assertEquals(160_000L, te.getReceiverSpeed(Fluids.WATER, 0));
		assertEquals(0L, te.getProviderSpeed(Fluids.WATER, 0));

		// mode 1: both; half full (8M) -> max(50_000, 80_000) = 80_000
		te.mode = 1;
		te.tankNew.setFill(8_000_000);
		assertEquals(80_000L, te.getReceiverSpeed(Fluids.WATER, 0));
		assertEquals(80_000L, te.getProviderSpeed(Fluids.WATER, 0));

		// mode 2: empty only; low fill (100k) -> floor at 50_000
		te.mode = 2;
		te.tankNew.setFill(100_000);
		assertEquals(0L, te.getReceiverSpeed(Fluids.WATER, 0));
		assertEquals(50_000L, te.getProviderSpeed(Fluids.WATER, 0));

		// mode 3: disabled
		te.mode = 3;
		assertEquals(0L, te.getReceiverSpeed(Fluids.WATER, 0));
		assertEquals(0L, te.getProviderSpeed(Fluids.WATER, 0));

		// tilted disables both transfer speeds and demand
		te.mode = 1;
		te.tilted = true;
		assertEquals(0L, te.getReceiverSpeed(Fluids.WATER, 0));
		assertEquals(0L, te.getProviderSpeed(Fluids.WATER, 0));
		assertEquals(0L, te.getDemand(Fluids.WATER, 0));
	}

	@Test
	void tilePortsRotateWithFacingMetadata() {
		for (ForgeDirection dir : new ForgeDirection[] {ForgeDirection.NORTH, ForgeDirection.SOUTH, ForgeDirection.EAST, ForgeDirection.WEST}) {
			TileEntityMachineBigAssTank te = new TileEntityMachineBigAssTank() {
				@Override
				public int getBlockMetadata() {
					return dir.ordinal() + BlockDummyable.offset;
				}
			};
			te.setPos(new BlockPos(20, 70, -30));
			PortDef[] ports = te.getPorts();
			assertEquals(2, ports.length);
			assertEquals(new BlockPos(20 + dir.offsetX * 6, 70, -30 + dir.offsetZ * 6), ports[0].portPositions[0]);
			assertEquals(dir, ports[0].portConnections[0].getDir());
			assertEquals(new BlockPos(20 - dir.offsetX * 6, 70, -30 - dir.offsetZ * 6), ports[1].portPositions[0]);
			assertEquals(dir.getOpposite(), ports[1].portConnections[0].getDir());
		}
	}

	@Test
	void persistentNbtPreservesModeAndTankFill() {
		TileEntityMachineBigAssTank src = new TileEntityMachineBigAssTank();
		src.tankNew.setTankType(Fluids.DIESEL);
		src.tankNew.setFill(12_345_678);
		src.mode = 2;

		NBTTagCompound tag = new NBTTagCompound();
		src.writeNBT(tag);

		TileEntityMachineBigAssTank dst = new TileEntityMachineBigAssTank();
		dst.readNBT(tag);
		assertEquals(Fluids.DIESEL, dst.tankNew.getTankType());
		assertEquals(12_345_678, dst.tankNew.getFill());
		assertEquals(2, dst.mode);
	}

	@Test
	void assemblyRecipeAndLegacyBat9000AnvilRecyclingPresent() {
		boolean prevEx = GeneralConfig.enableExpensiveMode;
		try {
			GeneralConfig.enableExpensiveMode = false;
			AssemblyMachineRecipes.INSTANCE.recipeOrderedList.clear();
			AssemblyMachineRecipes.INSTANCE.recipeNameMap.clear();
			AssemblyMachineRecipes.INSTANCE.registerDefaults();
			GenericRecipe bigAss = AssemblyMachineRecipes.INSTANCE.recipeNameMap.get("ass.bigasstank");
			assertNotNull(bigAss, "ass.bigasstank must be registered");
			assertEquals(ModBlocks.machine_bigasstank, net.minecraft.block.Block.getBlockFromItem(bigAss.getIcon().getItem()));
			assertNotNull(AssemblyMachineRecipes.INSTANCE.recipeNameMap.get("ass.bat9k"), "legacy ass.bat9k preserved");
			assertEquals(3, bigAss.inputItem.length);

			GeneralConfig.enableExpensiveMode = true;
			AssemblyMachineRecipes.INSTANCE.recipeOrderedList.clear();
			AssemblyMachineRecipes.INSTANCE.recipeNameMap.clear();
			AssemblyMachineRecipes.INSTANCE.registerDefaults();
			GenericRecipe bigAssEx = AssemblyMachineRecipes.INSTANCE.recipeNameMap.get("ass.bigasstank");
			assertNotNull(bigAssEx, "ass.bigasstank expensive mode must be registered");
			assertEquals(3, bigAssEx.inputItem.length);
		} finally {
			GeneralConfig.enableExpensiveMode = prevEx;
		}

		AnvilRecipes.constructionRecipes.clear();
		AnvilRecipes.registerConstruction();
		boolean foundBatRecycle = AnvilRecipes.getConstruction().stream().anyMatch(r ->
				r.tierLower == 3
						&& r.input.size() == 1
						&& r.input.get(0).matchesRecipe(new ItemStack(ModBlocks.machine_bat9000), true)
						&& r.output.size() == 2
						&& r.output.get(0).stack.getItem() == ModItems.plate_welded
						&& r.output.get(0).stack.getCount() == 4
						&& r.output.get(0).stack.getItemDamage() == Mats.MAT_TCALLOY.id
						&& r.output.get(1).stack.getItem() == ModItems.plate_steel
						&& r.output.get(1).stack.getCount() == 16);
		assertTrue(foundBatRecycle, "REL-197 Tier 3 BAT9000 Anvil recycling recipe must exist");
	}

	@Test
	void openComputersAnnotationsUseLowercaseModIdRel009() {
		Optional.Interface tankOpt = TileEntityMachineFluidTank.class.getAnnotation(Optional.Interface.class);
		assertNotNull(tankOpt);
		assertEquals("opencomputers", tankOpt.modid());

		Optional.InterfaceList barrelList = TileEntityBarrel.class.getAnnotation(Optional.InterfaceList.class);
		assertNotNull(barrelList);
		assertEquals(1, barrelList.value().length);
		assertEquals("opencomputers", barrelList.value()[0].modid());

		assertTrue(TileEntityBarrel.class.isAssignableFrom(TileEntityMachineBigAssTank.class));
	}
}
