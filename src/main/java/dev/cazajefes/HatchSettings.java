package dev.cazajefes;
import com.google.gson.JsonObject;
record HatchSettings(int searchRadius,int maxCandidates,boolean allowClearing){
 static HatchSettings read(JsonObject j){return new HatchSettings((int)BossTuning.number(j,"searchRadius",6,1,8),(int)BossTuning.number(j,"maxCandidates",128,16,256),BossTuning.flag(j,"allowClearing",true));}
 static JsonObject defaults(){var j=new JsonObject();j.addProperty("searchRadius",6);j.addProperty("maxCandidates",128);j.addProperty("allowClearing",true);j.addProperty("compactFallback",true);j.addProperty("minimumScale",.25);return j;}
}
