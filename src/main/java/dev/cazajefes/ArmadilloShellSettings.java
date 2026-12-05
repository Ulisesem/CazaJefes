package dev.cazajefes;
import com.google.gson.JsonObject;
record ArmadilloShellSettings(long cooldown,long duration,double incoming,double healing,double maximumHeal){
 static ArmadilloShellSettings read(JsonObject json){long duration=(long)BossTuning.number(json,"durationMillis",5000,1000,5000);return new ArmadilloShellSettings(Math.max(duration+1000,(long)BossTuning.number(json,"cooldownMillis",15000,6000,120000)),duration,BossTuning.number(json,"incomingMultiplier",.65,.2,1),BossTuning.number(json,"healFraction",.005,0,.03),BossTuning.number(json,"maximumHeal",8,0,20));}
 static JsonObject defaults(){JsonObject j=new JsonObject();j.addProperty("cooldownMillis",15000);j.addProperty("durationMillis",5000);j.addProperty("incomingMultiplier",.65);j.addProperty("healFraction",.005);j.addProperty("maximumHeal",8);return j;}
}
