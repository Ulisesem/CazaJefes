package dev.cazajefes;
import com.google.gson.*;
final class BlazeCombatProfile {
 static void complete(JsonObject ai,double damage){
  if(!ai.has("attacks"))ai.add("attacks",new JsonArray());var attacks=ai.getAsJsonArray("attacks");
  var single=CrossbowCombatProfile.volley("bola_de_fuego","Brasa del Inferno","SPELL",1,1,18,4,damage*.65,false);
  var volley=CrossbowCombatProfile.volley("rafaga_ignea","Tríada del Inferno","SPELL",3,1,120,18,damage*.85,true);
  for(var row:java.util.List.of(single,volley)){row.addProperty("speed",1.4);row.addProperty("guided",false);row.addProperty("maxRange",40);row.addProperty("intervalTicks",6);if(attacks.size()<24&&attacks.asList().stream().noneMatch(e->e.getAsJsonObject().get("id").equals(row.get("id"))))attacks.add(row);}
 }
}
