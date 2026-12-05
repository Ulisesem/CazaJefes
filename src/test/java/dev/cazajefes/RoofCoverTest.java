package dev.cazajefes;
import java.lang.reflect.Proxy;
import org.bukkit.*;import org.bukkit.block.Block;import org.junit.Test;import static org.junit.Assert.*;
public class RoofCoverTest {
 private World world(Material roof,boolean loaded){return (World)Proxy.newProxyInstance(getClass().getClassLoader(),new Class[]{World.class},(o,m,a)->switch(m.getName()){
  case "isChunkLoaded"->loaded;case "getMaxHeight"->320;
  case "getBlockAt"->{assertTrue("must not load chunks",loaded);Material type=(int)a[1]==8?roof:Material.AIR;yield Proxy.newProxyInstance(getClass().getClassLoader(),new Class[]{Block.class},(b,n,v)->switch(n.getName()){case "getType"->type;case "isPassable"->type==Material.AIR;default->null;});}
  default->null;
 });}
 @Test public void solidRoofWithinRangeIdentifiesACave(){assertTrue(RoofCover.covered(new Location(world(Material.STONE,true),0,2,0),12));}
 @Test public void openSkyLeavesAndDistantRoofsKeepOutdoorHopping(){assertFalse(RoofCover.covered(new Location(world(Material.AIR,true),0,2,0),12));assertFalse(RoofCover.covered(new Location(world(Material.OAK_LEAVES,true),0,2,0),12));assertFalse(RoofCover.covered(new Location(world(Material.STONE,true),0,2,0),3));}
 @Test public void classificationDoesNotLoadUnseenTerrain(){assertFalse(RoofCover.covered(new Location(world(Material.STONE,false),0,2,0),12));}
}
