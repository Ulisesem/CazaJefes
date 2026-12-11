package dev.cazajefes;
import com.google.gson.*;
import org.junit.Test;
import static org.junit.Assert.*;

public class PackModelSettingsTest {
 @Test public void rejectsUnrecognizedModelsAndClampsHostileDimensions(){
  var config=JsonParser.parseString("{\"family\":\"../../secret\",\"scale\":900,\"height\":-50,\"rotationSpeed\":999}").getAsJsonObject();
  var model=PackModelSettings.read(config,"tide");
  assertEquals("tide",model.family());assertEquals(3,model.scale(),0);assertEquals(0,model.height(),0);assertEquals(6,model.rotationSpeed(),0);
 }
 @Test public void preservesExplicitPerBossChoicesAndDisable(){
  var config=PackModelSettings.defaults("void");config.addProperty("enabled",false);config.addProperty("scale",1.75);
  var model=PackModelSettings.read(config,"wild");assertFalse(model.enabled());assertEquals("void",model.family());assertEquals(1.75,model.scale(),0);
 }
 @Test public void variantsAreStableIncludingNegativeHashes(){
  for(String id:new String[]{"greaterburst","haste","cerrojo_vacio","durability","hardy","\uFFFF\uFFFF"}){
   int value=VisualPackItems.essenceVariant(id);assertTrue(value>=0 && value<32);assertEquals(value,VisualPackItems.essenceVariant(id));
  }
 }
 @Test public void cosmeticSelectionNeverDecoratesOrdinaryEquipment(){
  assertEquals(0,VisualPackItems.model(org.bukkit.Material.DIAMOND_SWORD,"arma_set_epic_0",null));
  assertEquals(0,VisualPackItems.model(org.bukkit.Material.NETHERITE_CHESTPLATE,"armadura_mythic_0",null));
  assertEquals(620201,VisualPackItems.model(org.bukkit.Material.COMPASS,"tracking_compass",null));
 }
}
