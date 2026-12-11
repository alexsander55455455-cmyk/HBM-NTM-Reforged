package com.hbm.blocks.machine;

import com.hbm.blocks.BlockDummyable;
import com.hbm.blocks.IBlockMulti;
import com.hbm.blocks.ICustomBlockItem;
import com.hbm.interfaces.AutoRegister;
import com.hbm.itempool.ItemPool;
import com.hbm.itempool.ItemPoolsVendingMachine;
import com.hbm.items.ModItems;
import com.hbm.items.block.ItemBlockBase;
import com.hbm.items.weapon.IMetaItemTesr;
import com.hbm.lib.HBMSoundHandler;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.NonNullList;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import net.minecraftforge.fml.common.registry.ForgeRegistries;

public class BlockVendingMachine extends BlockDummyable implements IBlockMulti, IMetaItemTesr, ICustomBlockItem {
    public BlockVendingMachine(String name) {
        super(Material.IRON, name);
        IMetaItemTesr.INSTANCES.add(this);
    }

    @Override
    public TileEntity createNewTileEntity(World world, int meta) {
        return meta >= 12 ? new TileEntityVendingMachine() : null;
    }

    @Override public int getSubCount() { return 2; }
    @Override public int getSubitemCount() { return 2; }
    @Override public String getResourceLocationAsString() { return getRegistryName().toString(); }
    @Override public int[] getDimensions() { return new int[] {1, 0, 0, 0, 0, 0}; }
    @Override public int getOffset() { return 0; }

    @Override
    public void registerItem() {
        ForgeRegistries.ITEMS.register(new ItemBlockBase(this).setRegistryName(getRegistryName()));
    }

    @Override
    public boolean canPlaceBlockAt(World world, BlockPos pos) {
        return super.canPlaceBlockAt(world, pos) && !world.isOutsideBuildHeight(pos.up())
                && world.getBlockState(pos.up()).getBlock().isReplaceable(world, pos.up());
    }

    public int getVariant(IBlockAccess world, BlockPos pos) {
        BlockPos core = findCore(world, pos);
        return core != null && world.getBlockState(core.up()).getBlock() == this
                && world.getBlockState(core.up()).getValue(META) >= extra ? 1 : 0;
    }

    @Override
    public boolean onBlockActivated(World world, BlockPos pos, IBlockState state, EntityPlayer player,
                                    EnumHand hand, EnumFacing face, float hitX, float hitY, float hitZ) {
        ItemStack held = player.getHeldItem(hand);
        if(held.isEmpty() || held.getItem() != ModItems.coin_token) return false;
        if(world.isRemote) return true;
        BlockPos core = findCore(world, pos);
        if(core == null) return false;
        EnumFacing direction = EnumFacing.byIndex(world.getBlockState(core).getValue(META) - offset);
        ItemStack product = ItemPool.getStack(getVariant(world, core) == 0
                ? ItemPoolsVendingMachine.POOL_SODA : ItemPoolsVendingMachine.POOL_SNACKS, world.rand);
        held.shrink(1);
        world.spawnEntity(new EntityItem(world, pos.getX() + 0.5 + direction.getXOffset() * 0.75,
                core.getY() + 0.25, pos.getZ() + 0.5 + direction.getZOffset() * 0.75, product));
        world.playSound(null, pos, HBMSoundHandler.boltOpen, SoundCategory.BLOCKS, 1F, 0.75F);
        return true;
    }

    @Override
    public void onBlockPlacedBy(World world, BlockPos pos, IBlockState state, EntityLivingBase player, ItemStack stack) {
        super.onBlockPlacedBy(world, pos, state, player, stack);
        if(stack.getItemDamage() % 2 == 1 && world.getBlockState(pos.up()).getBlock() == this) {
            makeExtra(world, pos.getX(), pos.getY() + 1, pos.getZ());
        }
    }

    @Override
    public void getDrops(NonNullList<ItemStack> drops, IBlockAccess world, BlockPos pos, IBlockState state, int fortune) {
        drops.add(new ItemStack(this, 1, getVariant(world, pos)));
    }

    @Override
    public ItemStack getPickBlock(IBlockState state, RayTraceResult target, World world, BlockPos pos, EntityPlayer player) {
        return new ItemStack(this, 1, getVariant(world, pos));
    }

    @Override
    public boolean removedByPlayer(IBlockState state, World world, BlockPos pos, EntityPlayer player, boolean willHarvest) {
        if(willHarvest) {
            onBlockHarvested(world, pos, state, player);
            return true;
        }
        return super.removedByPlayer(state, world, pos, player, false);
    }

    @Override
    public void harvestBlock(World world, EntityPlayer player, BlockPos pos, IBlockState state, TileEntity tile, ItemStack tool) {
        try {
            super.harvestBlock(world, player, pos, state, tile, tool);
        } finally {
            world.setBlockToAir(pos);
        }
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void getSubBlocks(CreativeTabs tab, NonNullList<ItemStack> items) {
        items.add(new ItemStack(this, 1, 0));
        items.add(new ItemStack(this, 1, 1));
    }

    @AutoRegister
    public static class TileEntityVendingMachine extends TileEntity {
        private AxisAlignedBB bounds;

        @Override
        public AxisAlignedBB getRenderBoundingBox() {
            if(bounds == null) bounds = new AxisAlignedBB(pos, pos.add(1, 2, 1));
            return bounds;
        }

        @Override
        @SideOnly(Side.CLIENT)
        public double getMaxRenderDistanceSquared() {
            return 65536D;
        }
    }
}
