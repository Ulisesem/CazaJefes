package dev.cazajefes;
import com.google.gson.JsonObject;
record RecoilSettings(boolean enabled,double horizontal,double vertical,double enchantBonus,double damageScale,double maximum,int recovery){
 static RecoilSettings read(JsonObject j){return new RecoilSettings(BossTuning.flag(j,"enabled",true),BossTuning.number(j,"horizontal",.36,.1,1),BossTuning.number(j,"vertical",.18,.05,.5),BossTuning.number(j,"enchantBonus",.12,0,.3),BossTuning.number(j,"damageScale",.005,0,.03),BossTuning.number(j,"maximumHorizontal",1.2,.3,2),(int)BossTuning.number(j,"recoveryTicks",6,2,12));}
 double force(double damage,int enchantment,boolean sprinting){return Math.min(maximum,horizontal+Math.min(.25,Math.max(0,damage)*damageScale)+Math.min(5,Math.max(0,enchantment))*enchantBonus+(sprinting?.08:0));}
 static JsonObject defaults(){var j=new JsonObject();j.addProperty("enabled",true);j.addProperty("horizontal",.36);j.addProperty("vertical",.18);j.addProperty("enchantBonus",.12);j.addProperty("damageScale",.005);j.addProperty("maximumHorizontal",1.2);j.addProperty("recoveryTicks",6);return j;}
}
