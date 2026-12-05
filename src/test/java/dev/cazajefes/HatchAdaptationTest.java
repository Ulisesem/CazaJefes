package dev.cazajefes;
import java.util.*;import org.junit.Test;import static org.junit.Assert.*;
public class HatchAdaptationTest {
 @Test public void sufficientSpaceKeepsThePreferredSizeOnTheFirstAttempt(){var f=new HatchSpaceTest.Fixture();double[] chosen={0};int[] tries={0};assertTrue(HatchAdaptation.open(HatchAdaptation.choices(3,.6,2,.5,true),scale->chosen[0]=scale,scale->{tries[0]++;return HatchSpace.clear(f.boss,.6*scale,2*scale,new HatchSettings(6,128,true),f);}));assertEquals(3,chosen[0],0);assertEquals(1,tries[0]);}
 @Test public void largeNativeBodiesCanFitLowCavesWithTheConfiguredFallback(){var f=new HatchSpaceTest.Fixture();f.roof=2;f.terrain=false;double[] chosen={0};assertTrue(HatchAdaptation.open(HatchAdaptation.choices(2,4,4,.25,true),scale->chosen[0]=scale,scale->HatchSpace.clear(f.boss,4*scale,4*scale,new HatchSettings(6,128,true),f)));assertTrue(chosen[0]*4+.05<2);assertEquals(0,f.writes);}
 @Test public void administratorMinimumScaleIsNeverUndercut(){for(double size:HatchAdaptation.choices(4,4,4,1.5,true))assertTrue(size>=1.5);}
 @Test public void compactionCanGoBelowThePreviousHardMinimumOfTwo(){double scale=HatchAdaptation.initial(4,2.4,8,true);assertTrue(scale<2);assertEquals(2.85,8*scale/4,.00001);assertEquals(4,HatchAdaptation.initial(4,2.4,8,false),0);}
 @Test public void aLargeBossCanOpenInATwoBlockHighProtectedCaveWithoutBreakingAnything(){
  var f=new HatchSpaceTest.Fixture();f.roof=2;f.terrain=false;var sizes=HatchAdaptation.choices(3,.6,2,.5,true);int[] tries={0};double[] chosen={0};
  assertTrue(HatchAdaptation.open(sizes,scale->chosen[0]=scale,scale->{tries[0]++;return HatchSpace.clear(f.boss,.6*scale,2*scale,new HatchSettings(6,128,true),f);}));
  assertTrue(tries[0]>1);assertTrue(chosen[0]<1);assertTrue(chosen[0]*2+.05<2);assertEquals(0,f.writes);
 }
 @Test public void compactFallbackCannotBypassPvpOrBedrock(){
  for(boolean pvp:new boolean[]{false,true}){var f=new HatchSpaceTest.Fixture();f.allowed=pvp;f.sealed=pvp;
   assertFalse(HatchAdaptation.open(HatchAdaptation.sizes(3,.5,true),s->{},scale->HatchSpace.clear(f.boss,.6*scale,2*scale,new HatchSettings(6,128,true),f)));assertEquals(0,f.writes);assertTrue(f.rejections.contains(pvp?"bedrock":"arena o PvP no permitido"));
  }
 }
 @Test public void fallbackCanBeDisabledAndItsAttemptsHaveAFiniteLowerBound(){assertEquals(List.of(3d),HatchAdaptation.sizes(3,.5,false));var sizes=HatchAdaptation.sizes(10,.5,true);assertEquals(.5,sizes.getLast(),0);assertTrue(sizes.size()<=10);for(int i=1;i<sizes.size();i++)assertTrue(sizes.get(i)<sizes.get(i-1));}
 @Test public void searchReachesTheConfiguredRadiusBeforeExhaustingCandidates(){
  var f=new HatchSpaceTest.Fixture();f.pocketX=6;f.terrain=false;assertTrue(f.open());assertEquals(6,f.at.getBlockX());assertEquals(0,f.writes);
  var choices=HatchSpace.candidates(f.at,new HatchSettings(6,128,true));assertTrue(choices.size()<=128);assertTrue(choices.stream().anyMatch(at->Math.abs(at.getX()-f.at.getX())==6));
 }
 @Test public void failedBlockEventsAndJournalingHaveDistinctDiagnostics(){
  var events=new HatchSpaceTest.Fixture();events.solid=true;events.events=false;assertFalse(events.open());assertTrue(events.rejections.contains("cambio de bloque cancelado por otro plugin"));
  var journal=new HatchSpaceTest.Fixture();journal.solid=true;journal.journal=false;assertFalse(journal.open());assertTrue(journal.rejections.contains("no se pudo guardar la restauración"));assertEquals(0,journal.writes);
 }
}
