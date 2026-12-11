package com.hbm.render.tileentity;

import com.hbm.blocks.ModBlocks;
import com.hbm.interfaces.AutoRegister;
import com.hbm.inventory.fluid.FluidType;
import com.hbm.inventory.fluid.Fluids;
import com.hbm.main.ResourceManager;
import com.hbm.render.item.ItemRenderBase;
import com.hbm.render.misc.DiamondPronter;
import com.hbm.render.misc.EnumSymbol;
import com.hbm.tileentity.machine.TileEntityMachineBigAssTank;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.item.Item;
import org.lwjgl.opengl.GL11;

@AutoRegister
public class RenderBigAssTank extends TileEntitySpecialRenderer<TileEntityMachineBigAssTank>
		implements IItemRendererProvider {

	@Override
	public void render(
			TileEntityMachineBigAssTank bat,
			double x,
			double y,
			double z,
			float partialTicks,
			int destroyStage,
			float alpha) {
		GlStateManager.enableAlpha();
		GlStateManager.pushMatrix();
		GlStateManager.translate(x + 0.5D, y, z + 0.5D);
		GlStateManager.enableLighting();
		GlStateManager.enableCull();

		if (bat.tilted) {
			GlStateManager.translate(0.0D, -1.0D, 0.0D);
			GlStateManager.rotate(10.0F, 0.0F, 0.0F, 1.0F);
			GlStateManager.rotate(5.0F, 0.0F, 1.0F, 0.0F);
		}

		switch (bat.getBlockMetadata() - 10) {
			case 2 -> GlStateManager.rotate(270.0F, 0.0F, 1.0F, 0.0F);
			case 4 -> GlStateManager.rotate(0.0F, 0.0F, 1.0F, 0.0F);
			case 3 -> GlStateManager.rotate(90.0F, 0.0F, 1.0F, 0.0F);
			case 5 -> GlStateManager.rotate(180.0F, 0.0F, 1.0F, 0.0F);
		}

		bindTexture(ResourceManager.bigasstank_tex);

		GlStateManager.shadeModel(GL11.GL_SMOOTH);
		ResourceManager.bigasstank.renderAll();
		GlStateManager.shadeModel(GL11.GL_FLAT);

		FluidType type = bat.tankNew.getTankType();

		if (type != null && type != Fluids.NONE) {
			RenderHelper.disableStandardItemLighting();
			GlStateManager.disableLighting();
			GlStateManager.pushMatrix();
			int poison = type.poison;
			int flammability = type.flammability;
			int reactivity = type.reactivity;
			EnumSymbol symbol = type.symbol;

			GlStateManager.rotate(22.5F, 0.0F, 1.0F, 0.0F);

			for (int j = 0; j < 2; j++) {
				GlStateManager.pushMatrix();
				GlStateManager.translate(5.5D, 2.0D, 0.0D);
				DiamondPronter.pront(poison, flammability, reactivity, symbol);
				GlStateManager.popMatrix();
				GlStateManager.rotate(180.0F, 0.0F, 1.0F, 0.0F);
			}
			GlStateManager.popMatrix();

			if (bat.tankNew.getFill() > 0 && bat.tankNew.getMaxFill() > 0) {
				GlStateManager.disableCull();
				GlStateManager.enableBlend();
				GlStateManager.alphaFunc(GL11.GL_GREATER, 0.0F);
				OpenGlHelper.glBlendFunc(770, 771, 1, 0);
				GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);

				bindTexture(type.getTexture());

				Tessellator tess = Tessellator.getInstance();
				BufferBuilder buffer = tess.getBuffer();

				double height = bat.tankNew.getFill() * 1.5D / bat.tankNew.getMaxFill();
				double off = 5.9375D;
				double speed = 250.0D;
				double scaleFactor = 0.5D;

				long worldTime = bat.getWorld() != null ? bat.getWorld().getTotalWorldTime() : 0L;
				double minU = -((worldTime % speed + partialTicks) / speed) % 1.0D;
				double maxU = minU + scaleFactor;
				double vTop = -height * 2.0D * scaleFactor;

				buffer.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_TEX);

				buffer.pos(-off, 1.75D, -0.25D).tex(minU, 0.0D).endVertex();
				buffer.pos(-off, 1.75D + height, -0.25D).tex(minU, vTop).endVertex();
				buffer.pos(-off, 1.75D + height, 0.25D).tex(maxU, vTop).endVertex();
				buffer.pos(-off, 1.75D, 0.25D).tex(maxU, 0.0D).endVertex();

				buffer.pos(off, 1.75D, -0.25D).tex(maxU, 0.0D).endVertex();
				buffer.pos(off, 1.75D + height, -0.25D).tex(maxU, vTop).endVertex();
				buffer.pos(off, 1.75D + height, 0.25D).tex(minU, vTop).endVertex();
				buffer.pos(off, 1.75D, 0.25D).tex(minU, 0.0D).endVertex();

				tess.draw();

				GlStateManager.disableBlend();
			}

			GlStateManager.enableLighting();
			GlStateManager.enableCull();
			RenderHelper.enableStandardItemLighting();
		}

		GlStateManager.popMatrix();
	}

	@Override
	public Item getItemForRenderer() {
		return Item.getItemFromBlock(ModBlocks.machine_bigasstank);
	}

	@Override
	public ItemRenderBase getRenderer(Item item) {
		return new ItemRenderBase() {
			@Override
			public void renderInventory() {
				GlStateManager.translate(0.0D, -1.0D, 0.0D);
				GlStateManager.scale(2.5D, 2.5D, 2.5D);
			}

			@Override
			public void renderCommon() {
				GlStateManager.scale(0.5D, 0.5D, 0.5D);
				GlStateManager.shadeModel(GL11.GL_SMOOTH);
				bindTexture(ResourceManager.bigasstank_tex);
				ResourceManager.bigasstank.renderAll();
				GlStateManager.shadeModel(GL11.GL_FLAT);
			}
		};
	}
}
