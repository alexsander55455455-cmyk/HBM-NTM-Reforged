package com.hbm.api.fluidmk2;

import com.hbm.inventory.fluid.FluidType;

public interface IFluidPipeSingle extends IFluidPipeMK2 {

    FluidType getType();

    void setType(FluidType type);
}
