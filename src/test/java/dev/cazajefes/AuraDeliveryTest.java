package dev.cazajefes;
import java.lang.reflect.Proxy;import java.util.*;import org.bukkit.*;import org.bukkit.entity.Player;import org.junit.Test;import static org.junit.Assert.*;
public class AuraDeliveryTest {
 Player viewer(int[] received,int index){UUID id=UUID.randomUUID();return (Player)Proxy.newProxyInstance(getClass().getClassLoader(),new Class[]{Player.class},(o,m,a)->switch(m.getName()){case "getUniqueId"->id;case "spawnParticle"->{received[index]++;yield null;}default->null;});}
 CombatVisuals.Ambient frame(){var tint=new Particle.DustTransition(Color.PURPLE,Color.BLACK,.8f);return new CombatVisuals.Ambient(List.of(new CombatVisuals.AuraDot(new Location(null,1,2,3),tint)),List.of(),new Location(null,0,0,0),null,null);}
 @Test public void all256ViewersReceiveTheSameAuraWithoutAGlobalFrameCap(){int[] received=new int[256];var delivery=new AuraDelivery();var geometry=frame();for(int i=0;i<received.length;i++)assertTrue(delivery.send(viewer(received,i),geometry,16,1000,160));for(int count:received)assertEquals(1,count);}
 @Test public void oneExhaustedViewerDoesNotBlockTheNextViewer(){int[] received=new int[2];var delivery=new AuraDelivery();var first=viewer(received,0);assertTrue(delivery.send(first,frame(),160,1000,160));assertFalse(delivery.send(first,frame(),1,1000,160));assertTrue(delivery.send(viewer(received,1),frame(),160,1000,160));assertArrayEquals(new int[]{1,1},received);}
}
