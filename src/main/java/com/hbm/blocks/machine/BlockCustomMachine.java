package com.hbm.blocks.machine;

import com.hbm.blocks.ICustomBlockItem;
import com.hbm.blocks.ModBlocks;
import com.hbm.config.CustomMachineConfigJSON;
import com.hbm.config.CustomMachineConfigJSON.MachineConfiguration;
import com.hbm.items.ModItems;
import com.hbm.items.block.ItemCustomMachine;
import com.hbm.main.MainRegistry;
import com.hbm.tileentity.machine.TileEntityCustomMachine;
import net.minecraft.block.BlockContainer;
import net.minecraft.block.BlockHorizontal;
import net.minecraft.block.material.Material;
import net.minecraft.block.properties.PropertyDirection;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.stats.StatList;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumBlockRenderType;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.Mirror;
import net.minecraft.util.NonNullList;
import net.minecraft.util.Rotation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.fml.common.network.internal.FMLNetworkHandler;
import net.minecraftforge.fml.common.registry.ForgeRegistries;

import java.util.Random;

public class BlockCustomMachine extends BlockContainer implements ICustomBlockItem {

    public static final PropertyDirection FACING = BlockHorizontal.FACING;
    private final ThreadLocal<Integer> harvestedMeta = new ThreadLocal<>();

    public BlockCustomMachine(String name) {
        super(Material.IRON);
        this.setTranslationKey(name);
        this.setRegistryName(name);
        this.setDefaultState(this.blockState.getBaseState().withProperty(FACING, EnumFacing.NORTH));
        ModBlocks.ALL_BLOCKS.add(this);
    }

    @Override
    public void registerItem() {
        ItemCustomMachine itemBlock = new ItemCustomMachine(this);
        itemBlock.setRegistryName(this.getRegistryName());
        ForgeRegistries.ITEMS.register(itemBlock);
    }

    @Override
    public TileEntity createNewTileEntity(World worldIn, int meta) {
        return new TileEntityCustomMachine();
    }

    @Override
    public EnumBlockRenderType getRenderType(IBlockState state) {
        return EnumBlockRenderType.MODEL;
    }

    @Override
    protected BlockStateContainer createBlockState() {
        return new BlockStateContainer(this, FACING);
    }

    @Override
    public IBlockState getStateFromMeta(int meta) {
        EnumFacing facing = EnumFacing.byIndex(meta);
        if (facing.getAxis() == EnumFacing.Axis.Y) {
            facing = EnumFacing.NORTH;
        }
        return this.getDefaultState().withProperty(FACING, facing);
    }

    @Override
    public int getMetaFromState(IBlockState state) {
        return state.getValue(FACING).getIndex();
    }

    @Override
    public IBlockState withRotation(IBlockState state, Rotation rot) {
        return state.withProperty(FACING, rot.rotate(state.getValue(FACING)));
    }

    @Override
    public IBlockState withMirror(IBlockState state, Mirror mirrorIn) {
        return state.withRotation(mirrorIn.toRotation(state.getValue(FACING)));
    }

    @Override
    public void getSubBlocks(CreativeTabs itemIn, NonNullList<ItemStack> items) {
        for (int i = 0; i < CustomMachineConfigJSON.niceList.size(); i++) {
            items.add(new ItemStack(this, 1, 100 + i));
        }
    }

    @Override
    public boolean onBlockActivated(World world, BlockPos pos, IBlockState state, EntityPlayer player, EnumHand hand, EnumFacing facing, float hitX, float hitY, float hitZ) {
        if (world.isRemote) {
            return true;
        }
        if (!player.isSneaking()) {
            TileEntity te = world.getTileEntity(pos);
            if (te instanceof TileEntityCustomMachine) {
                TileEntityCustomMachine tile = (TileEntityCustomMachine) te;
                if (tile.checkStructure()) {
                    FMLNetworkHandler.openGui(player, MainRegistry.instance, 0, world, pos.getX(), pos.getY(), pos.getZ());
                } else {
                    ItemStack held = player.getHeldItem(hand);
                    if (!held.isEmpty() && held.getItem() == ModItems.wand_s) {
                        if (tile.config == null) {
                            player.sendStatusMessage(new TextComponentTranslation("chat.custom_machine.no_config"), true);
                        } else {
                            tile.buildStructure();
                            String result = tile.checkStructure() ? "chat.custom_machine.built" : "chat.custom_machine.incomplete";
                            player.sendStatusMessage(new TextComponentTranslation(result), true);
                        }
                    }
                }
            }
            return true;
        }
        return false;
    }

    @Override
    public void onBlockPlacedBy(World world, BlockPos pos, IBlockState state, EntityLivingBase placer, ItemStack stack) {
        world.setBlockState(pos, state.withProperty(FACING, placer.getHorizontalFacing().getOpposite()), 2);

        TileEntity te = world.getTileEntity(pos);
        if (te instanceof TileEntityCustomMachine) {
            TileEntityCustomMachine tile = (TileEntityCustomMachine) te;
            int id = stack.getMetadata() - 100;
            MachineConfiguration config = null;
            if (stack.hasTagCompound() && stack.getTagCompound().hasKey("machineType")) {
                config = CustomMachineConfigJSON.customMachines.get(stack.getTagCompound().getString("machineType"));
            }
            if (config == null && id >= 0 && id < CustomMachineConfigJSON.niceList.size()) {
                config = CustomMachineConfigJSON.niceList.get(id);
            }
            if (config != null) {
                tile.machineType = config.unlocalizedName;
                tile.init();
                tile.markChanged();
            }
        }
    }

    @Override
    public void onBlockHarvested(World worldIn, BlockPos pos, IBlockState state, EntityPlayer player) {
        TileEntity te = worldIn.getTileEntity(pos);
        if (te instanceof TileEntityCustomMachine) {
            TileEntityCustomMachine tile = (TileEntityCustomMachine) te;
            int index = tile.config != null ? CustomMachineConfigJSON.niceList.indexOf(tile.config) : -1;
            if (index >= 0) {
                harvestedMeta.set(100 + index);
            }
        }
        if (!player.capabilities.isCreativeMode) {
            harvesters.set(player);
            this.dropBlockAsItem(worldIn, pos, state, 0);
            harvesters.set(null);
        }
        harvestedMeta.remove();
    }

    @Override
    public void harvestBlock(World worldIn, EntityPlayer player, BlockPos pos, IBlockState state, TileEntity te, ItemStack stack) {
        player.addStat(StatList.getBlockStats(this));
        player.addExhaustion(0.005F);
    }

    @Override
    public void getDrops(NonNullList<ItemStack> drops, IBlockAccess world, BlockPos pos, IBlockState state, int fortune) {
        Item item = Item.getItemFromBlock(this);
        Integer cached = harvestedMeta.get();
        if (cached != null) {
            drops.add(new ItemStack(item, 1, cached));
            return;
        }
        TileEntity te = world.getTileEntity(pos);
        if (te instanceof TileEntityCustomMachine) {
            TileEntityCustomMachine tile = (TileEntityCustomMachine) te;
            int index = tile.config != null ? CustomMachineConfigJSON.niceList.indexOf(tile.config) : -1;
            if (index >= 0) {
                drops.add(new ItemStack(item, 1, 100 + index));
            }
        }
    }

    @Override
    public ItemStack getPickBlock(IBlockState state, RayTraceResult target, World world, BlockPos pos, EntityPlayer player) {
        TileEntity te = world.getTileEntity(pos);
        if (te instanceof TileEntityCustomMachine) {
            TileEntityCustomMachine tile = (TileEntityCustomMachine) te;
            int index = tile.config != null ? CustomMachineConfigJSON.niceList.indexOf(tile.config) : -1;
            if (index >= 0) {
                return new ItemStack(this, 1, 100 + index);
            }
        }
        return super.getPickBlock(state, target, world, pos, player);
    }

    @Override
    public void breakBlock(World world, BlockPos pos, IBlockState state) {
        TileEntity te = world.getTileEntity(pos);
        if (te instanceof TileEntityCustomMachine) {
            TileEntityCustomMachine tile = (TileEntityCustomMachine) te;
            Random rand = world.rand;
            for (int i = 0; i < tile.inventory.getSlots(); i++) {
                if (i >= 10 && i <= 15) {
                    continue; // do NOT drop pattern filters
                }
                ItemStack stack = tile.inventory.getStackInSlot(i);
                if (!stack.isEmpty()) {
                    float dx = rand.nextFloat() * 0.8F + 0.1F;
                    float dy = rand.nextFloat() * 0.8F + 0.1F;
                    float dz = rand.nextFloat() * 0.8F + 0.1F;
                    ItemStack copy = stack.copy();
                    while (!copy.isEmpty()) {
                        int count = Math.min(rand.nextInt(21) + 10, copy.getCount());
                        ItemStack drop = copy.splitStack(count);
                        EntityItem entityItem = new EntityItem(world, pos.getX() + dx, pos.getY() + dy, pos.getZ() + dz, drop);
                        entityItem.motionX = rand.nextGaussian() * 0.05F;
                        entityItem.motionY = rand.nextGaussian() * 0.05F + 0.2F;
                        entityItem.motionZ = rand.nextGaussian() * 0.05F;
                        world.spawnEntity(entityItem);
                    }
                }
            }
            world.updateComparatorOutputLevel(pos, this);
        }
        super.breakBlock(world, pos, state);
    }
}
