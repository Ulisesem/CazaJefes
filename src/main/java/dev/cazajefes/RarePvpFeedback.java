package dev.cazajefes;
import java.util.*;
import org.bukkit.Bukkit;
import org.bukkit.event.*;
import org.bukkit.event.player.PlayerQuitEvent;
import dev.cazajefes.api.event.RareProcEvent;
/** Both combatants see successful activations, rate-limited per pair and power. */
final class RarePvpFeedback implements Listener {
 private record Key(UUID owner,UUID target,String power){}
 private final java.util.function.Function<UUID,org.bukkit.entity.Player> players;
 private final java.util.function.LongSupplier clock;
 RarePvpFeedback(){this(Bukkit::getPlayer,System::currentTimeMillis);}
 RarePvpFeedback(java.util.function.Function<UUID,org.bukkit.entity.Player> players,java.util.function.LongSupplier clock){this.players=players;this.clock=clock;}
 private final Map<Key,Long> messages=new HashMap<>();
 @EventHandler public void proc(RareProcEvent event){
  if(!RareBalance.playerFlag("activationMessages",true)||event.owner().equals(event.target()))return;
  var owner=players.apply(event.owner());var target=players.apply(event.target());
  if(owner==null||target==null||!PvpRelations.enemy(owner,target))return;
  long now=clock.getAsLong();var key=new Key(event.owner(),event.target(),event.rare());
  messages.values().removeIf(until->until<=now);
  if(messages.size()>=4096||now<messages.getOrDefault(key,0L))return;messages.put(key,now+1500);
  String name=RareAppearance.title(event.rare())+" "+RareAppearance.roman(event.level());
  owner.sendMessage("§6§lRARE §8» §f"+name+" §7activada contra §f"+target.getName());
  target.sendMessage("§c§lRARE §8» §f"+owner.getName()+" §7activó "+(event.defensive()?"su defensa ":"")+"§f"+name);
 }
 @EventHandler public void quit(PlayerQuitEvent event){var id=event.getPlayer().getUniqueId();messages.keySet().removeIf(key->key.owner().equals(id)||key.target().equals(id));}
}
