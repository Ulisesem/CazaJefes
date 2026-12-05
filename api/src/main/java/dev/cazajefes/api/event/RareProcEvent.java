package dev.cazajefes.api.event;
import java.util.UUID;
import org.bukkit.event.*;
/** Successful rare activation on the server thread. This is an observation, not a cancellation point. */
public final class RareProcEvent extends Event {
 private static final HandlerList HANDLERS=new HandlerList();
 private final UUID owner,target;private final String rare;private final int level,cooldownSeconds;private final boolean defensive;
 public RareProcEvent(UUID owner,UUID target,String rare,int level,int cooldownSeconds,boolean defensive){this.owner=owner;this.target=target;this.rare=rare;this.level=level;this.cooldownSeconds=cooldownSeconds;this.defensive=defensive;}
 public UUID owner(){return owner;}public UUID target(){return target;}public String rare(){return rare;}public int level(){return level;}public int cooldownSeconds(){return cooldownSeconds;}public boolean defensive(){return defensive;}
 public HandlerList getHandlers(){return HANDLERS;}public static HandlerList getHandlerList(){return HANDLERS;}
}
