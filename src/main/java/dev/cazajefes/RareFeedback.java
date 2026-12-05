package dev.cazajefes;
import org.bukkit.Bukkit;
import org.bukkit.entity.*;
/** One observation per successful proc; consumers never change combat or roll chances. */
final class RareFeedback {
 static void publish(Player owner,LivingEntity target,String id,int level,boolean defensive){
  var definition=RareDefinitions.get(id);int cooldown=RareBalance.cooldown(id,definition==null?0:definition.baseCooldown());
  publish(owner,target,id,level,defensive,cooldown);
 }
 static void publish(Player owner,LivingEntity target,String id,int level,boolean defensive,int cooldown){
  if(owner==null||target==null)return;
  Bukkit.getPluginManager().callEvent(new dev.cazajefes.api.event.RareProcEvent(owner.getUniqueId(),target.getUniqueId(),id,level,cooldown,defensive));
 }
}
