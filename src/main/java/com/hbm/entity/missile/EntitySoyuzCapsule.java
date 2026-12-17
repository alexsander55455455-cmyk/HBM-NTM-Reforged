package com.hbm.entity.missile;

import com.hbm.blocks.ModBlocks;
import com.hbm.interfaces.AutoRegister;
import com.hbm.items.ModItems;
import com.hbm.tileentity.machine.TileEntitySoyuzCapsule;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.projectile.EntityThrowable;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
@AutoRegister(name = "entity_soyuz_capsule", trackingRange = 1000)
public class EntitySoyuzCapsule extends EntityThrowable {

	public int soyuz;
	public ItemStack[] payload = new ItemStack[18];

	public EntitySoyuzCapsule(World p_i1582_1_) {
		super(p_i1582_1_);
		this.ignoreFrustumCheck = true;
		this.isImmuneToFire = true;
	}
	
	@Override
	public void onUpdate() {

		this.lastTickPosX = this.prevPosX = posX;
		this.lastTickPosY = this.prevPosY = posY;
		this.lastTickPosZ = this.prevPosZ = posZ;
		this.setPosition(posX + this.motionX, posY + this.motionY, posZ + this.motionZ);
		
		if(this.motionY > -0.2)
			this.motionY -= 0.02;
		
		if(posY > 600)
			posY = 600;
        
        BlockPos ground = new BlockPos(this.posX, this.posY, this.posZ);
        if (world.getBlockState(ground).getBlock() == Blocks.AIR || world.isRemote) return;

        BlockPos landing = ground.up();
        IBlockState previous = world.getBlockState(landing);
        // Never overwrite an occupied block or discard cargo when placement fails.
        if (!previous.getBlock().isReplaceable(world, landing) ||
                !world.setBlockState(landing, ModBlocks.soyuz_capsule.getDefaultState())) {
            this.motionX = this.motionY = this.motionZ = 0;
            return;
        }
        TileEntity tile = world.getTileEntity(landing);
        if (!(tile instanceof TileEntitySoyuzCapsule)) {
            if (world.getBlockState(landing).getBlock() == ModBlocks.soyuz_capsule) {
                world.setBlockState(landing, previous);
            }
            this.motionX = this.motionY = this.motionZ = 0;
            return;
        }
        TileEntitySoyuzCapsule capsule = (TileEntitySoyuzCapsule) tile;
        for (int i = 0; i < payload.length; i++) {
            capsule.inventory.setStackInSlot(i, payload[i] == null ? ItemStack.EMPTY : payload[i].copy());
        }
        capsule.inventory.setStackInSlot(18, new ItemStack(ModItems.missile_soyuz, 1, soyuz));
        this.setDead();
    }

	@Override
	protected void onImpact(RayTraceResult p_70184_1_) {
		
	}
	
    @Override
	@SideOnly(Side.CLIENT)
    public boolean isInRangeToRenderDist(double distance)
    {
        return distance < 500000;
    }

	@Override
	public void readEntityFromNBT(NBTTagCompound nbt) {

		NBTTagList list = nbt.getTagList("items", 10);
		
		soyuz = nbt.getInteger("soyuz");

		for (int i = 0; i < list.tagCount(); i++) {
			NBTTagCompound nbt1 = list.getCompoundTagAt(i);
			byte b0 = nbt1.getByte("slot");
			if (b0 >= 0 && b0 < payload.length) {
				payload[b0] = new ItemStack(nbt1);
			}
		}
	}

	@Override
	public void writeEntityToNBT(NBTTagCompound nbt) {

		NBTTagList list = new NBTTagList();
		
		nbt.setInteger("soyuz", soyuz);

		for (int i = 0; i < payload.length; i++) {
			if (payload[i] != null) {
				NBTTagCompound nbt1 = new NBTTagCompound();
				nbt1.setByte("slot", (byte) i);
				payload[i].writeToNBT(nbt1);
				list.appendTag(nbt1);
			}
		}
		nbt.setTag("items", list);
	}
}
