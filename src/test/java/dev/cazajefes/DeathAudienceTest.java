package dev.cazajefes;
import java.lang.reflect.Proxy;import java.util.*;import org.bukkit.*;import org.bukkit.entity.*;import org.junit.Test;import static org.junit.Assert.*;
public class DeathAudienceTest {
 @Test public void deathCoreReaches128ObserversDespiteAnExhaustedGlobalAuraBudget(){
  final World[] world={null};List<Player> viewers=new ArrayList<>();int[] received=new int[128];
  world[0]=(World)Proxy.newProxyInstance(getClass().getClassLoader(),new Class[]{World.class},(o,m,a)->{if(m.getName().equals("getNearbyPlayers"))return viewers;if(m.getName().equals("equals"))return o==a[0];if(m.getName().equals("hashCode"))return System.identityHashCode(o);return null;});
  for(int n=0;n<128;n++){int index=n;UUID id=UUID.randomUUID();viewers.add((Player)Proxy.newProxyInstance(getClass().getClassLoader(),new Class[]{Player.class},(o,m,a)->switch(m.getName()){case "getUniqueId"->id;case "getWorld"->world[0];case "getLocation"->new Location(world[0],index==0?3:50,0,0);case "spawnParticle"->{received[index]++;yield null;}case "getGameMode"->index%2==0?GameMode.SURVIVAL:GameMode.SPECTATOR;case "equals"->o==a[0];case "hashCode"->System.identityHashCode(o);default->null;}));}
  try{CosmeticFX.clear();long now=System.currentTimeMillis();assertTrue(CosmeticFX.allow(viewers.get(0).getUniqueId(),320,now));for(int i=0;i<8;i++)assertTrue(CosmeticFX.allow(UUID.randomUUID(),320,now));assertTrue(CosmeticFX.allow(UUID.randomUUID(),192,now));assertFalse(CosmeticFX.allow(viewers.get(0).getUniqueId(),1,now));DeathAudience.emit(new Location(world[0],0,0,0),64,Particle.EXPLOSION_EMITTER,new Location(world[0],0,15,0),1,0,0,0,0,null);for(int count:received)assertEquals(1,count);assertEquals(128,Arrays.stream(received).sum());}finally{DeathAudience.clear();CosmeticFX.clear();}
 }
}
