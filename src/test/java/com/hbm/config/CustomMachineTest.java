package com.hbm.config;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.stream.JsonWriter;
import com.hbm.blocks.ICustomBlockItem;
import com.hbm.blocks.ModBlocks;
import com.hbm.config.CustomMachineConfigJSON.MachineConfiguration;
import com.hbm.config.CustomMachineConfigJSON.MachineConfiguration.ComponentDefinition;
import com.hbm.inventory.fluid.FluidStack;
import com.hbm.inventory.fluid.Fluids;
import com.hbm.inventory.fluid.tank.FluidTankNTM;
import com.hbm.inventory.recipes.CustomMachineRecipes;
import com.hbm.inventory.recipes.CustomMachineRecipes.CustomMachineRecipe;
import com.hbm.items.ModItems;
import com.hbm.items.block.ItemCustomMachine;
import com.hbm.lib.ForgeDirection;
import com.hbm.main.MainRegistry;
import com.hbm.tileentity.machine.TileEntityCustomMachine;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.fml.common.registry.GameRegistry;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.io.StringWriter;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

public class CustomMachineTest {

    @BeforeAll
    static void bootstrapRegistry() throws Exception {
        Method m = Class.forName("com.hbm.inventory.DataConsumerRecipeTest").getDeclaredMethod("bootstrap");
        m.setAccessible(true);
        m.invoke(null);
        if (TileEntity.getKey(TileEntityCustomMachine.class) == null) {
            GameRegistry.registerTileEntity(TileEntityCustomMachine.class, new ResourceLocation("hbm", "tileentity_custom_machine"));
        }
    }

    @Test
    void fluidOutputRespectsContentsCapacityAndPressure() {
        TileEntityCustomMachine machine = new TileEntityCustomMachine();
        FluidTankNTM tank = new FluidTankNTM(Fluids.WATER, 1000).withPressure(1);
        machine.outputTanks = new FluidTankNTM[]{tank};
        tank.setFill(800);
        CustomMachineRecipe recipe = new CustomMachineRecipe();
        recipe.outputFluids = new FluidStack[]{new FluidStack(Fluids.ETHANOL, 100, 1)};
        assertFalse(machine.hasSpace(recipe));
        recipe.outputFluids[0] = new FluidStack(Fluids.WATER, 100, 2);
        assertFalse(machine.hasSpace(recipe));
        recipe.outputFluids[0] = new FluidStack(Fluids.WATER, Integer.MAX_VALUE, 1);
        assertFalse(machine.hasSpace(recipe));
        assertEquals(800, tank.getFill());
        recipe.outputFluids[0] = new FluidStack(Fluids.WATER, 200, 1);
        assertTrue(machine.hasSpace(recipe));
        machine.processRecipe(recipe);
        assertEquals(1000, tank.getFill());
        assertFalse(machine.hasSpace(recipe));

        tank.setFill(0);
        recipe.outputFluids[0] = new FluidStack(Fluids.ETHANOL, 1600, 2);
        assertFalse(machine.hasSpace(recipe));
        recipe.outputFluids[0] = new FluidStack(Fluids.ETHANOL, 300, 2);
        assertTrue(machine.hasSpace(recipe));
        machine.processRecipe(recipe);
        assertSame(Fluids.ETHANOL, tank.getTankType());
        assertEquals(2, tank.getPressure());
        assertEquals(300, tank.getFill());
    }

    @Test
    void defaultConfigAndLegacyTileNamesResolve(@TempDir Path tempDir) throws Exception {
        File prevDir = MainRegistry.configHbmDir;
        try {
            MainRegistry.configHbmDir = tempDir.toFile();
            CustomMachineConfigJSON.initialize(true);

            File cfgFile = tempDir.resolve("hbmCustomMachines.json").toFile();
            assertTrue(cfgFile.isFile(), "Default hbmCustomMachines.json should be created");
            assertEquals(1, CustomMachineConfigJSON.niceList.size());

            MachineConfiguration paperPress = CustomMachineConfigJSON.customMachines.get("paperPress");
            assertNotNull(paperPress);
            assertEquals("Paper Press", paperPress.localizedName);
            assertEquals("Papierpresse", paperPress.localization.get("de_DE"));
            assertEquals(1, paperPress.fluidInCount);
            assertEquals(1000, paperPress.fluidInCap);
            assertEquals(1, paperPress.itemInCount);
            assertEquals(1, paperPress.itemOutCount);
            assertEquals(10_000L, paperPress.maxPower);
            assertEquals(25, paperPress.components.size());

            long portCount = paperPress.components.stream().filter(c -> c.block == ModBlocks.cm_port).count();
            long sheetCount = paperPress.components.stream().filter(c -> c.block == ModBlocks.cm_sheet).count();
            long blockCount = paperPress.components.stream().filter(c -> c.block == ModBlocks.cm_block).count();
            assertEquals(2, portCount);
            assertEquals(7, sheetCount);
            assertEquals(16, blockCount);

            // Verify 1.7.10 legacy hbm:tile.cm_* block names also resolve cleanly
            String legacyJson = new String(Files.readAllBytes(cfgFile.toPath()), StandardCharsets.UTF_8)
                    .replace("hbm:cm_sheet", "hbm:tile.cm_sheet")
                    .replace("hbm:cm_block", "hbm:tile.cm_block")
                    .replace("hbm:cm_port", "hbm:tile.cm_port");
            File legacyFile = tempDir.resolve("legacyCustomMachines.json").toFile();
            Files.write(legacyFile.toPath(), legacyJson.getBytes(StandardCharsets.UTF_8));
            CustomMachineConfigJSON.readConfig(legacyFile);
            assertEquals(25, CustomMachineConfigJSON.customMachines.get("paperPress").components.size());

            assertTrue(ModBlocks.custom_machine instanceof ICustomBlockItem);
            ItemCustomMachine cmItem = new ItemCustomMachine(ModBlocks.custom_machine);
            assertEquals("Paper Press", cmItem.getItemStackDisplayName(new ItemStack(cmItem, 1, 100)));
            assertEquals("INVALID MACHINE CONTROLLER", cmItem.getItemStackDisplayName(new ItemStack(cmItem, 1, 999)));
        } finally {
            MainRegistry.configHbmDir = prevDir;
        }
    }

    @Test
    void customMachineRecipesJsonRoundtrip() throws Exception {
        CustomMachineRecipes handler = new CustomMachineRecipes();
        handler.deleteRecipes();
        handler.registerDefaults();

        List<CustomMachineRecipe> defaults = CustomMachineRecipes.recipes.get("paperPress");
        assertNotNull(defaults);
        assertEquals(1, defaults.size());
        assertEquals(60, defaults.get(0).duration);
        assertEquals(10, defaults.get(0).consumptionPerTick);

        StringWriter sw = new StringWriter();
        try (JsonWriter writer = new JsonWriter(sw)) {
            writer.beginObject();
            Map.Entry<String, List<CustomMachineRecipe>> entry = CustomMachineRecipes.recipes.entrySet().iterator().next();
            handler.writeRecipe(entry, writer);
            writer.endObject();
        }

        JsonElement parsed = new JsonParser().parse(sw.toString());
        JsonObject obj = parsed.getAsJsonObject();
        handler.deleteRecipes();
        handler.readRecipe(obj);

        List<CustomMachineRecipe> reloaded = CustomMachineRecipes.recipes.get("paperPress");
        assertNotNull(reloaded);
        assertEquals(1, reloaded.size());
        CustomMachineRecipe r = reloaded.get(0);
        assertEquals(Fluids.WATER, r.inputFluids[0].type);
        assertEquals(250, r.inputFluids[0].fill);
        assertEquals(Items.PAPER, r.outputItems[0].getKey().getItem());
        assertEquals(3, r.outputItems[0].getKey().getCount());
        assertEquals("SOOT", r.pollutionType);
        assertEquals(0.03F, r.pollutionAmount, 0.0001F);
    }

    @Test
    void tileEntityProcessesRecipeAndPersistsNbt(@TempDir Path tempDir) {
        File prevDir = MainRegistry.configHbmDir;
        try {
            MainRegistry.configHbmDir = tempDir.toFile();
            CustomMachineConfigJSON.initialize(true);
            CustomMachineRecipes recipeHandler = new CustomMachineRecipes();
            recipeHandler.deleteRecipes();
            recipeHandler.registerDefaults();

            TileEntityCustomMachine te = new TileEntityCustomMachine();
            te.setPos(new BlockPos(10, 64, 10));
            te.machineType = "paperPress";
            te.init();

            assertNotNull(te.config);
            assertEquals(1, te.inputTanks.length);
            assertEquals(0, te.outputTanks.length);
            assertEquals(10_000L, te.getMaxPower());

            // Verify component coordinates rotate consistently
            ComponentDefinition port = te.config.components.stream()
                    .filter(c -> c.block == ModBlocks.cm_port && c.y == 1)
                    .findFirst().orElseThrow(AssertionError::new);
            for (ForgeDirection dir : new ForgeDirection[]{ForgeDirection.NORTH, ForgeDirection.SOUTH, ForgeDirection.EAST, ForgeDirection.WEST}) {
                BlockPos cPos = te.getComponentWorldPos(port, dir, dir.getRotation(ForgeDirection.UP));
                assertEquals(new BlockPos(10, 65, 10), cPos, "Center-top port should stay above core for " + dir);
            }

            // Prepare inputs: 250 mB water + 2 sawdust + 5000 HE
            te.inputTanks[0].setTankType(Fluids.WATER);
            te.inputTanks[0].setFill(500);
            te.inventory.setStackInSlot(4, new ItemStack(ModItems.powder_sawdust, 2));
            te.setPower(5000L);

            CustomMachineRecipe match = te.getMatchingRecipe();
            assertNotNull(match);
            assertTrue(te.hasRequiredQuantities(match));
            assertTrue(te.hasSpace(match));

            te.useUpInput(match);
            assertEquals(250, te.inputTanks[0].getFill());
            assertEquals(1, te.inventory.getStackInSlot(4).getCount());

            // Deterministic output (chance = 1F) — use NBT roundtrip to verify persistence
            te.progress = 30;
            te.maxProgress = 60;
            te.heat = 42;
            te.inventory.setStackInSlot(16, new ItemStack(Items.PAPER, 3));

            NBTTagCompound tag = te.writeToNBT(new NBTTagCompound());
            TileEntityCustomMachine restored = new TileEntityCustomMachine();
            restored.readFromNBT(tag);

            assertEquals("paperPress", restored.machineType);
            assertNotNull(restored.config);
            assertEquals(5000L, restored.getPower());
            assertEquals(30, restored.progress);
            assertEquals(60, restored.maxProgress);
            assertEquals(42, restored.heat);
            assertEquals(Fluids.WATER, restored.inputTanks[0].getTankType());
            assertEquals(250, restored.inputTanks[0].getFill());
            assertEquals(Items.PAPER, restored.inventory.getStackInSlot(16).getItem());
            assertEquals(3, restored.inventory.getStackInSlot(16).getCount());
        } finally {
            MainRegistry.configHbmDir = prevDir;
        }
    }
}
