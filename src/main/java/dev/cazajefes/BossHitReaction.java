package dev.cazajefes;
import java.util.*;
import org.bukkit.*;
import org.bukkit.entity.*;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.event.*;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.util.Vector;
/** Physical feedback for accepted hits. Damage and invulnerability rules remain authoritative. */
final class BossHitReaction implements Listener {
 private record Reaction(UUID boss,Vector force,int ticks){}
 private final CazaJefesPlugin plugin;private final Map<UUID,Reaction> pending=new HashMap<>();private final org.bukkit.scheduler.BukkitTask timer;
 BossHitReaction(CazaJefesPlugin plugin){this.plugin=plugin;timer=Bukkit.getScheduler().runTaskTimer(plugin,this::tick,1,1);}
 @EventHandler(priority=EventPriority.MONITOR,ignoreCancelled=true)public void hit(EntityDamageByEntityEvent event){
  if(RareBossEffects.secondary()||event.getFinalDamage()<=0||!(event.getEntity() instanceof LivingEntity boss)||!BossIntegrity.boss(boss)||boss.isDead()||boss.isInvulnerable()||event.getFinalDamage()>=boss.getHealth())return;
  Player player=event.getDamager() instanceof Player p?p:event.getDamager() instanceof Projectile shot&&shot.getShooter() instanceof Player p?p:null;if(player==null||!plugin.guard.canAttackBoss(player))return;
  var definition=BossCatalog.get(boss.getPersistentDataContainer().get(new NamespacedKey("cazajefes","boss_type"),PersistentDataType.STRING));RecoilSettings settings=RecoilSettings.read(definition==null?new com.google.gson.JsonObject():BossTuning.section(definition,"hitReaction"));if(!settings.enabled())return;
  Vector away=boss.getLocation().toVector().subtract(player.getLocation().toVector()).setY(0);if(away.lengthSquared()<.001)away=player.getLocation().getDirection().setY(0);if(away.lengthSquared()<.001)return;
  int enchant=event.getDamager() instanceof AbstractArrow arrow?arrow.getKnockbackStrength():event.getDamager() instanceof Player?player.getInventory().getItemInMainHand().getEnchantmentLevel(Enchantment.KNOCKBACK):0;
  pending.put(boss.getUniqueId(),new Reaction(boss.getUniqueId(),away.normalize().multiply(settings.force(event.getFinalDamage(),enchant,player.isSprinting())).setY(settings.vertical()),settings.recovery()));
 }
 private void tick(){for(var reaction:List.copyOf(pending.values())){Entity entity=Bukkit.getEntity(reaction.boss());if(entity instanceof LivingEntity boss&&boss.isValid()&&!boss.isDead()&&!boss.isInvulnerable()){if(!plugin.customEncounter.recoil(boss,reaction.force(),reaction.ticks()))boss.setVelocity(reaction.force());CosmeticFX.emit(Particle.CRIT,boss.getLocation().add(0,boss.getHeight()*.55,0),4,.2,.3,.2,.01);}}pending.clear();}
 void stop(){timer.cancel();pending.clear();}
}
