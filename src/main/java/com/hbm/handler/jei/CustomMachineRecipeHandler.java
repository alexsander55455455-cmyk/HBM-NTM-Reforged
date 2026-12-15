package com.hbm.handler.jei;

import com.hbm.Tags;
import com.hbm.blocks.ModBlocks;
import com.hbm.config.CustomMachineConfigJSON;
import com.hbm.config.CustomMachineConfigJSON.MachineConfiguration;
import com.hbm.inventory.fluid.FluidStack;
import com.hbm.inventory.RecipesCommon.AStack;
import com.hbm.inventory.recipes.CustomMachineRecipes;
import com.hbm.inventory.recipes.CustomMachineRecipes.CustomMachineRecipe;
import com.hbm.items.machine.ItemFluidIcon;
import com.hbm.main.MainRegistry;
import com.hbm.util.ItemStackUtil;
import com.hbm.util.Tuple.Pair;
import mezz.jei.api.IGuiHelper;
import mezz.jei.api.gui.IDrawable;
import mezz.jei.api.gui.IGuiItemStackGroup;
import mezz.jei.api.gui.IRecipeLayout;
import mezz.jei.api.ingredients.IIngredients;
import mezz.jei.api.ingredients.VanillaTypes;
import mezz.jei.api.recipe.IRecipeCategory;
import mezz.jei.api.recipe.IRecipeWrapper;
import net.minecraft.client.Minecraft;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.text.TextFormatting;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class CustomMachineRecipeHandler implements IRecipeCategory<CustomMachineRecipeHandler.RecipeWrapper> {

    public static final ResourceLocation GUI_TEXTURE = new ResourceLocation(Tags.MODID, "textures/gui/nei/gui_nei_custom.png");

    private final MachineConfiguration conf;
    private final String uid;
    private final IDrawable background;

    public CustomMachineRecipeHandler(IGuiHelper helper, MachineConfiguration conf) {
        this.conf = conf;
        this.uid = "hbm.custom_" + conf.unlocalizedName;
        this.background = helper.createDrawable(GUI_TEXTURE, 5, 11, 166, 86);
    }

    public MachineConfiguration getConfig() {
        return conf;
    }

    public List<RecipeWrapper> getRecipes() {
        List<RecipeWrapper> out = new ArrayList<>();
        List<CustomMachineRecipe> list = CustomMachineRecipes.recipes.get(conf.recipeKey);
        if (list != null) {
            for (CustomMachineRecipe r : list) {
                out.add(new RecipeWrapper(conf, r));
            }
        }
        return out;
    }

    @Override
    public String getUid() {
        return uid;
    }

    @Override
    public String getTitle() {
        String lang = MainRegistry.proxy != null ? MainRegistry.proxy.getLanguageCode() : null;
        if (lang != null) {
            String localized = conf.localization.get(lang);
            if (localized != null) return localized;
        }
        return conf.localizedName != null ? conf.localizedName : conf.unlocalizedName;
    }

    @Override
    public String getModName() {
        return Tags.MODID;
    }

    @Override
    public IDrawable getBackground() {
        return background;
    }

    @Override
    public void setRecipe(IRecipeLayout recipeLayout, RecipeWrapper recipeWrapper, IIngredients ingredients) {
        IGuiItemStackGroup stacks = recipeLayout.getItemStacks();
        int slot = 0;

        for (int i = 0; i < 3; i++) {
            stacks.init(slot, true, 11 + i * 18, 5);
            if (i < recipeWrapper.inputFluidIcons.size()) {
                stacks.set(slot, recipeWrapper.inputFluidIcons.get(i));
            }
            slot++;
        }
        for (int i = 0; i < 6; i++) {
            int row = i / 3;
            int col = i % 3;
            stacks.init(slot, true, 11 + col * 18, 23 + row * 18);
            if (i < recipeWrapper.inputItems.size()) {
                stacks.set(slot, recipeWrapper.inputItems.get(i));
            }
            slot++;
        }

        // Machine catalyst icon
        stacks.init(slot, true, 74, 41);
        stacks.set(slot, recipeWrapper.machineStack);
        slot++;

        for (int i = 0; i < 3; i++) {
            stacks.init(slot, false, 101 + i * 18, 5);
            if (i < recipeWrapper.outputFluidIcons.size()) {
                stacks.set(slot, recipeWrapper.outputFluidIcons.get(i));
            }
            slot++;
        }
        for (int i = 0; i < 6; i++) {
            int row = i / 3;
            int col = i % 3;
            stacks.init(slot, false, 101 + col * 18, 23 + row * 18);
            if (i < recipeWrapper.outputItems.size()) {
                stacks.set(slot, recipeWrapper.outputItems.get(i));
            }
            slot++;
        }
    }

    public static class RecipeWrapper implements IRecipeWrapper {
        public final MachineConfiguration conf;
        public final CustomMachineRecipe recipe;
        public final List<ItemStack> inputFluidIcons = new ArrayList<>();
        public final List<List<ItemStack>> inputItems = new ArrayList<>();
        public final List<ItemStack> outputFluidIcons = new ArrayList<>();
        public final List<ItemStack> outputItems = new ArrayList<>();
        public final ItemStack machineStack;

        public RecipeWrapper(MachineConfiguration conf, CustomMachineRecipe recipe) {
            this.conf = conf;
            this.recipe = recipe;

            for (FluidStack f : recipe.inputFluids) {
                inputFluidIcons.add(ItemFluidIcon.make(f));
            }
            for (AStack a : recipe.inputItems) {
                inputItems.add(a.extractForJEI());
            }
            for (FluidStack f : recipe.outputFluids) {
                outputFluidIcons.add(ItemFluidIcon.make(f));
            }
            for (Pair<ItemStack, Float> pair : recipe.outputItems) {
                ItemStack out = pair.getKey().copy();
                if (pair.getValue() != 1F) {
                    ItemStackUtil.addTooltipToStack(out, TextFormatting.RED + "" + (((int) (pair.getValue() * 1000)) / 10D) + "%");
                }
                outputItems.add(out);
            }
            int idx = CustomMachineConfigJSON.niceList.indexOf(conf);
            this.machineStack = new ItemStack(ModBlocks.custom_machine, 1, 100 + Math.max(0, idx));
        }

        @Override
        public void getIngredients(IIngredients ingredients) {
            List<List<ItemStack>> ins = new ArrayList<>();
            for (ItemStack f : inputFluidIcons) ins.add(Collections.singletonList(f));
            ins.addAll(inputItems);
            ingredients.setInputLists(VanillaTypes.ITEM, ins);

            List<ItemStack> outs = new ArrayList<>();
            outs.addAll(outputFluidIcons);
            outs.addAll(outputItems);
            ingredients.setOutputs(VanillaTypes.ITEM, outs);
        }

        @Override
        public void drawInfo(Minecraft minecraft, int recipeWidth, int recipeHeight, int mouseX, int mouseY) {
            int side = 83;
            if (recipe.radiationAmount != 0) {
                String radiation = "Radiation:" + recipe.radiationAmount;
                minecraft.fontRenderer.drawString(radiation, 160 - minecraft.fontRenderer.getStringWidth(radiation), 63, 0x08FF00);
            }
            if (recipe.pollutionAmount != 0 && recipe.pollutionType != null && !recipe.pollutionType.isEmpty()) {
                String pollution = recipe.pollutionType + ":" + recipe.pollutionAmount;
                minecraft.fontRenderer.drawString(pollution, 160 - minecraft.fontRenderer.getStringWidth(pollution), 75, 0x404040);
            }
            if (conf.fluxMode) {
                String flux = "Flux:" + recipe.flux;
                minecraft.fontRenderer.drawString(flux, side - minecraft.fontRenderer.getStringWidth(flux) / 2, 16, 0x08FF00);
            }
            if (conf.maxHeat > 0 && recipe.heat > 0) {
                String heat = "Heat:" + recipe.heat;
                minecraft.fontRenderer.drawString(heat, side - minecraft.fontRenderer.getStringWidth(heat) / 2, 8, 0xFF0000);
            }
        }
    }
}
