package dev.cazajefes;
import java.lang.reflect.*;
import org.bukkit.*;
import org.bukkit.entity.Player;
/** One PvP policy for weapon procs, armor retaliation, auras and delayed effects. */
final class PvpRelations {
 private record Regions(Object query,Method adapt,Method test,Object flags){}
 private static Regions regions;private static boolean required,warned;private static CazaJefesPlugin plugin;
 static void load(CazaJefesPlugin owner){plugin=owner;regions=null;warned=false;var wg=owner.getServer().getPluginManager().getPlugin("WorldGuard");required=wg!=null&&wg.isEnabled();if(!required)return;
  try{var loader=wg.getClass().getClassLoader();Class<?> worldGuard=loader.loadClass("com.sk89q.worldguard.WorldGuard");Object instance=worldGuard.getMethod("getInstance").invoke(null);Object platform=worldGuard.getMethod("getPlatform").invoke(instance);Object container=platform.getClass().getMethod("getRegionContainer").invoke(platform);Object query=container.getClass().getMethod("createQuery").invoke(container);Class<?> flag=loader.loadClass("com.sk89q.worldguard.protection.flags.StateFlag");Object flags=Array.newInstance(flag,1);Array.set(flags,0,loader.loadClass("com.sk89q.worldguard.protection.flags.Flags").getField("PVP").get(null));Class<?> location=loader.loadClass("com.sk89q.worldedit.util.Location"),actor=loader.loadClass("com.sk89q.worldguard.protection.association.RegionAssociable");regions=new Regions(query,loader.loadClass("com.sk89q.worldedit.bukkit.BukkitAdapter").getMethod("adapt",Location.class),query.getClass().getMethod("queryState",location,actor,flags.getClass()),flags);
  }catch(ReflectiveOperationException|RuntimeException|LinkageError ex){warn(ex);}
 }
 static boolean ally(boolean sameTeam,boolean friendlyFire){return sameTeam&&!friendlyFire;}
 private static boolean teamBlocks(Player owner,Player other){if(!RareBalance.playerFlag("respectScoreboardTeams",true))return false;var team=owner.getScoreboard().getEntryTeam(owner.getName());return team!=null&&ally(team.hasEntry(other.getName()),team.allowFriendlyFire());}
 static boolean enemy(Player a,Player b){return RareBalance.playerFlag("enabled",true)&&!a.getUniqueId().equals(b.getUniqueId())&&CombatGuard.eligible(a)&&CombatGuard.eligible(b)&&a.getWorld().equals(b.getWorld())&&a.getWorld().getPVP()&&!teamBlocks(a,b)&&!teamBlocks(b,a)&&allowsAt(a.getLocation())&&allowsAt(b.getLocation());}
 static boolean allowsAt(Location at){if(!required)return true;if(regions==null)return false;try{Object state=regions.test().invoke(regions.query(),regions.adapt().invoke(null,at),null,regions.flags());return state==null||!state.toString().equals("DENY");}catch(ReflectiveOperationException|RuntimeException|LinkageError ex){warn(ex);return false;}}
 private static void warn(Throwable ex){if(!warned){warned=true;plugin.getLogger().warning("No se pudo consultar PvP de WorldGuard; los efectos PvP protegidos se bloquean: "+ex.getMessage());}}
}
