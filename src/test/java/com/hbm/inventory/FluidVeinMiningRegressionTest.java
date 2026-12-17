package com.hbm.inventory;
import com.hbm.blocks.ModBlocks;
import com.hbm.handler.ability.IToolAreaAbility;
import com.hbm.inventory.fluid.FluidType;
import com.hbm.inventory.fluid.Fluids;
import com.hbm.render.misc.EnumSymbol;
import com.hbm.items.tool.ItemToolAbility;
import com.hbm.tileentity.network.TileEntityPipeBaseNT;
import com.mojang.authlib.GameProfile;
import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.profiler.Profiler;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.WorldProviderSurface;
import net.minecraft.world.chunk.IChunkProvider;
import net.minecraft.world.storage.SaveHandlerMP;
import net.minecraft.world.storage.WorldInfo;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledOnJre;
import org.junit.jupiter.api.condition.JRE;
import java.lang.reflect.Proxy;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
@EnabledOnJre(JRE.JAVA_8)
class FluidVeinMiningRegressionTest {
 static final BlockPos ROOT=new BlockPos(0,64,0), ADJ=ROOT.east();
 static class TestWorld extends World {
  Map<BlockPos,IBlockState> states=new HashMap<>();
  Map<BlockPos,TileEntity> tiles=new HashMap<>();
  TestWorld(){super(new SaveHandlerMP(),new WorldInfo(new NBTTagCompound()),new WorldProviderSurface(),new Profiler(),false);chunkProvider=createChunkProvider();}
  @Override protected IChunkProvider createChunkProvider(){return (IChunkProvider)Proxy.newProxyInstance(IChunkProvider.class.getClassLoader(),new Class<?>[]{IChunkProvider.class},(p,m,a)->m.getReturnType()==boolean.class?true:null);}
  @Override protected boolean isChunkLoaded(int x,int z,boolean allowEmpty){return true;}
  @Override public IBlockState getBlockState(BlockPos pos){return states.getOrDefault(pos,Blocks.AIR.getDefaultState());}
  @Override public TileEntity getTileEntity(BlockPos pos){return tiles.get(pos);}
  void place(BlockPos pos,Block block,FluidType type){states.put(pos,block.getDefaultState());if(type!=null)tiles.put(pos,new Pipe(type));}
 }
 static class Pipe extends TileEntityPipeBaseNT {Pipe(FluidType fluid){this.type=fluid;}}
 static class Player extends EntityPlayer {
  Player(World w){super(w,new GameProfile(UUID.randomUUID(),"test"));}
  @Override public ItemStack getHeldItemMainhand(){return new ItemStack(Items.IRON_PICKAXE);}
  @Override public boolean isSpectator(){return false;}
  @Override public boolean isCreative(){return false;}
 }
 static class Tool extends ItemToolAbility {
  Set<BlockPos> broken=new HashSet<>();
  Tool(){super(1,1,1,Item.ToolMaterial.IRON,EnumToolType.PICKAXE,"test_fluid_vein");}
  @Override public void breakExtraBlock(World world,int x,int y,int z,EntityPlayer p,int rx,int ry,int rz){broken.add(new BlockPos(x,y,z));}
 }
 static Tool tool;
 @BeforeAll static void bootstrap() throws Exception{AutoCrystallizerOreDictionaryTest.bootstrap();if(Fluids.NONE==null)Fluids.NONE=new FluidType("NONE",0x888888,0,0,0,EnumSymbol.NONE); if(Fluids.WATER==null)Fluids.WATER=new FluidType("WATER",0x888888,0,0,0,EnumSymbol.NONE); if(Fluids.LAVA==null)Fluids.LAVA=new FluidType("LAVA",0x888888,0,0,0,EnumSymbol.NONE); assertNotSame(Fluids.WATER,Fluids.LAVA);tool=new Tool();}
 void check(Block first,FluidType a,Block second,FluidType b,boolean expected){
  Player player;try{Class<?> u=Class.forName("sun.misc.Unsafe");java.lang.reflect.Field field=u.getDeclaredField("theUnsafe");field.setAccessible(true);player=(Player)u.getMethod("allocateInstance",Class.class).invoke(field.get(null),Player.class);}catch(Exception e){throw new AssertionError(e);}
  TestWorld world=new TestWorld();world.place(ROOT,first,a);world.place(ADJ,second,b);tool.broken.clear();
  if(a!=null)assertSame(a,((Pipe)world.getTileEntity(ROOT)).getType()); if(b!=null)assertSame(b,((Pipe)world.getTileEntity(ADJ)).getType()); IToolAreaAbility.RECURSION.onDig(0,world,ROOT,player,tool);
  assertEquals(expected,tool.broken.contains(ADJ));
 }
 @Test void sameShapeAndFluidStillBreakTogether(){check(ModBlocks.fluid_duct_box,Fluids.WATER,ModBlocks.fluid_duct_box,Fluids.WATER,true);}
 @Test void sameShapeButDifferentFluidRemainsIntact(){check(ModBlocks.fluid_duct_box,Fluids.WATER,ModBlocks.fluid_duct_box,Fluids.LAVA,false);}
 @Test void sameFluidButDifferentShapeRemainsIntact(){check(ModBlocks.fluid_duct_box,Fluids.WATER,ModBlocks.fluid_duct_neo,Fluids.WATER,false);}
 @Test void ordinaryOreStillVeinMines(){check(Blocks.IRON_ORE,null,Blocks.IRON_ORE,null,true);}
}