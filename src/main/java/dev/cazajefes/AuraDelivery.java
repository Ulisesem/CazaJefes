package dev.cazajefes;
import java.util.UUID;
import org.bukkit.entity.Player;
/** Audience size never consumes another viewer's allowance. Geometry is shared; delivery is personal. */
final class AuraDelivery {
 private final AuraBudget budget=new AuraBudget();
 int available(UUID player,long now,int rate){return budget.available(player,now,rate);}
 boolean send(Player player,CombatVisuals.Ambient geometry,int cost,long now,int rate){
  if(!budget.spend(player.getUniqueId(),cost,now,rate))return false;
  CombatVisuals.ambient(player,geometry);return true;
 }
 void forget(UUID player){budget.remove(player);}
 void clear(){budget.clear();}
}
