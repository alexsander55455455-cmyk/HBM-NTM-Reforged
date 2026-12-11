package com.hbm.tileentity.machine;

import com.hbm.api.fluidmk2.IFluidReceiverMK2;
import com.hbm.capability.NTMFluidHandlerWrapper;
import com.hbm.handler.pollution.PollutionHandler;
import com.hbm.inventory.fluid.FluidType;
import com.hbm.inventory.fluid.Fluids;
import com.hbm.inventory.fluid.tank.FluidTankNTM;
import com.hbm.lib.ForgeDirection;
import com.hbm.module.portmanager.ModulePortManFluidAdaptive;
import com.hbm.tileentity.IBufPacketReceiver;
import com.hbm.tileentity.TileEntityLoadedBase;
import com.hbm.tileentity.TilePort.PortDef;
import com.hbm.tileentity.TilePortShapes;
import io.netty.buffer.ByteBuf;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.ITickable;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.fluids.capability.CapabilityFluidHandler;

import javax.annotation.Nullable;

public abstract class TileEntityChimneyBase extends TileEntityLoadedBase implements IBufPacketReceiver, ITickable, IFluidReceiverMK2 {

    public long ashTick = 0;
    public long sootTick = 0;
    public int onTicks;
    public FluidTankNTM[] tanks;
    protected final ModulePortManFluidAdaptive moduleSmokePorts;
    protected PortDef[] cachedPorts;

    public TileEntityChimneyBase() {
        tanks = new FluidTankNTM[] {
                new FluidTankNTM(Fluids.SMOKE, 1_000_000),
                new FluidTankNTM(Fluids.SMOKE_LEADED, 1_000_000),
                new FluidTankNTM(Fluids.SMOKE_POISON, 1_000_000)
        };
        moduleSmokePorts = registerPortManager(new ModulePortManFluidAdaptive(this).setInputTanks(tanks));
    }

    public PortDef[] getPorts() {
        if (cachedPorts == null) cachedPorts = TilePortShapes.flare(pos.getX(), pos.getY(), pos.getZ());
        return cachedPorts;
    }

    @Override
    public void update() {

        if(!world.isRemote) {

            moduleSmokePorts.update(getPorts());

            if(ashTick > 0 || sootTick > 0) {

                TileEntity below = world.getTileEntity(pos.add(0, -1, 0));

                if(below instanceof TileEntityAshpit ashpit) {
                    ashpit.ashLevelFly += (int) ashTick;
                    ashpit.ashLevelSoot += (int) sootTick;
                }
                this.ashTick = 0;
                this.sootTick = 0;
            }

            networkPackNT(150);

            if(onTicks > 0) onTicks--;

        } else {

            if(onTicks > 0) {
                this.spawnParticles();
            }
        }
    }

    public boolean cpaturesAsh() {
        return true;
    }

    public boolean cpaturesSoot() {
        return false;
    }

    public void spawnParticles() { }

    @Override
    public void serialize(ByteBuf buf) {
        buf.writeInt(onTicks);
    }

    @Override
    public void deserialize(ByteBuf buf) {
        this.onTicks = buf.readInt();
    }

    @Override
    public boolean canConnect(FluidType type, ForgeDirection dir) {
        return (dir == ForgeDirection.NORTH || dir == ForgeDirection.SOUTH || dir == ForgeDirection.EAST || dir == ForgeDirection.WEST) &&
                (type == Fluids.SMOKE || type == Fluids.SMOKE_LEADED || type == Fluids.SMOKE_POISON);
    }

    @Override
    public long transferFluid(FluidType type, int pressure, long fluid) {

        if(type != Fluids.SMOKE && type != Fluids.SMOKE_LEADED && type != Fluids.SMOKE_POISON) return fluid;

        onTicks = 20;

        if(cpaturesAsh()) ashTick += fluid;
        if(cpaturesSoot()) sootTick += fluid;

        fluid *= getPollutionMod();

        if(type == Fluids.SMOKE) PollutionHandler.incrementPollution(world, pos, PollutionHandler.PollutionType.SOOT, fluid / 100F);
        if(type == Fluids.SMOKE_LEADED) PollutionHandler.incrementPollution(world, pos, PollutionHandler.PollutionType.HEAVYMETAL, fluid / 100F);
        if(type == Fluids.SMOKE_POISON) PollutionHandler.incrementPollution(world, pos, PollutionHandler.PollutionType.POISON, fluid / 100F);

        return 0;
    }

    public abstract double getPollutionMod();

    @Override
    public long getDemand(FluidType type, int pressure) {
        return 1_000_000;
    }

    @Override
    public FluidTankNTM[] getAllTanks() {
        return new FluidTankNTM[] {};
    }

    @Override
    public boolean hasCapability(Capability<?> capability, @Nullable EnumFacing facing) {
        if (capability == CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY) {
            return true;
        }
        return super.hasCapability(capability, facing);
    }

    @Override
    public <T> T getCapability(Capability<T> capability, @Nullable EnumFacing facing) {
        if (capability == CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY) {
            return CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY.cast(
                    new NTMFluidHandlerWrapper(this)
            );
        }
        return super.getCapability(capability, facing);
    }

}
