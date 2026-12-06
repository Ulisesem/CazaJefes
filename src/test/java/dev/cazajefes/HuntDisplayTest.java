package dev.cazajefes;
import java.util.*;import java.lang.reflect.Proxy;import org.bukkit.*;import org.junit.Test;import static org.junit.Assert.*;
public class HuntDisplayTest {
 World world(){return (World)Proxy.newProxyInstance(getClass().getClassLoader(),new Class[]{World.class},(o,m,a)->m.getName().equals("equals")?o==a[0]:null);}
 BossManager.TrackedEncounter encounter(World w,boolean egg,double x){return new BossManager.TrackedEncounter(UUID.randomUUID(),"boss","Boss","Raro",false,new Location(w,x,0,0),egg,100,200,"hunter");}
 @Test public void activeFightKeepsTheSidebarWithoutACompassOrNavigation(){var w=world();var boss=encounter(w,false,10);assertEquals(boss,HuntDisplay.select(List.of(boss),new Location(w,0,0,0),null,false,64));assertFalse(HuntDisplay.navigates(boss));}
 @Test public void pinnedFightStaysUntilDefeatEvenWhenThePlayerMovesAway(){var w=world();var boss=encounter(w,false,1500);assertEquals(boss,HuntDisplay.select(List.of(boss),new Location(w,0,0,0),boss.id(),false,64));}
 @Test public void eggsNeedACompassAndNeverShowAnActiveBossArrow(){var w=world();var egg=encounter(w,true,200);assertNull(HuntDisplay.select(List.of(egg),new Location(w,0,0,0),null,false,64));assertEquals(egg,HuntDisplay.select(List.of(egg),new Location(w,0,0,0),null,true,64));assertTrue(HuntDisplay.navigates(egg));}
 @Test public void defeatedBossClearsThePinAndCanResumeEggNavigation(){var w=world();var boss=encounter(w,false,8);var egg=encounter(w,true,20);assertNull(HuntDisplay.select(List.of(),new Location(w,0,0,0),boss.id(),false,64));assertEquals(egg,HuntDisplay.select(List.of(egg),new Location(w,0,0,0),boss.id(),true,64));}
 @Test public void nearbyCombatTakesPriorityOverEggsAndOtherWorldsAreIgnored(){var w=world();var boss=encounter(w,false,20);var egg=encounter(w,true,1);assertEquals(boss,HuntDisplay.select(List.of(egg,boss),new Location(w,0,0,0),null,true,64));assertNull(HuntDisplay.select(List.of(boss),new Location(world(),0,0,0),boss.id(),false,64));}
}
