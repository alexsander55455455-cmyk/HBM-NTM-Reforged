package com.hbm.inventory.recipes;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.stream.JsonWriter;
import com.hbm.inventory.fluid.FluidStack;
import com.hbm.inventory.RecipesCommon.AStack;
import com.hbm.inventory.RecipesCommon.ComparableStack;
import com.hbm.inventory.fluid.Fluids;
import com.hbm.inventory.recipes.loader.SerializableRecipe;
import com.hbm.items.ModItems;
import com.hbm.util.Tuple.Pair;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;

import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map.Entry;

public class CustomMachineRecipes extends SerializableRecipe {

    public static HashMap<String, List<CustomMachineRecipe>> recipes = new HashMap<>();

    @SuppressWarnings("unchecked")
    @Override
    public void registerDefaults() {
        List<CustomMachineRecipe> paperPressRecipes = new ArrayList<>();
        CustomMachineRecipe recipe = new CustomMachineRecipe();
        recipe.inputFluids = new FluidStack[]{new FluidStack(Fluids.WATER, 250)};
        recipe.inputItems = new AStack[]{new ComparableStack(ModItems.powder_sawdust)};
        recipe.outputFluids = new FluidStack[0];
        recipe.outputItems = new Pair[]{new Pair<>(new ItemStack(Items.PAPER, 3), 1F)};
        recipe.duration = 60;
        recipe.consumptionPerTick = 10;
        recipe.pollutionType = "SOOT";
        recipe.pollutionAmount = 0.03F;
        recipe.radiationAmount = 0;
        recipe.flux = 0;
        recipe.heat = 0;
        paperPressRecipes.add(recipe);
        recipes.put("paperPress", paperPressRecipes);
    }

    @Override
    public String getFileName() {
        return "hbmCustomMachines.json";
    }

    @Override
    public Object getRecipeObject() {
        return recipes;
    }

    @Override
    public void deleteRecipes() {
        recipes.clear();
    }

    @Override
    public void readRecipe(JsonElement recipe) {
        JsonObject obj = recipe.getAsJsonObject();

        String name = obj.get("recipeKey").getAsString();
        List<CustomMachineRecipe> list = new ArrayList<>();
        JsonArray array = obj.get("recipes").getAsJsonArray();

        for (int i = 0; i < array.size(); i++) {
            JsonObject rec = array.get(i).getAsJsonObject();
            CustomMachineRecipe recipeInstance = new CustomMachineRecipe();
            recipeInstance.inputFluids = readFluidArray(rec.get("inputFluids").getAsJsonArray());
            recipeInstance.inputItems = readAStackArray(rec.get("inputItems").getAsJsonArray());
            recipeInstance.outputFluids = readFluidArray(rec.get("outputFluids").getAsJsonArray());
            recipeInstance.outputItems = readItemStackArrayChance(rec.get("outputItems").getAsJsonArray());
            recipeInstance.duration = rec.get("duration").getAsInt();
            recipeInstance.consumptionPerTick = rec.get("consumptionPerTick").getAsInt();

            if (rec.has("pollutionType") && rec.has("pollutionAmount")) {
                recipeInstance.pollutionType = rec.get("pollutionType").getAsString();
                recipeInstance.pollutionAmount = rec.get("pollutionAmount").getAsFloat();
            } else {
                recipeInstance.pollutionType = "";
            }

            if (rec.has("radiationAmount")) recipeInstance.radiationAmount = rec.get("radiationAmount").getAsFloat();
            if (rec.has("flux")) recipeInstance.flux = rec.get("flux").getAsInt();
            if (rec.has("heat")) recipeInstance.heat = rec.get("heat").getAsInt();

            list.add(recipeInstance);
        }

        recipes.put(name, list);
    }

    @SuppressWarnings("unchecked")
    @Override
    public void writeRecipe(Object recipe, JsonWriter writer) throws IOException {
        Entry<String, List<CustomMachineRecipe>> entry = (Entry<String, List<CustomMachineRecipe>>) recipe;

        writer.name("recipeKey").value(entry.getKey());
        writer.name("recipes").beginArray();

        for (CustomMachineRecipe recipeInstance : entry.getValue()) {
            writer.beginObject();

            writer.name("inputFluids").beginArray();
            for (FluidStack stack : recipeInstance.inputFluids) writeFluidStack(stack, writer);
            writer.endArray();

            writer.name("inputItems").beginArray();
            for (AStack stack : recipeInstance.inputItems) writeAStack(stack, writer);
            writer.endArray();

            writer.name("outputFluids").beginArray();
            for (FluidStack stack : recipeInstance.outputFluids) writeFluidStack(stack, writer);
            writer.endArray();

            writer.name("outputItems").beginArray();
            for (Pair<ItemStack, Float> stack : recipeInstance.outputItems) writeItemStackChance(stack, writer);
            writer.endArray();

            writer.name("duration").value(recipeInstance.duration);
            writer.name("consumptionPerTick").value(recipeInstance.consumptionPerTick);
            writer.name("pollutionType").value(recipeInstance.pollutionType != null ? recipeInstance.pollutionType : "");
            writer.name("pollutionAmount").value(recipeInstance.pollutionAmount);
            writer.name("radiationAmount").value(recipeInstance.radiationAmount);
            writer.name("flux").value(recipeInstance.flux);
            writer.name("heat").value(recipeInstance.heat);

            writer.endObject();
        }

        writer.endArray();
    }

    public static class CustomMachineRecipe {
        public FluidStack[] inputFluids = new FluidStack[0];
        public AStack[] inputItems = new AStack[0];
        public FluidStack[] outputFluids = new FluidStack[0];
        @SuppressWarnings("unchecked")
        public Pair<ItemStack, Float>[] outputItems = new Pair[0];

        public int duration;
        public int consumptionPerTick;

        public String pollutionType = "";
        public float pollutionAmount;
        public float radiationAmount;
        public int flux;
        public int heat;
    }
}
