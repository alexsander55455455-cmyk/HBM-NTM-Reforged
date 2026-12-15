package com.hbm.items.block;

import com.hbm.config.CustomMachineConfigJSON;
import com.hbm.config.CustomMachineConfigJSON.MachineConfiguration;
import com.hbm.items.IModelRegister;
import com.hbm.main.MainRegistry;
import net.minecraft.block.Block;
import net.minecraft.client.renderer.block.model.ModelBakery;
import net.minecraft.client.renderer.block.model.ModelResourceLocation;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraftforge.client.model.ModelLoader;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

public class ItemCustomMachine extends ItemBlock implements IModelRegister {

    public ItemCustomMachine(Block block) {
        super(block);
        this.setHasSubtypes(true);
    }

    @Override
    public int getMetadata(int damage) {
        return damage;
    }

    @Override
    public String getItemStackDisplayName(ItemStack stack) {
        int id = stack.getMetadata() - 100;
        MachineConfiguration conf = null;

        if (stack.hasTagCompound() && stack.getTagCompound().hasKey("machineType")) {
            conf = CustomMachineConfigJSON.customMachines.get(stack.getTagCompound().getString("machineType"));
        }
        if (conf == null && id >= 0 && id < CustomMachineConfigJSON.niceList.size()) {
            conf = CustomMachineConfigJSON.niceList.get(id);
        }

        if (conf != null) {
            String lang = MainRegistry.proxy != null ? MainRegistry.proxy.getLanguageCode() : null;
            if (lang != null) {
                String localizedName = conf.localization.get(lang);
                if (localizedName != null) {
                    return localizedName;
                }
            }
            if (conf.localizedName != null) {
                return conf.localizedName;
            }
        }

        return "INVALID MACHINE CONTROLLER";
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerModels() {
        ModelResourceLocation loc = new ModelResourceLocation(this.getRegistryName(), "inventory");
        ModelBakery.registerItemVariants(this, loc);
        ModelLoader.setCustomMeshDefinition(this, stack -> loc);
    }
}
