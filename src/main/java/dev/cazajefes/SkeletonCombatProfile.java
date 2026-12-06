package dev.cazajefes;
import com.google.gson.*;
final class SkeletonCombatProfile {
 static JsonObject swap(){var j=new JsonObject();j.addProperty("enabled",true);j.addProperty("meleeRange",8);j.addProperty("rangedRange",11);j.addProperty("meleeWeapon","DIAMOND_SWORD");j.addProperty("rangedWeapon","BOW");return j;}
 static void complete(JsonObject ai,double damage){
  if(!ai.has("attacks"))ai.add("attacks",new JsonArray());var attacks=ai.getAsJsonArray("attacks");
  for(var row:java.util.List.of(CrossbowCombatProfile.volley("disparo_esqueletico","Flecha del Osario","ARROW",1,1,16,4,damage*.65,false),CrossbowCombatProfile.volley("lluvia_osea","Lluvia del Osario","ARROW",3,5,120,18,damage*.95,true))){row.addProperty("intervalTicks",6);row.addProperty("speed",2.8);if(attacks.size()<24&&attacks.asList().stream().noneMatch(e->e.getAsJsonObject().get("id").equals(row.get("id"))))attacks.add(row);}
  if(!ai.has("rangedMeleeSwap"))ai.add("rangedMeleeSwap",swap());
 }
}
