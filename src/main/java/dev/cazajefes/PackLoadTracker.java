package dev.cazajefes;

import java.util.*;
import org.bukkit.event.player.PlayerResourcePackStatusEvent.Status;

/** Per-connection admission state, independent of rendering and Bukkit tasks. */
final class PackLoadTracker {
    enum Result { WAITING, READY, FAILED, IGNORED }
    private final Map<UUID,Long> pending=new HashMap<>();
    private final Set<UUID> loaded=new HashSet<>();
    private final long timeoutMillis;
    PackLoadTracker(long timeoutMillis){this.timeoutMillis=Math.clamp(timeoutMillis,30_000,600_000);}
    boolean begin(UUID player,long now){
        if(loaded.contains(player)||pending.containsKey(player))return false;
        pending.put(player,now+timeoutMillis);return true;
    }
    Result status(UUID player,Status status){
        if(!pending.containsKey(player)&&!loaded.contains(player))return Result.IGNORED;
        return switch(status){
            case SUCCESSFULLY_LOADED->{pending.remove(player);loaded.add(player);yield Result.READY;}
            case ACCEPTED,DOWNLOADED->Result.WAITING;
            case DECLINED,FAILED_DOWNLOAD,INVALID_URL,FAILED_RELOAD,DISCARDED->{remove(player);yield Result.FAILED;}
        };
    }
    List<UUID> expired(long now){
        var expired=new ArrayList<UUID>();
        pending.entrySet().removeIf(entry->{if(now<entry.getValue())return false;expired.add(entry.getKey());return true;});
        return expired;
    }
    boolean loaded(UUID player){return loaded.contains(player);}
    void remove(UUID player){pending.remove(player);loaded.remove(player);}
    void clear(){pending.clear();loaded.clear();}
}
