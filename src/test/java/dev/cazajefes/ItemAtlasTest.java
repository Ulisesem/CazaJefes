package dev.cazajefes;

import com.google.gson.*;
import java.nio.file.*;
import java.util.*;
import org.bukkit.entity.EntityType;
import org.junit.Test;
import static org.junit.Assert.*;

public class ItemAtlasTest {
 private JsonObject read(Path file)throws Exception{return JsonParser.parseString(Files.readString(file)).getAsJsonObject();}
 @Test public void everyCustomModelTextureIsActuallyStitchedByVanilla12111()throws Exception{
  var atlas=read(Path.of("resourcepack-source/vanilla/atlases/items.json"));
  var directories=new ArrayList<String>();
  for(var source:atlas.getAsJsonArray("sources")){var item=source.getAsJsonObject();if(item.get("type").getAsString().equals("minecraft:directory"))directories.add(item.get("source").getAsString()+"/");}
  var assets=read(Path.of("resourcepack-source/binary-assets.json"));int count=0;
  try(var files=Files.walk(Path.of("resourcepack/assets/cazajefes/models"))){
   for(Path file:files.filter(p->p.toString().endsWith(".json")).toList()){
    var model=read(file);var textures=model.getAsJsonObject("textures");
    if(textures==null)continue;
    for(var entry:textures.entrySet()){
     String reference=entry.getValue().getAsString();if(!reference.startsWith("cazajefes:"))continue;String path=reference.substring("cazajefes:".length());
     assertTrue(file+" texture not stitched: "+reference,directories.stream().anyMatch(path::startsWith));
     assertTrue(file+" missing PNG: "+reference,assets.has("assets/cazajefes/textures/"+path+".png"));count++;
    }
   }
  }
  assertTrue(count>250);
 }
 @Test public void everyCatalogCreatureHasItsOwnRegisteredVariant()throws Exception{
  var entities=new TreeSet<String>();
  try(var files=Files.walk(Path.of("src/main/resources/bosses"))){for(Path file:files.filter(p->p.toString().endsWith(".json")).toList())entities.add(read(file).get("entity").getAsString());}
  assertEquals(entities.size(),PackFigures.all().size());
  var fingerprints=new HashSet<String>();var catalog=read(Path.of("src/main/resources/visual-pack-figures.json"));
  for(String entity:entities){var figure=PackFigures.select("auto",EntityType.valueOf(entity));assertNotNull(entity,figure);assertTrue(PackFigures.supported(figure));
   var entry=catalog.getAsJsonObject(entity);assertTrue(entity,fingerprints.add(entry.get("fingerprint").getAsString()));assertTrue(entry.get("elements").getAsInt()<=96);
  }
 }
 @Test public void unknownAndMaliciousIdsFallBackToAnExistingFigure(){
  var config=JsonParser.parseString("{\"figure\":\"../../missing\"}").getAsJsonObject();var settings=PackModelSettings.read(config,"wild");
  assertEquals("auto",settings.figure());assertEquals("bee",PackFigures.select(settings.figure(),EntityType.BEE));
  assertNull(PackFigures.select("family",EntityType.BEE));
 }
 @Test public void administratorsCanSelectAnotherAuthoredFigure(){
  var config=JsonParser.parseString("{\"figure\":\"warden\",\"followFacing\":false}").getAsJsonObject();var settings=PackModelSettings.read(config,"wild");
  assertEquals("warden",PackFigures.select(settings.figure(),EntityType.BEE));assertFalse(settings.followFacing());
 }
 @Test public void oldOfficialPackMigratesToTheFixedAssetAndANewCacheKey(){
  var config=new org.bukkit.configuration.file.YamlConfiguration();config.set("audio-pack.url","https://github.com/Ulisesem/CazaJefes/releases/download/visual-pack-1.62.1/CazaJefes-Visual.zip");
  config.set("audio-pack.sha1","010ea6ffd0cc132d084a95d8a79e1cc82e1ac983");assertTrue(PackDeliverySettings.migrate(config));
  assertEquals(PackDeliverySettings.URL,config.getString("audio-pack.url"));assertEquals(PackDeliverySettings.SHA1,config.getString("audio-pack.sha1"));assertNotEquals("010ea6ffd0cc132d084a95d8a79e1cc82e1ac983",PackDeliverySettings.SHA1);
 }
}
