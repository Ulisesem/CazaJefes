package dev.cazajefes;
import org.junit.Test;import static org.junit.Assert.*;
public class CombatSampleTest {
 @Test public void samplesIgnoreBlockedInvalidAndExpiredDamage(){var sample=new CombatSample();sample.hit(0,5);sample.hit(31000,3);sample.hit(31000,0);sample.hit(31000,Double.NaN);sample.hit(31000,-2);assertEquals(3,sample.damage(31000,30),0);assertEquals(1,sample.hits(31000,30).size());}
 @Test public void ratesUseElapsedSecondsAndRemainFiniteOnFirstHit(){var sample=new CombatSample();sample.hit(1000,4);assertEquals(4,sample.dps(1000,30),0);sample.hit(2000,2);assertEquals(3,sample.dps(3000,30),0);}
 @Test public void reportsAreBoundedAndRememberActualProcLevelAndCooldown(){var sample=new CombatSample();for(int i=0;i<500;i++){sample.hit(i,1);sample.proc(i,"poison",3,false,8);}assertEquals(256,sample.hits(500,30).size());assertEquals(8,sample.procs().size());assertEquals(3,sample.procs().getLast().level());assertEquals(8499,sample.procs().getLast().until());}
}
