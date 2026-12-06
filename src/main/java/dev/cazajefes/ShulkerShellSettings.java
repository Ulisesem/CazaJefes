package dev.cazajefes;
import com.google.gson.JsonObject;
record ShulkerShellSettings(boolean enabled,long cooldown,long duration,double healing){
 static ShulkerShellSettings read(JsonObject j){return new ShulkerShellSettings(BossTuning.flag(j,"enabled",true),(long)BossTuning.number(j,"cooldownTicks",500,100,72000)*50,(long)BossTuning.number(j,"durationTicks",60,10,100)*50,BossTuning.number(j,"healingPercent",.05,0,.1));}
 static JsonObject defaults(){var j=new JsonObject();j.addProperty("enabled",true);j.addProperty("cooldownTicks",500);j.addProperty("durationTicks",60);j.addProperty("healingPercent",.05);return j;}
}
