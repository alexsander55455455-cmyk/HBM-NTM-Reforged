package com.hbm.render.tileentity;

import com.hbm.blocks.BlockDummyable;
import com.hbm.blocks.ModBlocks;
import com.hbm.blocks.machine.BlockVendingMachine.TileEntityVendingMachine;
import com.hbm.interfaces.AutoRegister;
import com.hbm.main.ResourceManager;
import com.hbm.render.item.ItemRenderBase;
import com.hbm.util.RenderUtil;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import org.lwjgl.opengl.GL11;

@AutoRegister
public class RenderVendingMachine extends TileEntitySpecialRenderer<TileEntityVendingMachine> implements IItemRendererProvider {
    @Override
    public void render(TileEntityVendingMachine tile, double x, double y, double z, float partialTicks, int destroyStage, float alpha) {
        RenderUtil.pushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_LIGHTING_BIT | GL11.GL_TEXTURE_BIT);
        GlStateManager.pushMatrix();
        try {
            GlStateManager.translate(x + 0.5D, y, z + 0.5D);
            GlStateManager.enableLighting();
            GlStateManager.disableCull();
            GlStateManager.shadeModel(GL11.GL_SMOOTH);
            switch(tile.getBlockMetadata() - BlockDummyable.offset) {
                case 2: GlStateManager.rotate(90, 0, 1, 0); break;
                case 4: GlStateManager.rotate(180, 0, 1, 0); break;
                case 3: GlStateManager.rotate(270, 0, 1, 0); break;
                case 5: break;
            }
            if(tile.getWorld().getBlockState(tile.getPos().up()).getBlock() == tile.getBlockType()) {
                bindTexture(ResourceManager.vending_machine_tex);
                ResourceManager.vending_machine.renderPart(tile.getWorld().getBlockState(tile.getPos().up()).getValue(BlockDummyable.META) < 6 ? "Soda" : "Obamna");
            }
        } finally {
            GlStateManager.popMatrix();
            RenderUtil.popAttrib();
        }
    }

    @Override
    public Item getItemForRenderer() {
        return Item.getItemFromBlock(ModBlocks.vending_machine);
    }

    @Override
    public ItemRenderBase getRenderer(Item item) {
        return new ItemRenderBase() {
            @Override
            public void renderInventory() {
                GlStateManager.translate(0, -4, 0);
                GlStateManager.scale(6.25, 6.25, 6.25);
            }

            @Override
            public void renderCommon(ItemStack stack) {
                bindTexture(ResourceManager.vending_machine_tex);
                ResourceManager.vending_machine.renderPart(stack.getItemDamage() % 2 == 0 ? "Soda" : "Obamna");
            }
        };
    }
}
