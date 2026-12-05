package dev.cazajefes;
import java.util.*;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.*;
import org.bukkit.persistence.PersistentDataType;
/** Shared by every boss family; the central FSM arbitrates it with other special attacks. */
final class BossHordeSupport {
 private final CazaJefesPlugin plugin;
 private final Map<UUID,Long> supportReady=new HashMap<>();
 BossHordeSupport(CazaJefesPlugin plugin){this.plugin=plugin;}
 void remove(UUID id){supportReady.remove(id);}
 void clear(){supportReady.clear();}
    /** Used by the custom AI as well as the legacy crossbow controller. */
    boolean tick(LivingEntity boss,BossCatalog.Definition definition,Player target,long now) {
        var settings=SupportHordeSettings.of(definition);
        if(!settings.enabled() || !boss.isValid() || boss.isDead() || boss.isInvulnerable()
            || target==null || !CombatGuard.eligible(target) || target.getWorld()!=boss.getWorld()
            || BossStages.phase(boss)<settings.minimumPhase() || plugin.abilities.occupied(boss))return false;
        long ready=supportReady.computeIfAbsent(boss.getUniqueId(),id->now+settings.firstDelayTicks()*50L);
        if(now<ready)return false;
        String parent=boss.getPersistentDataContainer().get(new NamespacedKey(plugin,"encounter_id"),PersistentDataType.STRING);
        if(!SupportHordeSettings.room(plugin.safety.minionCount(parent),plugin.safety.minionCount(null),settings.count()))return false;
        // Failed placements retry after one second; successful summons use their own full cooldown.
        supportReady.put(boss.getUniqueId(),now+1000);
        plugin.bosses().summonConfiguredHorde(boss,definition,target);
        if(!plugin.pendingHordes.contains(boss.getUniqueId()))return false;
        supportReady.put(boss.getUniqueId(),now+settings.cooldownTicks()*50L);
        plugin.abilities.rest(boss);
        return true;
    }
}
