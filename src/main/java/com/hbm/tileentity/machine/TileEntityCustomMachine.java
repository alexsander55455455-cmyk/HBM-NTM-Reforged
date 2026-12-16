package com.hbm.tileentity.machine;

import com.hbm.api.energymk2.IEnergyProviderMK2;
import com.hbm.api.energymk2.IEnergyReceiverMK2;
import com.hbm.api.fluidmk2.IFluidStandardTransceiverMK2;
import com.hbm.api.tile.IHeatSource;
import com.hbm.blocks.ModBlocks;
import com.hbm.blocks.machine.BlockCustomMachine;
import com.hbm.blocks.machine.ReactorResearch;
import com.hbm.config.CustomMachineConfigJSON;
import com.hbm.config.CustomMachineConfigJSON.MachineConfiguration;
import com.hbm.config.CustomMachineConfigJSON.MachineConfiguration.ComponentDefinition;
import com.hbm.handler.pollution.PollutionHandler;
import com.hbm.handler.radiation.ChunkRadiationManager;
import com.hbm.interfaces.AutoRegister;
import com.hbm.inventory.container.ContainerMachineCustom;
import com.hbm.inventory.fluid.FluidStack;
import com.hbm.inventory.fluid.Fluids;
import com.hbm.inventory.fluid.tank.FluidTankNTM;
import com.hbm.inventory.gui.GUIMachineCustom;
import com.hbm.inventory.recipes.CustomMachineRecipes;
import com.hbm.inventory.recipes.CustomMachineRecipes.CustomMachineRecipe;
import com.hbm.lib.DirPos;
import com.hbm.lib.ForgeDirection;
import com.hbm.lib.Library;
import com.hbm.module.portmanager.ModulePortManFluidAdaptive;
import com.hbm.module.portmanager.ModulePortManPower;
import com.hbm.modules.ModulePatternMatcher;
import com.hbm.tileentity.IGUIProvider;
import com.hbm.tileentity.TileEntityProxyBase;
import com.hbm.tileentity.TilePort.PortDef;
import com.hbm.util.BufferUtil;
import com.hbm.util.Compat;
import io.netty.buffer.ByteBuf;
import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.Container;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.ITickable;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;

@AutoRegister
public class TileEntityCustomMachine extends TileEntityMachinePolluting
        implements IFluidStandardTransceiverMK2, IEnergyProviderMK2, IEnergyReceiverMK2, IGUIProvider, ITickable {

    public String machineType;
    public MachineConfiguration config;

    public long power;
    public int flux;
    public int heat;
    public int maxHeat;
    public int progress;
    public int maxProgress = 1;
    public FluidTankNTM[] inputTanks = new FluidTankNTM[0];
    public FluidTankNTM[] outputTanks = new FluidTankNTM[0];
    public ModulePatternMatcher matcher = new ModulePatternMatcher(6);
    public int structureCheckDelay;
    public boolean structureOK = false;
    public CustomMachineRecipe cachedRecipe;

    public PortDef[] ports = new PortDef[0];
    public List<DirPos> fluxPos = new ArrayList<>();
    public List<DirPos> heatPos = new ArrayList<>();

    protected final ModulePortManFluidAdaptive moduleFluidPorts;
    protected final ModulePortManPower modulePowerPorts;

    public TileEntityCustomMachine() {
        /*
         * 0: Battery
         * 1-3: Fluid IDs
         * 4-9: Inputs
         * 10-15: Template
         * 16-21: Output
         */
        super(22, 100, true, true);
        this.moduleFluidPorts = registerPortManager(new ModulePortManFluidAdaptive(this));
        this.modulePowerPorts = registerPortManager(new ModulePortManPower(this));
    }

    public void init() {
        MachineConfiguration cfg = this.machineType != null ? CustomMachineConfigJSON.customMachines.get(this.machineType) : null;

        if (cfg != null) {
            this.config = cfg;

            inputTanks = new FluidTankNTM[Math.max(0, Math.min(3, cfg.fluidInCount))];
            for (int i = 0; i < inputTanks.length; i++) {
                inputTanks[i] = new FluidTankNTM(Fluids.NONE, cfg.fluidInCap).withOwner(this);
            }
            outputTanks = new FluidTankNTM[Math.max(0, Math.min(3, cfg.fluidOutCount))];
            for (int i = 0; i < outputTanks.length; i++) {
                outputTanks[i] = new FluidTankNTM(Fluids.NONE, cfg.fluidOutCap).withOwner(this);
            }
            maxHeat = cfg.maxHeat;
            matcher = new ModulePatternMatcher(Math.max(0, Math.min(6, cfg.itemInCount)));
            int polCap = Math.max(1, cfg.maxPollutionCap);
            smoke.changeTankSize(polCap);
            smoke_leaded.changeTankSize(polCap);
            smoke_poison.changeTankSize(polCap);

            moduleFluidPorts.setInputTanks(inputTanks).setOutputTanks(outputTanks);
            if (cfg.generatorMode) {
                modulePowerPorts.onlyOutput();
            } else {
                modulePowerPorts.onlyInput();
            }
        } else if (world != null && !world.isRemote && pos != null) {
            world.setBlockToAir(pos);
        }
    }

    @Override
    public String getDefaultName() {
        return config != null ? config.localizedName : "INVALID";
    }

    @Override
    public void update() {
        if (!world.isRemote) {
            if (config == null) {
                if (this.machineType != null && !this.machineType.isEmpty()) {
                    this.init();
                }
                if (config == null) {
                    world.setBlockToAir(pos);
                    return;
                }
            }

            if (this.structureOK) {
                this.moduleFluidPorts.update(ports);
                this.moduleSmokePorts.update(ports);
                this.modulePowerPorts.update(ports);
            } else {
                this.moduleFluidPorts.destroy();
                this.moduleSmokePorts.destroy();
                this.modulePowerPorts.destroy();
            }

            this.power = Library.chargeTEFromItems(inventory, 0, power, this.config.maxPower);

            if (this.inputTanks.length > 0) this.inputTanks[0].setType(1, inventory);
            if (this.inputTanks.length > 1) this.inputTanks[1].setType(2, inventory);
            if (this.inputTanks.length > 2) this.inputTanks[2].setType(3, inventory);

            this.structureCheckDelay--;
            if (this.structureCheckDelay <= 0) this.checkStructure();

            if (this.world.getTotalWorldTime() % 20 == 0) {
                for (byte d = 2; d < 6; d++) {
                    ForgeDirection dir = ForgeDirection.getOrientation(d);
                    for (DirPos fPos : this.fluxPos) {
                        BlockPos checkPos = new BlockPos(fPos.getPos().getX() + dir.offsetX, fPos.getPos().getY(), fPos.getPos().getZ() + dir.offsetZ);
                        Block b = world.getBlockState(checkPos).getBlock();
                        if (b == ModBlocks.reactor_research) {
                            int[] source = ((ReactorResearch) ModBlocks.reactor_research).findCore(world, checkPos.getX(), checkPos.getY(), checkPos.getZ());
                            if (source != null) {
                                TileEntity tile = world.getTileEntity(new BlockPos(source[0], source[1], source[2]));
                                if (tile instanceof TileEntityReactorResearch) {
                                    this.flux = ((TileEntityReactorResearch) tile).totalFlux;
                                }
                            }
                        }
                    }
                    if (config.maxHeat > 0) {
                        for (DirPos hPos : this.heatPos) {
                            this.tryPullHeat(new BlockPos(hPos.getPos().getX() + dir.offsetX, hPos.getPos().getY() - 1, hPos.getPos().getZ() + dir.offsetZ));
                        }
                    }
                }
            }

            if (this.structureOK) {
                if (config.generatorMode) {
                    if (this.cachedRecipe == null) {
                        CustomMachineRecipe recipe = this.getMatchingRecipe();
                        if (recipe != null && this.hasRequiredQuantities(recipe) && this.hasSpace(recipe)) {
                            this.cachedRecipe = recipe;
                            this.useUpInput(recipe);
                        }
                    }

                    if (this.cachedRecipe != null && this.hasSpace(cachedRecipe)) {
                        this.maxProgress = (int) Math.max(cachedRecipe.duration / this.config.recipeSpeedMult, 1);
                        int powerReq = (int) Math.max(cachedRecipe.consumptionPerTick * this.config.recipeConsumptionMult, 1);

                        this.progress++;
                        this.power += powerReq;
                        this.heat = Math.max(0, this.heat - cachedRecipe.heat);
                        if (power > config.maxPower) power = config.maxPower;
                        if (world.getTotalWorldTime() % 20 == 0) {
                            pollution(cachedRecipe);
                            radiation(cachedRecipe);
                        }
                        if (progress >= this.maxProgress) {
                            this.progress = 0;
                            this.processRecipe(cachedRecipe);
                            this.cachedRecipe = null;
                        }
                        this.markChanged();
                    }
                } else {
                    CustomMachineRecipe recipe = this.getMatchingRecipe();

                    if (recipe != null) {
                        this.maxProgress = (int) Math.max(recipe.duration / this.config.recipeSpeedMult, 1);
                        int powerReq = (int) Math.max(recipe.consumptionPerTick * this.config.recipeConsumptionMult, 1);

                        if (this.power >= powerReq && this.hasRequiredQuantities(recipe) && this.hasSpace(recipe)) {
                            this.progress++;
                            this.power -= powerReq;
                            this.heat = Math.max(0, this.heat - recipe.heat);
                            if (world.getTotalWorldTime() % 20 == 0) {
                                pollution(recipe);
                                radiation(recipe);
                            }
                            if (progress >= this.maxProgress) {
                                this.progress = 0;
                                this.useUpInput(recipe);
                                this.processRecipe(recipe);
                            }
                            this.markChanged();
                        }
                    } else {
                        this.progress = 0;
                    }
                }
            } else {
                this.progress = 0;
            }
            this.networkPackNT(50);
        }
    }

    @Override
    public void serialize(ByteBuf buf) {
        super.serialize(buf);

        BufferUtil.writeString(buf, this.machineType != null ? this.machineType : "");

        buf.writeLong(power);
        buf.writeInt(progress);
        buf.writeInt(flux);
        buf.writeInt(heat);
        buf.writeBoolean(structureOK);
        buf.writeInt(maxProgress);
        for (FluidTankNTM inputTank : inputTanks) inputTank.serialize(buf);
        for (FluidTankNTM outputTank : outputTanks) outputTank.serialize(buf);
        if (this.matcher != null) this.matcher.serialize(buf);
    }

    @Override
    public void deserialize(ByteBuf buf) {
        super.deserialize(buf);

        this.machineType = BufferUtil.readString(buf);
        if (this.config == null && this.machineType != null && !this.machineType.isEmpty()) {
            this.init();
        }

        this.power = buf.readLong();
        this.progress = buf.readInt();
        this.flux = buf.readInt();
        this.heat = buf.readInt();
        this.structureOK = buf.readBoolean();
        this.maxProgress = Math.max(1, buf.readInt());
        for (FluidTankNTM inputTank : inputTanks) inputTank.deserialize(buf);
        for (FluidTankNTM outputTank : outputTanks) outputTank.deserialize(buf);
        if (this.matcher != null) this.matcher.deserialize(buf);
    }

    /** Only accepts inputs in a fixed order, saves performance because there are no permutations to check */
    public CustomMachineRecipe getMatchingRecipe() {
        if (this.config == null) return null;
        List<CustomMachineRecipe> recipes = CustomMachineRecipes.recipes.get(this.config.recipeKey);
        if (recipes == null || recipes.isEmpty()) return null;

        outer:
        for (CustomMachineRecipe recipe : recipes) {
            if (recipe.inputFluids.length > this.inputTanks.length) continue;
            for (int i = 0; i < recipe.inputFluids.length; i++) {
                if (this.inputTanks[i].getTankType() != recipe.inputFluids[i].type
                        || this.inputTanks[i].getPressure() != recipe.inputFluids[i].pressure) {
                    continue outer;
                }
            }

            for (int i = 0; i < recipe.inputItems.length; i++) {
                ItemStack slotStack = inventory.getStackInSlot(i + 4);
                if (recipe.inputItems[i] != null && slotStack.isEmpty()) continue outer;
                if (recipe.inputItems[i] != null && !recipe.inputItems[i].matchesRecipe(slotStack, true)) continue outer;
            }

            return recipe;
        }

        return null;
    }

    public void pollution(CustomMachineRecipe recipe) {
        if (recipe.pollutionType == null || recipe.pollutionType.isEmpty() || recipe.pollutionAmount == 0) return;
        PollutionHandler.PollutionType type;
        try {
            type = PollutionHandler.PollutionType.valueOf(recipe.pollutionType);
        } catch (IllegalArgumentException ignored) {
            return;
        }
        if (recipe.pollutionAmount > 0) {
            this.pollute(type, recipe.pollutionAmount);
        } else if (recipe.pollutionAmount < 0
                && PollutionHandler.getPollution(world, pos, type) >= -recipe.pollutionAmount) {
            PollutionHandler.decrementPollution(world, pos, type, -recipe.pollutionAmount);
        }
    }

    public void radiation(CustomMachineRecipe recipe) {
        if (recipe.radiationAmount > 0) {
            ChunkRadiationManager.proxy.incrementRad(world, pos, recipe.radiationAmount);
        } else if (recipe.radiationAmount < 0) {
            ChunkRadiationManager.proxy.decrementRad(world, pos, -recipe.radiationAmount);
        }
    }

    protected void tryPullHeat(BlockPos sourcePos) {
        TileEntity con = world.getTileEntity(sourcePos);

        if (con instanceof IHeatSource) {
            IHeatSource source = (IHeatSource) con;
            int diff = source.getHeatStored() - this.heat;

            if (diff > 0) {
                source.useUpHeat(diff);
                this.heat += diff;
                if (this.heat > this.maxHeat) {
                    this.heat = this.maxHeat;
                }
            }
        }
    }

    public boolean hasRequiredQuantities(CustomMachineRecipe recipe) {
        for (int i = 0; i < recipe.inputFluids.length; i++) {
            if (i >= this.inputTanks.length || this.inputTanks[i].getFill() < recipe.inputFluids[i].fill) return false;
        }

        for (int i = 0; i < recipe.inputItems.length; i++) {
            ItemStack slotStack = inventory.getStackInSlot(i + 4);
            if (slotStack.isEmpty() || slotStack.getCount() < recipe.inputItems[i].stacksize) return false;
        }
        if (config.fluxMode && this.flux < recipe.flux) return false;
        if (config.maxHeat > 0 && recipe.heat > 0 && this.heat < recipe.heat) return false;
        return true;
    }

    public boolean hasSpace(CustomMachineRecipe recipe) {
        for (int i = 0; i < recipe.outputFluids.length; i++) {
            if (i >= this.outputTanks.length) return false;
            FluidTankNTM tank = outputTanks[i];
            FluidStack output = recipe.outputFluids[i];
            if (output.fill > tank.getMaxFill() - tank.getFill()) return false;
            if (tank.getFill() > 0 && (tank.getTankType() != output.type || tank.getPressure() != output.pressure)) return false;
        }

        for (int i = 0; i < recipe.outputItems.length; i++) {
            ItemStack slotStack = inventory.getStackInSlot(i + 16);
            ItemStack out = recipe.outputItems[i].getKey();
            if (!slotStack.isEmpty() && (slotStack.getItem() != out.getItem() || slotStack.getMetadata() != out.getMetadata())) {
                return false;
            }
            if (!slotStack.isEmpty() && slotStack.getCount() + out.getCount() > slotStack.getMaxStackSize()) {
                return false;
            }
        }

        return true;
    }

    public void useUpInput(CustomMachineRecipe recipe) {
        for (int i = 0; i < recipe.inputFluids.length; i++) {
            this.inputTanks[i].setFill(this.inputTanks[i].getFill() - recipe.inputFluids[i].fill);
        }

        for (int i = 0; i < recipe.inputItems.length; i++) {
            inventory.extractItem(i + 4, recipe.inputItems[i].stacksize, false);
        }
    }

    public void processRecipe(CustomMachineRecipe recipe) {
        for (int i = 0; i < recipe.outputFluids.length; i++) {
            FluidTankNTM tank = outputTanks[i];
            FluidStack output = recipe.outputFluids[i];
            if (tank.getFill() == 0) tank.conform(output);
            tank.setFill(tank.getFill() + output.fill);
        }

        for (int i = 0; i < recipe.outputItems.length; i++) {
            if (world.rand.nextFloat() < recipe.outputItems[i].getValue()) {
                ItemStack out = recipe.outputItems[i].getKey().copy();
                ItemStack existing = inventory.getStackInSlot(i + 16);
                if (existing.isEmpty()) {
                    inventory.setStackInSlot(i + 16, out);
                } else {
                    existing.grow(out.getCount());
                    inventory.setStackInSlot(i + 16, existing);
                }
            }
        }
    }

    public ForgeDirection getFacingDirection() {
        if (world != null && pos != null) {
            IBlockState state = world.getBlockState(pos);
            if (state.getBlock() instanceof BlockCustomMachine) {
                return ForgeDirection.getOrientation(state.getValue(BlockCustomMachine.FACING).getIndex());
            }
        }
        return ForgeDirection.NORTH;
    }

    public BlockPos getComponentWorldPos(ComponentDefinition comp, ForgeDirection dir, ForgeDirection rot) {
        int x = pos.getX() - dir.offsetX * comp.x + rot.offsetX * comp.x;
        int y = pos.getY() + comp.y;
        int z = pos.getZ() - dir.offsetZ * comp.z + rot.offsetZ * comp.z;
        if (dir == ForgeDirection.EAST || dir == ForgeDirection.WEST) {
            x = pos.getX() + dir.offsetZ * comp.z - rot.offsetZ * comp.z;
            z = pos.getZ() + dir.offsetX * comp.x - rot.offsetX * comp.x;
        }
        return new BlockPos(x, y, z);
    }

    public boolean checkStructure() {
        this.structureCheckDelay = 300;
        this.structureOK = false;
        this.fluxPos.clear();
        this.heatPos.clear();
        if (this.config == null || world == null) return false;

        List<PortDef> portList = new ArrayList<>();
        ForgeDirection dir = getFacingDirection();
        ForgeDirection rot = dir.getRotation(ForgeDirection.UP);

        for (ComponentDefinition comp : config.components) {
            BlockPos cPos = getComponentWorldPos(comp, dir, rot);
            IBlockState state = world.getBlockState(cPos);
            Block b = state.getBlock();
            if (b != comp.block) return false;

            int meta = b.getMetaFromState(state);
            if (!comp.allowedMetas.contains(meta)) return false;

            TileEntity tile = Compat.getTileStandard(world, cPos.getX(), cPos.getY(), cPos.getZ());
            if (tile instanceof TileEntityProxyBase) {
                TileEntityProxyBase proxy = (TileEntityProxyBase) tile;
                proxy.cachedPosition = this.pos;
                proxy.markDirty();
                portList.add(PortDef.make(cPos.getX(), cPos.getY(), cPos.getZ(), ForgeDirection.VALID_DIRECTIONS));
            }
            if (b == ModBlocks.cm_flux) {
                for (ForgeDirection facing : ForgeDirection.VALID_DIRECTIONS) {
                    this.fluxPos.add(new DirPos(cPos.getX() + facing.offsetX, cPos.getY() + facing.offsetY, cPos.getZ() + facing.offsetZ, facing));
                }
            } else if (b == ModBlocks.cm_heat) {
                for (ForgeDirection facing : ForgeDirection.VALID_DIRECTIONS) {
                    this.heatPos.add(new DirPos(cPos.getX() + facing.offsetX, cPos.getY() + facing.offsetY, cPos.getZ() + facing.offsetZ, facing));
                }
            }
        }

        portList.add(PortDef.make(pos.getX(), pos.getY(), pos.getZ(), ForgeDirection.VALID_DIRECTIONS));
        this.ports = portList.toArray(new PortDef[0]);
        this.structureOK = true;
        return true;
    }

    @SuppressWarnings("deprecation")
    public void buildStructure() {
        if (this.config == null || world == null) return;

        ForgeDirection dir = getFacingDirection();
        ForgeDirection rot = dir.getRotation(ForgeDirection.UP);

        for (ComponentDefinition comp : config.components) {
            if (comp.block == null || comp.allowedMetas == null || comp.allowedMetas.isEmpty()) continue;
            BlockPos cPos = getComponentWorldPos(comp, dir, rot);
            int meta = comp.allowedMetas.iterator().next();
            world.setBlockState(cPos, comp.block.getStateFromMeta(meta), 3);
        }
    }

    @Override
    public int[] getAccessibleSlotsFromSide(EnumFacing side) {
        if (this.config == null) return new int[]{};
        if (this.config.itemInCount > 5) return new int[]{4, 5, 6, 7, 8, 9, 16, 17, 18, 19, 20, 21};
        if (this.config.itemInCount > 4) return new int[]{4, 5, 6, 7, 8, 16, 17, 18, 19, 20, 21};
        if (this.config.itemInCount > 3) return new int[]{4, 5, 6, 7, 16, 17, 18, 19, 20, 21};
        if (this.config.itemInCount > 2) return new int[]{4, 5, 6, 16, 17, 18, 19, 20, 21};
        if (this.config.itemInCount > 1) return new int[]{4, 5, 16, 17, 18, 19, 20, 21};
        if (this.config.itemInCount > 0) return new int[]{4, 16, 17, 18, 19, 20, 21};
        return new int[]{16, 17, 18, 19, 20, 21};
    }

    @Override
    public boolean canExtractItem(int slot, ItemStack stack, int amount) {
        return slot >= 16 && slot <= 21;
    }

    @Override
    public boolean isItemValidForSlot(int slot, ItemStack stack) {
        if (slot == 0 || (slot >= 1 && slot <= 3) || (slot >= 10 && slot <= 15)) {
            return true;
        }
        if (slot < 4 || slot > 9) return false;

        int index = slot - 4;
        int filterSlot = slot + 6;
        ItemStack filter = inventory.getStackInSlot(filterSlot);
        if (filter.isEmpty()) return true;

        return matcher != null && index < matcher.modes.length && matcher.isValidForFilter(filter, index, stack);
    }

    @Override
    public void readFromNBT(NBTTagCompound nbt) {
        this.machineType = nbt.getString("machineType");
        if (this.machineType != null && !this.machineType.isEmpty()) {
            this.init();
        }

        super.readFromNBT(nbt);

        this.power = nbt.getLong("power");
        this.progress = nbt.getInteger("progress");
        this.maxProgress = Math.max(1, nbt.getInteger("maxProgress"));
        this.flux = nbt.getInteger("flux");
        this.heat = nbt.getInteger("heat");

        if (this.config != null) {
            for (int i = 0; i < inputTanks.length; i++) inputTanks[i].readFromNBT(nbt, "i" + i);
            for (int i = 0; i < outputTanks.length; i++) outputTanks[i].readFromNBT(nbt, "o" + i);

            if (this.matcher != null) this.matcher.readFromNBT(nbt);

            int index = nbt.hasKey("cachedIndex") ? nbt.getInteger("cachedIndex") : -1;
            List<CustomMachineRecipe> recipeList = CustomMachineRecipes.recipes.get(this.config.recipeKey);
            if (index >= 0 && recipeList != null && index < recipeList.size()) {
                this.cachedRecipe = recipeList.get(index);
            } else {
                this.cachedRecipe = null;
            }
        }
    }

    @Override
    public @NotNull NBTTagCompound writeToNBT(NBTTagCompound nbt) {
        if (machineType != null && !machineType.isEmpty()) {
            nbt.setString("machineType", machineType);
        }
        nbt.setLong("power", power);
        nbt.setInteger("progress", progress);
        nbt.setInteger("maxProgress", maxProgress);
        nbt.setInteger("flux", flux);
        nbt.setInteger("heat", heat);

        if (this.config != null) {
            for (int i = 0; i < inputTanks.length; i++) inputTanks[i].writeToNBT(nbt, "i" + i);
            for (int i = 0; i < outputTanks.length; i++) outputTanks[i].writeToNBT(nbt, "o" + i);

            if (this.matcher != null) this.matcher.writeToNBT(nbt);

            List<CustomMachineRecipe> recipeList = CustomMachineRecipes.recipes.get(this.config.recipeKey);
            if (this.cachedRecipe != null && recipeList != null) {
                nbt.setInteger("cachedIndex", recipeList.indexOf(this.cachedRecipe));
            } else {
                nbt.setInteger("cachedIndex", -1);
            }
        }

        return super.writeToNBT(nbt);
    }

    @Override
    public FluidTankNTM[] getAllTanks() {
        FluidTankNTM[] in = inputTanks != null ? inputTanks : new FluidTankNTM[0];
        FluidTankNTM[] out = outputTanks != null ? outputTanks : new FluidTankNTM[0];
        FluidTankNTM[] all = new FluidTankNTM[in.length + out.length];
        System.arraycopy(in, 0, all, 0, in.length);
        System.arraycopy(out, 0, all, in.length, out.length);
        return all;
    }

    @Override
    public FluidTankNTM[] getSendingTanks() {
        FluidTankNTM[] out = outputTanks != null ? outputTanks : new FluidTankNTM[0];
        FluidTankNTM[] smokes = this.getSmokeTanks();
        FluidTankNTM[] all = new FluidTankNTM[out.length + smokes.length];
        System.arraycopy(out, 0, all, 0, out.length);
        System.arraycopy(smokes, 0, all, out.length, smokes.length);
        return all;
    }

    @Override
    public FluidTankNTM[] getReceivingTanks() {
        return inputTanks != null ? inputTanks : new FluidTankNTM[0];
    }

    @Override
    public Container provideContainer(int ID, EntityPlayer player, World world, int x, int y, int z) {
        if (this.config == null) return null;
        return new ContainerMachineCustom(player.inventory, this);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public GuiScreen provideGUI(int ID, EntityPlayer player, World world, int x, int y, int z) {
        if (this.config == null) return null;
        return new GUIMachineCustom(player.inventory, this);
    }

    @Override
    public long getPower() {
        return this.power;
    }

    @Override
    public long getMaxPower() {
        return this.config != null ? this.config.maxPower : 1;
    }

    @Override
    public void setPower(long power) {
        this.power = power;
    }

    @Override
    public long transferPower(long power, boolean simulate) {
        if (this.config != null && this.config.generatorMode) return power;

        long max = this.getMaxPower();
        long current = this.getPower();
        long accepted = Math.min(power, Math.max(0L, max - current));
        if (!simulate) {
            this.setPower(current + accepted);
        }
        return power - accepted;
    }

    @Override
    public long getReceiverSpeed() {
        if (this.config != null && !this.config.generatorMode) return this.getMaxPower();
        return 0;
    }

    @Override
    public long getProviderSpeed() {
        if (this.config != null && this.config.generatorMode) return this.getMaxPower();
        return 0;
    }
}
