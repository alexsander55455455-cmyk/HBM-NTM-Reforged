package com.hbm.packet.toserver;
import com.hbm.interfaces.IControlReceiver;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.fml.common.DummyModContainer;
import net.minecraftforge.fml.common.Loader;
import net.minecraftforge.fml.common.ModMetadata;
import net.minecraftforge.fml.common.eventhandler.Event;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledOnJre;
import org.junit.jupiter.api.condition.JRE;
import static org.junit.jupiter.api.Assertions.*;
@EnabledOnJre(JRE.JAVA_8)
class NbtControlPermissionTest {
 static final BlockPos POSITION=new BlockPos(2,64,3);
 @BeforeAll static void bootstrap() throws Exception {java.lang.reflect.Method method=Class.forName("com.hbm.inventory.AutoCrystallizerOreDictionaryTest").getDeclaredMethod("bootstrap");method.setAccessible(true);method.invoke(null);}
 static class Receiver implements IControlReceiver {
  boolean allowed=true; int playerCalls,legacyCalls;
  @Override public boolean hasPermission(EntityPlayer p){return allowed;}
  @Override public void receiveControl(EntityPlayerMP p,NBTTagCompound data){playerCalls++;}
  @Override public void receiveControl(NBTTagCompound data){legacyCalls++;}
 }
 public static class Guard {
  final boolean cancel,deny;int calls;
  Guard(boolean cancel,boolean deny){this.cancel=cancel;this.deny=deny;}
  @SubscribeEvent public void interaction(PlayerInteractEvent.RightClickBlock e){if(e.getPos().equals(POSITION)){calls++;if(cancel)e.setCanceled(true);if(deny)e.setUseBlock(Event.Result.DENY);}}
 }
 static EntityPlayerMP player()throws Exception{Class<?> u=Class.forName("sun.misc.Unsafe");java.lang.reflect.Field field=u.getDeclaredField("theUnsafe");field.setAccessible(true);return (EntityPlayerMP)u.getMethod("allocateInstance",Class.class).invoke(field.get(null),EntityPlayerMP.class);}
 void check(boolean permission,boolean cancel,boolean deny,int expected,int hooks)throws Exception{
  Receiver r=new Receiver();r.allowed=permission;Guard guard=new Guard(cancel,deny);
  Loader.instance().setActiveModContainer(new DummyModContainer(new ModMetadata()));
  MinecraftForge.EVENT_BUS.register(guard);
  try{NBTControlPacket.Handler.dispatchControl(player(),POSITION,r,new NBTTagCompound());assertEquals(expected,r.playerCalls);assertEquals(expected,r.legacyCalls);assertEquals(hooks,guard.calls);}
  finally{MinecraftForge.EVENT_BUS.unregister(guard);Loader.instance().setActiveModContainer(null);}
 }
 @Test void existingTilePermissionRemainsMandatory()throws Exception{check(false,false,false,0,0);}
 @Test void normalInteractionInvokesBothExistingCallbacks()throws Exception{check(true,false,false,1,1);}
 @Test void cancelledForgeInteractionCannotModifyTile()throws Exception{check(true,true,false,0,1);}
 @Test void deniedBlockUseCannotModifyTile()throws Exception{check(true,false,true,0,1);}
}