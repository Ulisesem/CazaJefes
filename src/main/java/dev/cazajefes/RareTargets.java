package dev.cazajefes;
import org.bukkit.entity.*;
/** Shared recipients for offensive spells, armor retaliation and delayed activations. */
final class RareTargets {
 static LivingEntity attacker(Entity source){if(source instanceof Projectile shot&&shot.getShooter() instanceof LivingEntity shooter)return shooter;return source instanceof LivingEntity living?living:null;}
 static boolean allowed(Player owner,LivingEntity target){
  if(owner==null||target==null||!CombatGuard.eligible(owner)||!target.isValid()||target.isDead()||!owner.getWorld().equals(target.getWorld()))return false;
  if(owner.getUniqueId().equals(target.getUniqueId()))return true;
  return !(target instanceof Player player)||PvpRelations.enemy(owner,player);
 }
 static boolean charged(float cooldown){return RareBalance.playerFlag("legacyCombat",true)||cooldown>=.9f;}
}
