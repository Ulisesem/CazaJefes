package dev.cazajefes;
import org.junit.Test;
import static org.junit.Assert.*;
public class RareBossRulesTest {
 @Test public void customHasteAndSlowActuallyCombine(){assertEquals(2.2,RareBossRules.speed(6,0,false),.0001);assertTrue(RareBossRules.speed(6,3,false)<RareBossRules.speed(6,1,false));assertTrue(RareBossRules.speed(0,0,true)<1);assertTrue(RareBossRules.speed(0,100,true)>0);}
 @Test public void weakeningNeverTurnsDamageNegativeOrHeals(){assertEquals(1,RareBossRules.outgoing(0,false),0);assertEquals(.88,RareBossRules.outgoing(1,false),.0001);assertTrue(RareBossRules.outgoing(2,true)<RareBossRules.outgoing(1,true));assertTrue(RareBossRules.outgoing(999,true)>=.2);}
 @Test public void guardCountersOnlyBonusAndScalesByLevel(){assertEquals(4,RareBossRules.guardBonus(4,0),0);assertEquals(3.6,RareBossRules.guardBonus(4,1),.0001);assertEquals(2.4,RareBossRules.guardBonus(4,4),.0001);assertEquals(0,RareBossRules.guardBonus(-5,4),0);}
 @Test public void periodicDamageHasBoundedMonotonicLevels(){assertEquals(.75,RareBossRules.dot(0),0);assertEquals(3,RareBossRules.dot(3),0);assertEquals(3,RareBossRules.dot(999),0);}
 @Test public void bossBalanceReloadPreservesCustomValues() throws Exception {
  var directory=java.nio.file.Files.createTempDirectory("boss-rare-balance");var file=directory.resolve("rare-balance.json");var logger=java.util.logging.Logger.getLogger("BossRareTest");
  try{java.nio.file.Files.writeString(file,"{\"bossEffects\":{\"weaknessReductionPerLevel\":0.2,\"knockbackMultiplier\":0.4,\"enabled\":false}}");assertTrue(RareBalance.load(file,logger));assertFalse(RareBalance.bossEnabled());assertEquals(.8,RareBossRules.outgoing(1,false),.0001);assertEquals(.4,RareBalance.bossNumber("knockbackMultiplier",.75,0,2),0);assertTrue(java.nio.file.Files.readString(file).contains("damageOverTimePerLevel"));}
  finally{java.nio.file.Files.deleteIfExists(file);RareBalance.load(file,logger);java.nio.file.Files.deleteIfExists(file);java.nio.file.Files.deleteIfExists(directory);}
 }
 @Test public void catalogsKeepCountersDiscoverable(){assertTrue(RareDefinitions.get("disarm").description().contains("Contra bosses"));assertTrue(RareDefinitions.get("sangre_serena").description().contains("Veneno, Wither"));assertTrue(RareDefinitions.get("antidoto_carmesi").description().contains("Bleed"));assertTrue(RareDefinitions.get("ruptura_combo").description().contains("combo acumulado"));}
}
