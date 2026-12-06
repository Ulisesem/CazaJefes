package dev.cazajefes;
import com.google.gson.*;
import org.bukkit.entity.EntityType;
final class CrossbowCombatProfile {
 static boolean matches(BossCatalog.Definition boss){
  if(boss.entityType()==EntityType.PILLAGER)return true;
  try{var equipment=boss.custom().ai().getAsJsonObject("equipment");var hand=equipment.get("mainHand");return "CROSSBOW".equalsIgnoreCase(hand.isJsonObject()?hand.getAsJsonObject().get("material").getAsString():hand.getAsString());}catch(RuntimeException invalid){return false;}
 }

 static JsonObject volley(String id,String name,String kind,int salvos,int shots,int cooldown,int warning,double damage,boolean special){
  var row=new JsonObject();row.addProperty("id",id);row.addProperty("name",name);row.addProperty("type","FAMILY_VOLLEY");row.addProperty("category","MIXED");row.addProperty("weight",8);row.addProperty("cooldownTicks",cooldown);row.addProperty("warningTicks",warning);row.addProperty("radius",.35);row.addProperty("damage",Math.min(500,damage));row.addProperty("projectile",kind);row.addProperty("salvos",salvos);row.addProperty("shots",shots);row.addProperty("intervalTicks",kind.equals("FIREWORK")?7:5);row.addProperty("speed",3.2);row.addProperty("area",kind.equals("FIREWORK")?4:0);row.addProperty("guided",true);row.addProperty("special",special);row.addProperty("maxRange",48);return row;
 }
 static void complete(JsonObject ai,double damage){
  if(!ai.has("attacks"))ai.add("attacks",new JsonArray());var attacks=ai.getAsJsonArray("attacks");
  for(var row:java.util.List.of(volley("disparo_ballesta","Disparo del Destierro","ARROW",1,1,16,4,damage*.65,false),volley("andanada_del_saqueador","Tempestad del Destierro","ARROW",6,30,240,24,damage*1.35,true),volley("bateria_de_cohetes","Bombardeo de la Grieta","FIREWORK",6,1,300,28,damage*1.65,true))){
   if(attacks.size()<24&&attacks.asList().stream().noneMatch(existing->existing.getAsJsonObject().get("id").equals(row.get("id"))))attacks.add(row);
  }
 }
}
