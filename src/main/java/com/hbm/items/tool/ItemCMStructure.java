package com.hbm.items.tool;

import com.google.gson.stream.JsonWriter;
import com.hbm.blocks.ILookOverlay;
import com.hbm.blocks.ModBlocks;
import com.hbm.blocks.machine.BlockCMAnchor;
import com.hbm.items.ModItems;
import com.hbm.lib.ForgeDirection;
import com.hbm.main.MainRegistry;
import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.world.World;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import javax.annotation.Nullable;
import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

public class ItemCMStructure extends Item implements ILookOverlay {

    public ItemCMStructure(String name) {
        this.setTranslationKey(name);
        this.setRegistryName(name);
        this.setMaxStackSize(1);
        this.setFull3D();
        ModItems.ALL_ITEMS.add(this);
    }

    public static File getOutputFile() {
        return new File(MainRegistry.configHbmDir, "CMstructureOutput.txt");
    }

    @Nullable
    public static BlockPos getAnchor(ItemStack stack) {
        if (stack.isEmpty() || !stack.hasTagCompound() || !stack.getTagCompound().hasKey("anchorX")) {
            return null;
        }
        NBTTagCompound nbt = stack.getTagCompound();
        return new BlockPos(nbt.getInteger("anchorX"), nbt.getInteger("anchorY"), nbt.getInteger("anchorZ"));
    }

    public static void setAnchor(ItemStack stack, BlockPos pos) {
        NBTTagCompound nbt = stack.getTagCompound();
        if (nbt == null) {
            nbt = new NBTTagCompound();
            stack.setTagCompound(nbt);
        }
        nbt.setInteger("anchorX", pos.getX());
        nbt.setInteger("anchorY", pos.getY());
        nbt.setInteger("anchorZ", pos.getZ());
    }

    public static void writeToFile(File config, ItemStack stack, World world) {
        if (!stack.hasTagCompound()) return;
        NBTTagCompound nbt = stack.getTagCompound();
        int anchorX = nbt.getInteger("anchorX");
        int anchorY = nbt.getInteger("anchorY");
        int anchorZ = nbt.getInteger("anchorZ");
        int x1 = nbt.getInteger("x1");
        int y1 = nbt.getInteger("y1");
        int z1 = nbt.getInteger("z1");
        int x2 = nbt.getInteger("x2");
        int y2 = nbt.getInteger("y2");
        int z2 = nbt.getInteger("z2");

        BlockPos anchorPos = new BlockPos(anchorX, anchorY, anchorZ);
        IBlockState anchorState = world.getBlockState(anchorPos);
        ForgeDirection dir = ForgeDirection.NORTH;
        if (anchorState.getBlock() == ModBlocks.cm_anchor) {
            dir = ForgeDirection.getOrientation(anchorState.getValue(BlockCMAnchor.FACING));
        }

        int minX = Math.min(x1, x2);
        int maxX = Math.max(x1, x2);
        int minY = Math.min(y1, y2);
        int maxY = Math.max(y1, y2);
        int minZ = Math.min(z1, z2);
        int maxZ = Math.max(z1, z2);

        if (config.getParentFile() != null && !config.getParentFile().exists()) {
            config.getParentFile().mkdirs();
        }

        try (JsonWriter writer = new JsonWriter(new FileWriter(config))) {
            writer.setIndent("  ");
            writer.beginObject();
            writer.name("components").beginArray();

            for (int x = minX; x <= maxX; x++) {
                for (int y = minY; y <= maxY; y++) {
                    for (int z = minZ; z <= maxZ; z++) {
                        if (x == anchorX && y == anchorY && z == anchorZ) continue;

                        BlockPos p = new BlockPos(x, y, z);
                        IBlockState state = world.getBlockState(p);
                        Block block = state.getBlock();
                        if (block == Blocks.AIR) continue;

                        int compY = y - anchorY;
                        int compX = 0;
                        int compZ = 0;

                        if (dir == ForgeDirection.SOUTH) {
                            compX = anchorX - x;
                            compZ = anchorZ - z;
                        } else if (dir == ForgeDirection.NORTH) {
                            compX = x - anchorX;
                            compZ = z - anchorZ;
                        } else if (dir == ForgeDirection.WEST) {
                            compZ = x - anchorX;
                            compX = anchorZ - z;
                        } else if (dir == ForgeDirection.EAST) {
                            compZ = anchorX - x;
                            compX = z - anchorZ;
                        }

                        ResourceLocation regName = block.getRegistryName();
                        if (regName == null) continue;
                        int meta = block.getMetaFromState(state);

                        writer.beginObject().setIndent("");
                        writer.name("block").value(regName.toString());
                        writer.name("x").value(compX);
                        writer.name("y").value(compY);
                        writer.name("z").value(compZ);
                        writer.name("metas").beginArray().value(meta).endArray();
                        writer.endObject().setIndent("  ");
                    }
                }
            }

            writer.endArray();
            writer.endObject();
        } catch (IOException e) {
            if (MainRegistry.logger != null) {
                MainRegistry.logger.error("Failed to write custom machine structure output to {}", config, e);
            }
        }
    }

    @Override
    public EnumActionResult onItemUse(EntityPlayer player, World worldIn, BlockPos pos, EnumHand hand, EnumFacing facing, float hitX, float hitY, float hitZ) {
        ItemStack stack = player.getHeldItem(hand);
        Block b = worldIn.getBlockState(pos).getBlock();

        if (b == ModBlocks.cm_anchor) {
            setAnchor(stack, pos);
            return EnumActionResult.SUCCESS;
        }

        if (getAnchor(stack) == null) {
            return EnumActionResult.PASS;
        }

        NBTTagCompound nbt = stack.getTagCompound();
        if (!nbt.hasKey("x1")) {
            nbt.setInteger("x1", pos.getX());
            nbt.setInteger("y1", pos.getY());
            nbt.setInteger("z1", pos.getZ());
        } else if (!nbt.hasKey("x2")) {
            nbt.setInteger("x2", pos.getX());
            nbt.setInteger("y2", pos.getY());
            nbt.setInteger("z2", pos.getZ());
        } else {
            if (!worldIn.isRemote) {
                File out = getOutputFile();
                writeToFile(out, stack, worldIn);
                player.sendMessage(new TextComponentString(TextFormatting.GREEN + "Wrote custom machine structure to " + out.getName()));
            }
            nbt.removeTag("x1");
            nbt.removeTag("y1");
            nbt.removeTag("z1");
            nbt.removeTag("x2");
            nbt.removeTag("y2");
            nbt.removeTag("z2");
        }
        return EnumActionResult.SUCCESS;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void addInformation(ItemStack stack, @Nullable World worldIn, List<String> tooltip, ITooltipFlag flagIn) {
        super.addInformation(stack, worldIn, tooltip, flagIn);
        tooltip.add(TextFormatting.YELLOW + "Click Custom Machine Structure Positioning Anchor to");
        tooltip.add(TextFormatting.YELLOW + "Confirm the location of the custom machine core block.");
        tooltip.add(TextFormatting.YELLOW + "Output all blocks between Position1 and Position2 with");
        tooltip.add(TextFormatting.YELLOW + "metadata to \"CMstructureOutput.txt\" in hbmConfig.");
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void printHook(RenderGameOverlayEvent.Pre event, World world, BlockPos pos) {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.player == null) return;
        ItemStack stack = mc.player.getHeldItemMainhand();
        if (stack.isEmpty() || stack.getItem() != this) return;

        List<String> text = new ArrayList<>();
        BlockPos anchor = getAnchor(stack);

        if (anchor == null) {
            text.add(TextFormatting.RED + "No Anchor");
        } else {
            NBTTagCompound nbt = stack.getTagCompound();
            text.add(TextFormatting.GOLD + "Anchor: " + anchor.getX() + " / " + anchor.getY() + " / " + anchor.getZ());
            if (nbt != null && nbt.hasKey("x1")) {
                text.add(TextFormatting.YELLOW + "Position1: " + nbt.getInteger("x1") + " / " + nbt.getInteger("y1") + " / " + nbt.getInteger("z1"));
            }
            if (nbt != null && nbt.hasKey("x2")) {
                text.add(TextFormatting.YELLOW + "Position2: " + nbt.getInteger("x2") + " / " + nbt.getInteger("y2") + " / " + nbt.getInteger("z2"));
            }
        }

        ILookOverlay.printGeneric(event, this.getItemStackDisplayName(stack), 0xffff00, 0x404000, text);
    }
}
