package dev.cazajefes;
import dev.cazajefes.integration.PacketBridge;
import org.bukkit.*;
import org.bukkit.entity.Player;
/** No spectator-count cap: 100+ nearby viewers have independent cinematic budgets. */
final class DeathAudience {
 private static final AuraBudget budget=new AuraBudget();
 static double radius(BossCatalog.Definition boss){return BossTuning.number(BossTuning.section(boss,"deathVisuals"),"audienceRadius",64,32,80);}
 static <T> void emit(Location origin,double radius,Particle type,Location at,int count,double x,double y,double z,double speed,T data){for(Player viewer:origin.getWorld().getNearbyPlayers(origin,radius)){if(budget.spend(viewer.getUniqueId(),1,System.currentTimeMillis(),192))PacketBridge.particle(viewer,type,at,count,x,y,z,speed,data);}}
 static void sound(Location origin,double radius,Sound sound,float pitch){for(Player player:origin.getWorld().getNearbyPlayers(origin,radius))player.playSound(origin,sound,(float)Math.max(1,radius/16),pitch);}
 static void core(Location origin,Location at,double radius,BossStyle style){emit(origin,radius,Particle.DUST_COLOR_TRANSITION,at,8,.55,.65,.55,.02,new Particle.DustTransition(style.primary,style.accent,.8f));}
 static void forget(java.util.UUID player){budget.remove(player);}
 static void clear(){budget.clear();}
}
