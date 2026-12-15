package com.hbm.render.tileentity;

import com.hbm.config.CustomMachineConfigJSON.MachineConfiguration.ComponentDefinition;
import com.hbm.interfaces.AutoRegister;
import com.hbm.lib.ForgeDirection;
import com.hbm.render.NTMRenderHelper;
import com.hbm.render.util.SmallBlockPronter;
import com.hbm.tileentity.machine.TileEntityCustomMachine;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BlockModelShapes;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraft.util.math.BlockPos;

@AutoRegister
public class RenderCustomMachine extends TileEntitySpecialRenderer<TileEntityCustomMachine> {

    @SuppressWarnings("deprecation")
    @Override
    public void render(TileEntityCustomMachine tile, double x, double y, double z, float partialTicks, int destroyStage, float alpha) {
        if (tile == null || tile.structureOK || tile.config == null || tile.config.components == null) {
            return;
        }

        ForgeDirection dir = tile.getFacingDirection();
        ForgeDirection rot = dir.getRotation(ForgeDirection.UP);
        BlockModelShapes shapes = Minecraft.getMinecraft().getBlockRendererDispatcher().getBlockModelShapes();

        GlStateManager.pushMatrix();
        GlStateManager.translate(x, y, z);

        SmallBlockPronter.startDrawing();
        NTMRenderHelper.bindBlockTexture();
        NTMRenderHelper.startDrawingTexturedQuads();

        for (ComponentDefinition comp : tile.config.components) {
            if (comp.block == null || comp.allowedMetas == null || comp.allowedMetas.isEmpty()) continue;

            BlockPos worldPos = tile.getComponentWorldPos(comp, dir, rot);
            IBlockState existing = tile.getWorld().getBlockState(worldPos);
            if (existing.getBlock() == comp.block && comp.allowedMetas.contains(comp.block.getMetaFromState(existing))) {
                continue;
            }

            int meta = comp.allowedMetas.iterator().next();
            IBlockState previewState = comp.block.getStateFromMeta(meta);
            TextureAtlasSprite sprite = shapes.getTexture(previewState);
            if (sprite != null) {
                float dx = worldPos.getX() - tile.getPos().getX();
                float dy = worldPos.getY() - tile.getPos().getY();
                float dz = worldPos.getZ() - tile.getPos().getZ();
                SmallBlockPronter.renderSimpleBlockAt(sprite, dx, dy, dz);
            }
        }

        NTMRenderHelper.draw();
        GlStateManager.disableBlend();
        GlStateManager.enableAlpha();
        GlStateManager.enableLighting();
        GlStateManager.popMatrix();
    }
}
