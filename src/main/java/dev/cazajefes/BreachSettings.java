package dev.cazajefes;
import com.google.gson.JsonObject;
record BreachSettings(int maximumBlocks,double lookAhead,double speed,boolean tnt,int cooldown,int fuse,double radius,double damage){
 static BreachSettings read(JsonObject j){int fuse=(int)BossTuning.number(j,"fuseTicks",30,20,100);return new BreachSettings((int)BossTuning.number(j,"maximumBlocks",96,16,192),BossTuning.number(j,"lookAhead",6,1,10),BossTuning.number(j,"pursuitSpeedMultiplier",1.25,1,2),BossTuning.flag(j,"tntEnabled",true),Math.max(fuse+20,(int)BossTuning.number(j,"tntCooldownTicks",160,40,1200)),fuse,BossTuning.number(j,"blastRadius",3,1,5),BossTuning.number(j,"playerDamage",6,1,12));}
 static JsonObject defaults(){var j=new JsonObject();j.addProperty("onlyInCaves",true);j.addProperty("maxTargetHeightDifference",.05);j.addProperty("roofScan",12);j.addProperty("maximumBlocks",96);j.addProperty("lookAhead",6);j.addProperty("pursuitSpeedMultiplier",1.25);j.addProperty("tntEnabled",true);j.addProperty("tntCooldownTicks",160);j.addProperty("fuseTicks",30);j.addProperty("blastRadius",3);j.addProperty("playerDamage",6);return j;}
}
