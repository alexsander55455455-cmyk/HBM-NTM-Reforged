package com.hbm.render.tileentity;

import com.hbm.blocks.ModBlocks;
import com.hbm.interfaces.AutoRegister;
import com.hbm.render.NTMRenderHelper;
import com.hbm.render.util.SmallBlockPronter;
import com.hbm.tileentity.machine.TileEntityStructureMarker;
import com.hbm.world.FWatz;
import net.minecraft.block.Block;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.util.ResourceLocation;
import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

import java.util.IdentityHashMap;
import java.util.Map;

@AutoRegister
public class RenderStructureMarker extends TileEntitySpecialRenderer<TileEntityStructureMarker> {
    private static final Map<Block, TextureAtlasSprite> icons = new IdentityHashMap<>();

    public static void registerSprites(TextureMap map) {
        for (char symbol : "XHSTMC#".toCharArray()) {
            Block block = FWatz.getHullBlock(symbol);
            String name = block.getRegistryName().getPath();
            if (block == ModBlocks.fwatz_conductor) name += "_side";
            icons.put(block, map.registerSprite(new ResourceLocation("hbm", "blocks/" + name)));
        }
    }

    @Override
    public void render(TileEntityStructureMarker marker, double x, double y, double z, float partialTicks, int destroyStage, float alpha) {
        World world = marker.getWorld();
        if (world.getBlockState(marker.getPos()).getBlock() != ModBlocks.marker_structure) return;
        BlockPos origin = marker.getBaseCenter().add(-9, 0, -9);
        BlockPos.MutableBlockPos target = new BlockPos.MutableBlockPos();

        GlStateManager.pushMatrix();
        GlStateManager.translate(x + origin.getX() - marker.getPos().getX(), y, z + origin.getZ() - marker.getPos().getZ());
        SmallBlockPronter.startDrawing();
        GlStateManager.depthMask(false);
        NTMRenderHelper.bindBlockTexture();
        NTMRenderHelper.startDrawingTexturedQuads();
        for (int dy = 0; dy < FWatz.fwatz.length; dy++) {
            String[] layer = FWatz.fwatz[dy];
            for (int dx = 0; dx < layer.length; dx++) {
                for (int dz = 0; dz < layer[dx].length(); dz++) {
                    Block required = FWatz.getHullBlock(layer[dx].charAt(dz));
                    if (required == null) continue;
                    target.setPos(origin.getX() + dx, origin.getY() + dy, origin.getZ() + dz);
                    if (!world.isBlockLoaded(target) || world.getBlockState(target).getBlock() == required) continue;
                    TextureAtlasSprite icon = icons.get(required);
                    SmallBlockPronter.renderSimpleBlockAt(icon, dx, dy, dz);
                }
            }
        }
        NTMRenderHelper.draw();
        GlStateManager.disableBlend();
        GlStateManager.enableAlpha();
        GlStateManager.depthMask(true);
        GlStateManager.enableLighting();
        GlStateManager.color(1F, 1F, 1F, 1F);
        GlStateManager.popMatrix();
    }
}
