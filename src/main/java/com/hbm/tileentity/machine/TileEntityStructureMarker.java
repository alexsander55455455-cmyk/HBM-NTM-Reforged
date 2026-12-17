package com.hbm.tileentity.machine;

import com.hbm.interfaces.AutoRegister;
import net.minecraft.block.BlockHorizontal;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

@AutoRegister
public class TileEntityStructureMarker extends TileEntity {
    public BlockPos getBaseCenter() {
        return pos.offset(world.getBlockState(pos).getValue(BlockHorizontal.FACING).getOpposite(), 10);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public AxisAlignedBB getRenderBoundingBox() {
        return new AxisAlignedBB(pos).grow(19, 0, 19).expand(0, 12, 0);
    }
}
