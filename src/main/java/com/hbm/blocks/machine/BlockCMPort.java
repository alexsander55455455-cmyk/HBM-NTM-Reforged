package com.hbm.blocks.machine;

import com.hbm.tileentity.TileEntityProxyCombo;
import net.minecraft.block.ITileEntityProvider;
import net.minecraft.block.SoundType;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

public class BlockCMPort<E extends Enum<E>> extends BlockCM<E> implements ITileEntityProvider {

    public BlockCMPort(Material mat, SoundType soundType, String registryName, E[] blockEnum, boolean multiName, boolean multiTexture) {
        super(mat, soundType, registryName, blockEnum, multiName, multiTexture);
        this.hasTileEntity = true;
    }

    @Override
    public TileEntity createNewTileEntity(World worldIn, int meta) {
        return new TileEntityProxyCombo().inventory().power().fluid();
    }

    @Override
    public void breakBlock(World worldIn, BlockPos pos, IBlockState state) {
        super.breakBlock(worldIn, pos, state);
        worldIn.removeTileEntity(pos);
    }
}
