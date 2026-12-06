package dev.cazajefes;
import java.util.*;
import org.bukkit.Location;
/** Combat sidebar selection is independent of the egg-only compass navigation. */
final class HuntDisplay {
 static BossManager.TrackedEncounter select(List<BossManager.TrackedEncounter> encounters,Location viewer,UUID pinned,boolean compass,double radius){
  var sameWorld=encounters.stream().filter(e->e.location().getWorld().equals(viewer.getWorld())).toList();
  var previous=sameWorld.stream().filter(e->!e.egg()&&e.id().equals(pinned)).findFirst().orElse(null);
  if(previous!=null)return previous;
  var active=sameWorld.stream().filter(e->!e.egg()&&e.location().distanceSquared(viewer)<=radius*radius).min(Comparator.comparingDouble(e->e.location().distanceSquared(viewer))).orElse(null);
  if(active!=null)return active;
  return compass?sameWorld.stream().filter(BossManager.TrackedEncounter::egg).min(Comparator.comparingDouble(e->e.location().distanceSquared(viewer))).orElse(null):null;
 }
 static boolean navigates(BossManager.TrackedEncounter target){return target!=null&&target.egg();}
}
