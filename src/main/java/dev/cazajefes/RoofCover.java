package dev.cazajefes;
import org.bukkit.Location;
/** Bounded scan over already loaded terrain; leaves do not turn a forest into a cave. */
final class RoofCover {
 static boolean covered(Location head,int range){
  if(!head.isChunkLoaded())return false;
  for(int y=head.getBlockY()+1;y<=head.getBlockY()+range&&y<head.getWorld().getMaxHeight();y++){
   var block=head.getWorld().getBlockAt(head.getBlockX(),y,head.getBlockZ());
   if(!block.isPassable()&&!block.getType().name().endsWith("_LEAVES"))return true;
  }return false;
 }
}
