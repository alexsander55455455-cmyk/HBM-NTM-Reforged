package com.hbm.tileentity.machine;

import com.hbm.blocks.BlockDummyable;
import com.hbm.interfaces.AutoRegister;
import com.hbm.inventory.fluid.FluidType;
import com.hbm.lib.DirPos;
import com.hbm.lib.ForgeDirection;
import com.hbm.tileentity.TilePort.PortDef;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

@AutoRegister
public class TileEntityMachineBigAssTank extends TileEntityBarrel {

	public TileEntityMachineBigAssTank() {
		super(16_000_000);
	}

	@Override
	public String getDefaultName() {
		return "container.bigAssTank";
	}

	@Override
	public long getReceiverSpeed(FluidType type, int pressure) {
		return (!this.tilted && (mode == 0 || mode == 1)) ? Math.max(50_000L, (tankNew.getMaxFill() - tankNew.getFill()) / 100L) : 0;
	}

	@Override
	public long getProviderSpeed(FluidType type, int pressure) {
		return (!this.tilted && (mode == 1 || mode == 2)) ? Math.max(50_000L, tankNew.getFill() / 100L) : 0;
	}

	@Override
	public void update() {
		if (!world.isRemote) {
			this.checkTilt(TiltType.UNAVOIDABLE, true);
		}
		super.update();
	}

	@Override
	public int getFloorCount() {
		return 4 * 4;
	}

	@Override
	public BlockPos getFloorPosFromIndex(int index) {
		return this.standardFloor7x7(index);
	}

	@Override
	public void checkFluidInteraction() {
		if (tankNew.getTankType().isAntimatter()) {
			world.destroyBlock(pos, false);
			world.newExplosion(null, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 10, true, true);
		}
	}

	@Override
	public DirPos[] getConPos() {
		ForgeDirection dir = ForgeDirection.getOrientation(this.getBlockMetadata() - BlockDummyable.offset);
		return new DirPos[] {
			new DirPos(pos.getX() + dir.offsetX * 7, pos.getY(), pos.getZ() + dir.offsetZ * 7, dir),
			new DirPos(pos.getX() - dir.offsetX * 7, pos.getY(), pos.getZ() - dir.offsetZ * 7, dir.getOpposite())
		};
	}

	@Override
	public PortDef[] getPorts() {
		if (cachedPorts == null) {
			ForgeDirection dir = ForgeDirection.getOrientation(this.getBlockMetadata() - BlockDummyable.offset);
			cachedPorts = new PortDef[] {
				PortDef.make(pos.getX() + dir.offsetX * 6, pos.getY(), pos.getZ() + dir.offsetZ * 6, dir),
				PortDef.make(pos.getX() - dir.offsetX * 6, pos.getY(), pos.getZ() - dir.offsetZ * 6, dir.getOpposite())
			};
		}
		return cachedPorts;
	}

	private AxisAlignedBB bb = null;

	@Override
	public AxisAlignedBB getRenderBoundingBox() {
		if (bb == null) {
			bb = new AxisAlignedBB(
				pos.getX() - 6,
				pos.getY(),
				pos.getZ() - 6,
				pos.getX() + 7,
				pos.getY() + 5,
				pos.getZ() + 7
			);
		}
		return bb;
	}

	@Override
	@SideOnly(Side.CLIENT)
	public double getMaxRenderDistanceSquared() {
		return 65536.0D;
	}
}
