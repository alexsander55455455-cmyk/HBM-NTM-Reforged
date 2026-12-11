package com.hbm.blocks.generic;

import com.hbm.blocks.BlockEnumMeta;
import com.hbm.blocks.BlockEnums;
import com.hbm.blocks.ModSoundTypes;
import com.hbm.blocks.machine.pile.BlockPile;
import com.hbm.render.model.BlockPileConnectedModel;
import net.minecraft.block.material.Material;
import net.minecraft.block.properties.IProperty;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.renderer.block.model.IBakedModel;
import net.minecraft.client.renderer.block.model.ModelResourceLocation;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraftforge.client.event.ModelBakeEvent;
import net.minecraftforge.common.property.ExtendedBlockState;
import net.minecraftforge.common.property.IExtendedBlockState;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import java.util.Locale;

public class BlockPlatemetal extends BlockEnumMeta<BlockEnums.PlatemetalType> {

	@SideOnly(Side.CLIENT)
	private TextureAtlasSprite[] baseSprites;
	@SideOnly(Side.CLIENT)
	private TextureAtlasSprite[] ctSprites;

	public BlockPlatemetal(String registryName) {
		super(Material.IRON, ModSoundTypes.platemetal, registryName, BlockEnums.PlatemetalType.VALUES, true, true);
	}

	@Override
	protected BlockStateContainer createBlockState() {
		return new ExtendedBlockState(this, new IProperty<?>[]{META}, BlockPile.FACE_MASKS);
	}

	@Override
	public IBlockState getExtendedState(IBlockState state, IBlockAccess world, BlockPos pos) {
		if (!(state instanceof IExtendedBlockState extended) || state.getBlock() != this) return state;
		int meta = getMetaFromState(state);
		BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
		for (EnumFacing face : EnumFacing.VALUES) {
			extended = extended.withProperty(BlockPile.FACE_MASKS[face.getIndex()], connectionMask(world, pos, face, meta, cursor));
		}
		return extended;
	}

	private int connectionMask(IBlockAccess world, BlockPos pos, EnumFacing face, int meta, BlockPos.MutableBlockPos cursor) {
		EnumFacing up;
		EnumFacing left;
		switch (face) {
			case DOWN -> { up = EnumFacing.SOUTH; left = EnumFacing.WEST; }
			case UP -> { up = EnumFacing.NORTH; left = EnumFacing.WEST; }
			case NORTH -> { up = EnumFacing.UP; left = EnumFacing.EAST; }
			case SOUTH -> { up = EnumFacing.UP; left = EnumFacing.WEST; }
			case WEST -> { up = EnumFacing.UP; left = EnumFacing.NORTH; }
			case EAST -> { up = EnumFacing.UP; left = EnumFacing.SOUTH; }
			default -> throw new IllegalArgumentException("Unsupported face " + face);
		}
		EnumFacing down = up.getOpposite();
		EnumFacing right = left.getOpposite();
		int mask = 0;
		if (isConnected(world, pos, meta, cursor, up.getXOffset() + left.getXOffset(), up.getYOffset() + left.getYOffset(), up.getZOffset() + left.getZOffset())) mask |= 1;
		if (isConnected(world, pos, meta, cursor, up.getXOffset(), up.getYOffset(), up.getZOffset())) mask |= 1 << 1;
		if (isConnected(world, pos, meta, cursor, up.getXOffset() + right.getXOffset(), up.getYOffset() + right.getYOffset(), up.getZOffset() + right.getZOffset())) mask |= 1 << 2;
		if (isConnected(world, pos, meta, cursor, left.getXOffset(), left.getYOffset(), left.getZOffset())) mask |= 1 << 3;
		if (isConnected(world, pos, meta, cursor, right.getXOffset(), right.getYOffset(), right.getZOffset())) mask |= 1 << 4;
		if (isConnected(world, pos, meta, cursor, down.getXOffset() + left.getXOffset(), down.getYOffset() + left.getYOffset(), down.getZOffset() + left.getZOffset())) mask |= 1 << 5;
		if (isConnected(world, pos, meta, cursor, down.getXOffset(), down.getYOffset(), down.getZOffset())) mask |= 1 << 6;
		if (isConnected(world, pos, meta, cursor, down.getXOffset() + right.getXOffset(), down.getYOffset() + right.getYOffset(), down.getZOffset() + right.getZOffset())) mask |= 1 << 7;
		return mask;
	}

	private boolean isConnected(IBlockAccess world, BlockPos origin, int meta, BlockPos.MutableBlockPos cursor,
								int offsetX, int offsetY, int offsetZ) {
		cursor.setPos(origin.getX() + offsetX, origin.getY() + offsetY, origin.getZ() + offsetZ);
		IBlockState neighbor = world.getBlockState(cursor);
		return neighbor.getBlock() == this && getMetaFromState(neighbor) == meta;
	}

	@Override
	@SideOnly(Side.CLIENT)
	public void registerSprite(TextureMap map) {
		String namespace = getRegistryName().getNamespace();
		int count = BlockEnums.PlatemetalType.VALUES.length;
		baseSprites = new TextureAtlasSprite[count];
		ctSprites = new TextureAtlasSprite[count];
		for (int i = 0; i < count; i++) {
			String name = BlockEnums.PlatemetalType.VALUES[i].name().toLowerCase(Locale.US);
			baseSprites[i] = map.registerSprite(new ResourceLocation(namespace, "blocks/platemetal." + name));
			ctSprites[i] = map.registerSprite(new ResourceLocation(namespace, "blocks/platemetal." + name + "_ct"));
		}
	}

	@Override
	@SideOnly(Side.CLIENT)
	public void bakeModel(ModelBakeEvent event) {
		int count = BlockEnums.PlatemetalType.VALUES.length;
		for (int meta = 0; meta < count; meta++) {
			TextureAtlasSprite[] bases = new TextureAtlasSprite[6];
			TextureAtlasSprite[] connected = new TextureAtlasSprite[6];
			for (EnumFacing face : EnumFacing.VALUES) {
				bases[face.getIndex()] = baseSprites[meta];
				connected[face.getIndex()] = ctSprites[meta];
			}
			IBakedModel model = new BlockPileConnectedModel(bases, connected);
			event.getModelRegistry().putObject(
					new ModelResourceLocation(getRegistryName(), "meta=" + meta), model);
		}
	}
}
