package dev.cazajefes;

import java.util.*;
import org.bukkit.*;
import org.bukkit.entity.*;
import org.bukkit.potion.*;
import org.bukkit.util.Vector;

/** Bridges accepted rare procs to the custom boss engine; no extra per-hit tasks. */
final class RareBossEffects {
 private enum Kind { POISON, BLEED, BURN }
 private record Dot(UUID owner,int amplifier,int end){}
 private final Map<UUID,Map<Kind,Dot>> dots=new HashMap<>();
 private final CazaJefesPlugin plugin;
 private final org.bukkit.scheduler.BukkitTask ticker;
 private record DamageContext(UUID owner,UUID target,boolean poison){}
 private static boolean applying;
 private static DamageContext damageContext;
 RareBossEffects(CazaJefesPlugin plugin){this.plugin=plugin;ticker=Bukkit.getScheduler().runTaskTimer(plugin,this::tick,20,20);}
 static boolean supports(Entity entity){return BossIntegrity.boss(entity)||CombatLab.dummy(entity);}
 static boolean applying(){return applying;}
 static boolean secondary(){return damageContext!=null;}
 static boolean dotFrom(Entity owner,Entity target){return damageContext!=null&&damageContext.owner().equals(owner.getUniqueId())&&damageContext.target().equals(target.getUniqueId());}
 static boolean nonlethal(Entity target){return damageContext!=null&&damageContext.poison()&&damageContext.target().equals(target.getUniqueId());}
 boolean potion(Player owner,LivingEntity target,PotionEffectType type,int ticks,int amplifier){
  if(!RareTargets.allowed(owner,target))return false;
  if(!supports(target)){boolean changed=target.addPotionEffect(new PotionEffect(type,ticks,amplifier));if(changed)BossEffects.disown(target,type);return changed;}
  if(!RareBalance.bossEnabled()||!valid(target))return false;
  // Undead and several other vanilla species ignore Poison. Boss DOT is simulated
  // once per second, attributed to the real attacker, and still fires damage events.
  if(type==PotionEffectType.POISON||type==PotionEffectType.WITHER){
   if(dots.size()>=512&&!dots.containsKey(target.getUniqueId()))return false;
   var effects=dots.computeIfAbsent(target.getUniqueId(),id->new HashMap<>());
   Kind kind=type==PotionEffectType.POISON?Kind.POISON:Kind.BLEED;var prior=effects.get(kind);int end=Bukkit.getCurrentTick()+ticks;
   if(prior==null||amplifier>=prior.amplifier())effects.put(kind,new Dot(owner.getUniqueId(),amplifier,end));
   return true;
  }
  boolean previous=applying;applying=true;
  try{return target.addPotionEffect(new PotionEffect(type,ticks,amplifier));}finally{applying=previous;}
 }
 boolean poisoned(LivingEntity target){var effects=dots.get(target.getUniqueId());return effects!=null&&effects.get(Kind.POISON)!=null&&effects.get(Kind.POISON).end()>Bukkit.getCurrentTick();}
 boolean burning(LivingEntity target){var effects=dots.get(target.getUniqueId());return effects!=null&&effects.get(Kind.BURN)!=null&&effects.get(Kind.BURN).end()>Bukkit.getCurrentTick();}
 boolean burn(Player owner,LivingEntity target,int ticks,int amplifier){
  if(!RareTargets.allowed(owner,target)||owner.getUniqueId().equals(target.getUniqueId()))return false;
  if(!supports(target)){
   var burn=new org.bukkit.event.entity.EntityCombustByEntityEvent(owner,target,ticks/20f);
   if(!burn.callEvent()||!valid(target)||!RareTargets.allowed(owner,target))return false;
   target.setFireTicks(Math.max(target.getFireTicks(),Math.max(0,(int)(burn.getDuration()*20))));return true;
  }
  if(!RareBalance.bossEnabled()||!valid(target)||dots.size()>=512&&!dots.containsKey(target.getUniqueId()))return false;
  dots.computeIfAbsent(target.getUniqueId(),id->new HashMap<>()).put(Kind.BURN,new Dot(owner.getUniqueId(),amplifier,Bukkit.getCurrentTick()+ticks));return true;
 }
 void push(LivingEntity target,Vector force){
  if(supports(target)){
   if(!RareBalance.bossEnabled()||!valid(target))return;
   if(plugin.customEncounter.push(target,force.clone().multiply(RareBalance.bossNumber("knockbackMultiplier",.75,0,2))))return;
  }
  target.setVelocity(force);
 }
 static double outgoing(LivingEntity boss){var weakness=boss.getPotionEffect(PotionEffectType.WEAKNESS);return RareBossRules.outgoing(weakness==null?0:weakness.getAmplifier()+1,boss.hasPotionEffect(PotionEffectType.BLINDNESS));}
 private boolean valid(LivingEntity target){return target.isValid()&&!target.isDead()&&!target.isInvulnerable();}
 private void tick(){
  int now=Bukkit.getCurrentTick();
  for(var entry:List.copyOf(dots.entrySet())){
   Entity entity=Bukkit.getEntity(entry.getKey());
   if(!(entity instanceof LivingEntity target)||!target.isValid()||target.isDead()){dots.remove(entry.getKey());continue;}
   for(var power:List.copyOf(entry.getValue().entrySet())){
    Dot dot=power.getValue();Player owner=Bukkit.getPlayer(dot.owner());
    if(now>=dot.end()||owner==null||!owner.isOnline()||owner.isDead()||!owner.getWorld().equals(target.getWorld())||!RareBalance.bossEnabled()){
     entry.getValue().remove(power.getKey());continue;
    }
    if(target.isInvulnerable())continue;
    double damage=RareBossRules.dot(dot.amplifier());
    if(power.getKey()==Kind.POISON)damage=Math.min(damage,Math.max(0,target.getHealth()-1));
    if(damage<=0)continue;
    DamageContext previous=damageContext;damageContext=new DamageContext(owner.getUniqueId(),target.getUniqueId(),power.getKey()==Kind.POISON);
    try{target.damage(damage,owner);}finally{damageContext=previous;}
    CosmeticFX.emit(power.getKey()==Kind.POISON?Particle.SPORE_BLOSSOM_AIR:Particle.DAMAGE_INDICATOR,target.getLocation().add(0,target.getHeight()*.5,0),3,.2,.3,.2,0);
   }
   if(entry.getValue().isEmpty())dots.remove(entry.getKey());
  }
 }
 void stop(){ticker.cancel();dots.clear();applying=false;damageContext=null;}
}
