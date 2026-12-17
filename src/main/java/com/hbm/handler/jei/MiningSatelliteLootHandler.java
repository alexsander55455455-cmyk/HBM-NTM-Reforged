package com.hbm.handler.jei;

import com.hbm.Tags;
import com.hbm.handler.WeightedRandomChestContentFrom1710;
import com.hbm.itempool.ItemPool;
import com.hbm.items.ModItems;
import com.hbm.items.machine.ItemSatellitePayload.EnumSatelliteType;
import com.hbm.saveddata.satellites.SatelliteLunarMiner;
import com.hbm.saveddata.satellites.SatelliteMiner;
import com.hbm.util.I18nUtil;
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

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Read-only JEI catalog of the actual configured mining loot tables. */
public class MiningSatelliteLootHandler implements IRecipeCategory<MiningSatelliteLootHandler.LootRecipe> {
    private final IDrawable background;
    private final IDrawable slot;

    public MiningSatelliteLootHandler(IGuiHelper helper) {
        background = helper.createBlankDrawable(150, 62);
        slot = helper.getSlotDrawable();
    }

    @Override public String getUid() { return JEIConfig.MINING_SATELLITE_LOOT; }
    @Override public String getTitle() { return I18nUtil.resolveKey("jei.mining_satellite_loot"); }
    @Override public String getModName() { return Tags.MODID; }
    @Override public IDrawable getBackground() { return background; }

    @Override
    public void setRecipe(IRecipeLayout layout, LootRecipe recipe, IIngredients ingredients) {
        IGuiItemStackGroup stacks = layout.getItemStacks();
        stacks.init(0, true, 15, 15);
        stacks.init(1, false, 117, 15);
        stacks.setBackground(0, slot);
        stacks.setBackground(1, slot);
        stacks.set(ingredients);
    }

    public static List<LootRecipe> getRecipes() {
        List<LootRecipe> recipes = new ArrayList<>();
        recipes.addAll(fromPool(new ItemStack(ModItems.satellite, 1, EnumSatelliteType.MINER_ASTRO.ordinal()),
                ItemPool.getPool(new SatelliteMiner().getCargo())));
        recipes.addAll(fromPool(new ItemStack(ModItems.satellite, 1, EnumSatelliteType.MINER_LUNAR.ordinal()),
                ItemPool.getPool(new SatelliteLunarMiner().getCargo())));
        return recipes;
    }

    public static List<LootRecipe> fromPool(ItemStack satellite, WeightedRandomChestContentFrom1710[] pool) {
        List<LootRecipe> result = new ArrayList<>();
        if (satellite.isEmpty() || pool == null) return result;
        long total = 0L;
        for (WeightedRandomChestContentFrom1710 entry : pool) {
            if (entry != null && entry.itemWeight > 0) total += entry.itemWeight;
        }
        if (total <= 0L) return result;
        for (WeightedRandomChestContentFrom1710 entry : pool) {
            if (entry == null || entry.itemWeight <= 0 || entry.theItemId == null || entry.theItemId.isEmpty()
                    || entry.theMinimumChanceToGenerateItem <= 0
                    || entry.theMaximumChanceToGenerateItem < entry.theMinimumChanceToGenerateItem) continue;
            result.add(new LootRecipe(satellite, entry.theItemId, entry.theMinimumChanceToGenerateItem,
                    entry.theMaximumChanceToGenerateItem, entry.itemWeight, total));
        }
        return result;
    }

    public static final class LootRecipe implements IRecipeWrapper {
        private final ItemStack input;
        private final ItemStack output;
        private final int minimum;
        private final int maximum;
        private final double chance;

        private LootRecipe(ItemStack input, ItemStack output, int minimum, int maximum, int weight, long total) {
            this.input = input.copy();
            this.output = output.copy();
            this.output.setCount(minimum);
            this.minimum = minimum;
            this.maximum = maximum;
            this.chance = (double) weight / total;
        }

        public ItemStack getInput() { return input.copy(); }
        public ItemStack getOutput() { return output.copy(); }
        public int getMinimum() { return minimum; }
        public int getMaximum() { return maximum; }
        public double getChancePerRoll() { return chance; }

        @Override public void getIngredients(IIngredients ingredients) {
            ingredients.setInput(VanillaTypes.ITEM, getInput());
            ingredients.setOutput(VanillaTypes.ITEM, getOutput());
        }

        @Override public void drawInfo(Minecraft mc, int width, int height, int mouseX, int mouseY) {
            String possible = I18nUtil.resolveKey("jei.mining_satellite_possible");
            mc.fontRenderer.drawString(possible, (width - mc.fontRenderer.getStringWidth(possible)) / 2, 1, 0x404040);
            String amount = I18nUtil.resolveKey("jei.mining_satellite_amount", minimum == maximum ? Integer.toString(minimum) : minimum + "-" + maximum);
            String probability = I18nUtil.resolveKey("jei.mining_satellite_chance", String.format(Locale.ROOT, "%.2f%%", chance * 100));
            mc.fontRenderer.drawString(amount, 4, 38, 0x404040);
            mc.fontRenderer.drawString(probability, 4, 50, 0x404040);
        }
    }
}