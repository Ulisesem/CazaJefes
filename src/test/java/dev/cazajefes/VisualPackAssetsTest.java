package dev.cazajefes;

import com.google.gson.*;
import java.nio.file.*;
import java.util.*;
import org.junit.Test;
import static org.junit.Assert.*;

public class VisualPackAssetsTest {
 private static JsonObject json(Path path)throws Exception{return JsonParser.parseString(Files.readString(path)).getAsJsonObject();}

 @Test public void allBossesHaveARealModelAndConfigurableDimensions()throws Exception{
  int count=0;
  try(var files=Files.walk(Path.of("src/main/resources/bosses"))){
   for(Path file:files.filter(p->p.toString().endsWith(".json")).toList()){
    var doc=json(file);var model=doc.getAsJsonObject("combat").getAsJsonObject("packModel");
    assertNotNull(file.toString(),model);
    assertTrue(Files.exists(Path.of("resourcepack/assets/cazajefes/items/boss/"+model.get("family").getAsString()+".json")));
    assertTrue(model.get("scale").getAsDouble()>0);count++;
   }
  }
  assertEquals(168,count);
 }

 @Test public void authoredTexturesAndAudioHaveRealBinaryPayloads()throws Exception{
  var assets=json(Path.of("resourcepack-source/binary-assets.json"));int clips=0,textures=0;
  for(var asset:assets.entrySet()){
   assertTrue(asset.getKey().startsWith("assets/cazajefes/"));assertFalse(asset.getKey().contains(".."));
   byte[] data=Base64.getDecoder().decode(asset.getValue().getAsString());
   if(asset.getKey().endsWith(".ogg")){assertEquals("OggS",new String(data,0,4,java.nio.charset.StandardCharsets.US_ASCII));clips++;}
   else {assertEquals((byte)137,data[0]);assertEquals('P',data[1]);assertEquals('N',data[2]);assertEquals('G',data[3]);textures++;}
  }
  assertEquals(30,clips);assertTrue(textures>=90);
 }

 @Test public void vanillaBowCrossbowCompassAndTrimsKeepTheirOriginalFallback()throws Exception{
  for(String item:List.of("bow","crossbow","compass","trident","diamond_chestplate","netherite_chestplate")){
   var original=json(Path.of("resourcepack-source/vanilla/"+item+".json")).get("model");
   var custom=json(Path.of("resourcepack/assets/minecraft/items/"+item+".json")).getAsJsonObject("model");
   assertEquals(item,original,custom.get("fallback"));
   for(var entry:custom.getAsJsonArray("entries")){
    var selected=entry.getAsJsonObject().get("model");
    if(!selected.getAsJsonObject().has("model") || !selected.getAsJsonObject().get("model").getAsString().startsWith("cazajefes:"))assertEquals(original,selected);
   }
  }
 }
}
