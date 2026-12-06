package dev.cazajefes;
import org.bukkit.Material;
import org.bukkit.entity.*;
import org.bukkit.inventory.ItemStack;
import org.bukkit.enchantments.Enchantment;
/** Explicit weapons and aggression for summoned illagers, independent of natural spawn equipment. */
final class RaiderMinions {
 static Material weapon(org.bukkit.entity.EntityType type,int tier){return switch(type){case VINDICATOR->tier>=3?Material.DIAMOND_AXE:Material.IRON_AXE;case PILLAGER->Material.CROSSBOW;case ILLUSIONER->Material.BOW;default->null;};}
 static void equip(LivingEntity entity,int tier){Material expected=weapon(entity.getType(),tier);if(expected==null||entity.getEquipment()==null)return;
  var equipment=entity.getEquipment();if(equipment.getItemInMainHand().getType()!=expected){var item=new ItemStack(expected);item.addUnsafeEnchantment(Enchantment.UNBREAKING,3);if(expected.name().endsWith("_AXE"))item.addUnsafeEnchantment(Enchantment.SHARPNESS,Math.min(5,2+tier));equipment.setItemInMainHand(item,true);}
  equipment.setItemInMainHandDropChance(0);entity.setCanPickupItems(false);
  if(entity instanceof Mob mob){mob.setAI(true);mob.setAware(true);}
 }
 static void focus(Mob mob,LivingEntity target){
  if(!(mob instanceof Raider raider))return;
  raider.setCelebrating(false);raider.setCanJoinRaid(false);raider.setPatrolLeader(false);raider.setPatrolTarget(null);
  mob.setAware(true);mob.setTarget(target);mob.setAggressive(target!=null);
  if(target!=null){var facing=target.getEyeLocation().toVector().subtract(mob.getEyeLocation().toVector());if(facing.lengthSquared()>.001){var at=mob.getLocation().setDirection(facing);mob.setRotation(at.getYaw(),at.getPitch());}}
 }
}
