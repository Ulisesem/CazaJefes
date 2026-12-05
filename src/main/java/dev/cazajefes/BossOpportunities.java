package dev.cazajefes;
import java.util.*;
import org.bukkit.*;
import org.bukkit.entity.*;
import org.bukkit.event.*;
import org.bukkit.event.entity.*;
import org.bukkit.persistence.PersistentDataType;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;

/** Short, cooldown-protected punish windows; never changes maximum health or resets phases. */
final class BossOpportunities implements Listener {
 private static final class Cast {final UUID target;final String attack;final OpportunityRules rules;final OpportunityRules.Family family;final boolean special;final long started;boolean struck;double radius;int hits,hidden;long released;Cast(UUID target,String attack,OpportunityRules rules,OpportunityRules.Family family,boolean special,long tick){this.target=target;this.attack=attack;this.rules=rules;this.family=family;this.special=special;this.started=tick;}}
 private record Window(long until,long ready,OpportunityRules rules){}
 private record Hits(int count,long until){}
 private final Map<UUID,Cast> casts=new HashMap<>();private final Map<UUID,Window> windows=new HashMap<>();private final Map<UUID,Hits> recent=new HashMap<>();
 private final CazaJefesPlugin plugin;private final org.bukkit.scheduler.BukkitTask timer;
 BossOpportunities(CazaJefesPlugin plugin){this.plugin=plugin;timer=Bukkit.getScheduler().runTaskTimer(plugin,this::tick,5,5);}
 private long now(){return Bukkit.getCurrentTick();}
 private OpportunityRules rules(LivingEntity boss){String id=boss.getPersistentDataContainer().get(new NamespacedKey("cazajefes","boss_type"),PersistentDataType.STRING);var definition=BossCatalog.get(id);return OpportunityRules.read(definition==null?new com.google.gson.JsonObject():BossTuning.section(definition,"opportunities"));}
 @EventHandler public void attack(dev.cazajefes.api.event.BossAttackEvent event){
  Entity entity=Bukkit.getEntity(event.boss());if(!(entity instanceof LivingEntity boss)||!BossIntegrity.boss(boss)||boss.isDead())return;var r=rules(boss);if(!r.enabled())return;
  if(event.stage()==dev.cazajefes.api.event.BossAttackEvent.Stage.CHARGE&&event.target()!=null){boolean special=plugin.customEncounter.special(boss,event.attack());Cast charge=new Cast(event.target(),event.attack(),r,OpportunityRules.family(boss.getType()),special,now());charge.radius=Math.max(r.dodgeRadius(),plugin.customEncounter.attackRadius(boss,event.attack(),r.dodgeRadius()));casts.put(boss.getUniqueId(),charge);return;}
  Cast cast=casts.get(boss.getUniqueId());if(cast==null||!cast.attack.equals(event.attack()))return;
  if(event.stage()==dev.cazajefes.api.event.BossAttackEvent.Stage.RELEASE)cast.released=now();
  if(event.stage()==dev.cazajefes.api.event.BossAttackEvent.Stage.IMPACT){Player target=Bukkit.getPlayer(cast.target);Location center=event.location();Bukkit.getScheduler().runTask(plugin,()->{if(casts.get(boss.getUniqueId())!=cast)return;if(cast.special&&!cast.struck&&cast.family!=OpportunityRules.Family.MAGE&&cast.family!=OpportunityRules.Family.RANGED&&eligible(boss,target)&&target.getBoundingBox().getCenter().distanceSquared(center.toVector())>Math.pow(cast.radius+target.getWidth(),2))open(boss,"ESQUIVA PERFECTA");casts.remove(boss.getUniqueId(),cast);});}
 }
 private Player player(Entity entity){return entity instanceof Player p?p:entity instanceof Projectile shot&&shot.getShooter() instanceof Player p?p:null;}
 @EventHandler(priority=EventPriority.HIGH,ignoreCancelled=true) public void damage(EntityDamageByEntityEvent event){if(!(event.getEntity() instanceof LivingEntity boss)||RareBossEffects.secondary()||player(event.getDamager())==null)return;Window window=windows.get(boss.getUniqueId());if(window!=null&&window.until()>now())SafeDamage.scale(event,1+window.rules().bonus());}
 @EventHandler(priority=EventPriority.MONITOR,ignoreCancelled=true) public void accepted(EntityDamageByEntityEvent event){
  Entity attacker=event.getDamager() instanceof Projectile shot&&shot.getShooter() instanceof Entity owner?owner:event.getDamager();Cast outgoing=casts.get(attacker.getUniqueId());if(outgoing!=null&&event.getEntity().getUniqueId().equals(outgoing.target)&&event.getFinalDamage()>0)outgoing.struck=true;
  if(RareBossEffects.secondary()||!(event.getEntity() instanceof LivingEntity boss)||!BossIntegrity.boss(boss)||player(event.getDamager())==null||event.getFinalDamage()<=0)return;
  Hits prior=recent.get(boss.getUniqueId());recent.put(boss.getUniqueId(),new Hits(prior!=null&&prior.until()>now()?prior.count()+1:1,now()+40));
  Cast cast=casts.get(boss.getUniqueId());if(cast!=null&&cast.special&&cast.family==OpportunityRules.Family.MAGE&&cast.released==0&&++cast.hits>=cast.rules.interruptHits())open(boss,"CONCENTRACIÓN ROTA");
 }
 @EventHandler(priority=EventPriority.HIGH,ignoreCancelled=true) public void healing(EntityRegainHealthEvent event){if(!(event.getEntity() instanceof LivingEntity boss)||!BossIntegrity.boss(boss)||OpportunityRules.family(boss.getType())!=OpportunityRules.Family.MAGE)return;Hits hit=recent.get(boss.getUniqueId());if(hit!=null&&hit.until()>now()&&hit.count()>=rules(boss).interruptHits()&&open(boss,"CURA INTERRUMPIDA"))event.setCancelled(true);}
 boolean open(LivingEntity boss,String reason){
  if(!boss.isValid()||boss.isDead()||boss.isInvulnerable())return false;OpportunityRules r=rules(boss);Window prior=windows.get(boss.getUniqueId());if(!r.enabled()||prior!=null&&prior.ready()>now())return false;
  windows.put(boss.getUniqueId(),new Window(now()+r.windowTicks(),now()+r.cooldownTicks(),r));casts.remove(boss.getUniqueId());recent.remove(boss.getUniqueId());plugin.customEncounter.interrupt(boss,r.stunTicks());
  for(Player player:boss.getWorld().getNearbyPlayers(boss.getLocation(),32))if(eligible(boss,player)){BossWarnings.send(player,Component.text(reason+" · VULNERABLE +"+Math.round(r.bonus()*100)+"% · "+String.format(Locale.ROOT,"%.1f",r.windowTicks()/20.0)+" s",NamedTextColor.GREEN));player.playSound(boss.getLocation(),Sound.BLOCK_AMETHYST_BLOCK_BREAK,.65f,1.25f);}return true;
 }
 private boolean eligible(LivingEntity boss,Player target){return target!=null&&CombatGuard.eligible(target)&&target.getWorld().equals(boss.getWorld())&&target.getLocation().distanceSquared(boss.getLocation())<=3600&&ArenaBoundary.allows(boss,target.getLocation());}
 @EventHandler public void death(EntityDeathEvent event){UUID id=event.getEntity().getUniqueId();casts.remove(id);windows.remove(id);recent.remove(id);}
 private void tick(){long tick=now();
  for(var entry:List.copyOf(casts.entrySet())){Entity entity=Bukkit.getEntity(entry.getKey());Cast cast=entry.getValue();Player target=Bukkit.getPlayer(cast.target);if(!(entity instanceof LivingEntity boss)||!eligible(boss,target)||tick-cast.started>240){casts.remove(entry.getKey());continue;}
   if(cast.special&&cast.family==OpportunityRules.Family.RANGED&&cast.released==0){cast.hidden=boss.hasLineOfSight(target)?0:cast.hidden+5;if(cast.hidden>=cast.rules.coverTicks())open(boss,"LÍNEA DE TIRO ROTA");}
   else if(!cast.special&&cast.released>0&&tick-cast.released>=5){if(!cast.struck&&(cast.family==OpportunityRules.Family.MELEE||cast.family==OpportunityRules.Family.AQUATIC||cast.family==OpportunityRules.Family.FLYING)&&boss.getLocation().distanceSquared(target.getLocation())>cast.rules.dodgeRadius()*cast.rules.dodgeRadius())open(boss,cast.family==OpportunityRules.Family.AQUATIC?"CORRIENTE ESQUIVADA":cast.family==OpportunityRules.Family.FLYING?"PICADO ESQUIVADO":"GOLPE ESQUIVADO");casts.remove(entry.getKey());}
  }
  for(var entry:List.copyOf(windows.entrySet())){Entity entity=Bukkit.getEntity(entry.getKey());Window window=entry.getValue();if(!(entity instanceof LivingEntity boss)||boss.isDead()||window.ready()<tick){windows.remove(entry.getKey());continue;}if(window.until()>tick){var viewers=boss.getWorld().getNearbyPlayers(boss.getLocation(),32).stream().filter(player->eligible(boss,player)).toList();if(viewers.isEmpty())continue;double radius=Math.clamp(boss.getWidth()*.7,.7,2.5);for(int point=0;point<8;point++){double angle=point*Math.PI/4+tick*.07;for(Player viewer:viewers)CosmeticFX.to(viewer,Particle.DUST,boss.getLocation().add(Math.cos(angle)*radius,.15,Math.sin(angle)*radius),1,0,0,0,0,new Particle.DustOptions(Color.fromRGB(115,255,195),.55f));}}}
  recent.values().removeIf(hit->hit.until()<tick);
 }
 void stop(){timer.cancel();casts.clear();windows.clear();recent.clear();}
}
