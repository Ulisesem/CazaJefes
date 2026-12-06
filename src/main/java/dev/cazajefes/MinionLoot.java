package dev.cazajefes;
import java.util.*;import java.util.function.Predicate;
import org.bukkit.NamespacedKey;import org.bukkit.entity.Entity;import org.bukkit.inventory.ItemStack;import org.bukkit.event.*;import org.bukkit.event.entity.*;import org.bukkit.persistence.PersistentDataType;
/** Final cleanup for encounter minions: preserve configured plugin rewards, discard normal mob loot. */
final class MinionLoot implements Listener {
 private static final NamespacedKey MINION=new NamespacedKey("cazajefes","boss_minion");
 private final Predicate<ItemStack> special;
 MinionLoot(Predicate<ItemStack> special){this.special=special;}
 private boolean marked(Entity entity){return entity.getPersistentDataContainer().has(MINION,PersistentDataType.BYTE);}
 static <T> void keepSpecial(Collection<T> drops,Predicate<T> special){drops.removeIf(item->!special.test(item));}
 @EventHandler(priority=EventPriority.HIGHEST)public void death(EntityDeathEvent event){if(!marked(event.getEntity()))return;keepSpecial(event.getDrops(),special);event.setDroppedExp(0);}
 @EventHandler(priority=EventPriority.HIGHEST,ignoreCancelled=true)public void drop(EntityDropItemEvent event){if(marked(event.getEntity())&&!special.test(event.getItemDrop().getItemStack()))event.setCancelled(true);}
 @EventHandler(priority=EventPriority.HIGHEST,ignoreCancelled=true)public void split(SlimeSplitEvent event){if(marked(event.getEntity()))event.setCancelled(true);}
}
