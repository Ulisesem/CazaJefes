package dev.cazajefes;
import com.google.gson.*;import java.nio.file.*;import org.junit.Test;import static org.junit.Assert.*;
public class AllBossSupportTest {
 @Test public void everyShippedBossHasEnabledConfigurableHordesAndMobility() throws Exception {
  int count=0;try(var files=Files.walk(Path.of("src/main/resources/bosses"))){for(var file:files.filter(f->f.toString().endsWith(".json")).toList()){
   var boss=JsonParser.parseString(Files.readString(file)).getAsJsonObject();var combat=boss.getAsJsonObject("combat");
   var settings=SupportHordeSettings.read(combat.getAsJsonObject("minionSupport"));assertTrue(file.toString(),settings.enabled());assertEquals(6,settings.count());assertEquals(500,settings.cooldownTicks());assertEquals(1,settings.minimumPhase());
   var movement=combat.getAsJsonObject("mobility");assertEquals(6,movement.get("escapeJumpHeight").getAsInt());assertTrue(movement.get("slimeSlideInCaves").getAsBoolean());count++;
  }}assertEquals(168,count);
 }
 @Test public void existingOverridesArePreservedWhenNewSupportOptionsAreAdded(){
  var doc=JsonParser.parseString("{\"combat\":{\"minionSupport\":{\"enabled\":false,\"count\":9},\"mobility\":{\"escapeJumpHeight\":3}}}").getAsJsonObject();
  assertTrue(BossTuning.complete(doc));var combat=doc.getAsJsonObject("combat");var support=SupportHordeSettings.read(combat.getAsJsonObject("minionSupport"));assertFalse(support.enabled());assertEquals(9,support.count());assertEquals(3,combat.getAsJsonObject("mobility").get("escapeJumpHeight").getAsInt());
 }
}
