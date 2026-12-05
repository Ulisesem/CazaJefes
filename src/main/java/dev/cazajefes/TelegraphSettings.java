package dev.cazajefes;
import com.google.gson.JsonObject;
import org.bukkit.Color;
import org.bukkit.entity.EntityType;
/** Family colors and ground shapes distinguish danger cues from mint vulnerability rings. */
record TelegraphSettings(boolean enabled,Color color,int linePoints,int groundPoints,float size,double radiusScale){
 static Color familyColor(EntityType type){return switch(OpportunityRules.family(type)){case MAGE->Color.fromRGB(193,115,255);case AQUATIC->Color.fromRGB(55,215,255);case FLYING->Color.fromRGB(255,210,90);case RANGED->Color.fromRGB(255,175,65);case MELEE->Color.fromRGB(255,105,90);};}
 static TelegraphSettings read(JsonObject json,EntityType type){return new TelegraphSettings(BossTuning.flag(json,"enabled",true),BossTuning.color(json,"chargeColor",familyColor(type)),(int)BossTuning.number(json,"linePoints",12,6,24),(int)BossTuning.number(json,"groundPoints",18,12,32),(float)BossTuning.number(json,"particleSize",.6,.3,1.5),BossTuning.number(json,"radiusScale",1,.5,2));}
 static double[] point(OpportunityRules.Family family,int index,int count,double radius){int sides=switch(family){case MAGE->6;case RANGED->4;case FLYING->3;default->0;};double angle=index*2*Math.PI/count;if(sides==0)return new double[]{radius*Math.cos(angle),radius*Math.sin(angle)};double segment=(double)index*sides/count;int edge=(int)segment;double t=segment-edge,a=edge*2*Math.PI/sides,b=(edge+1)*2*Math.PI/sides;return new double[]{radius*((1-t)*Math.cos(a)+t*Math.cos(b)),radius*((1-t)*Math.sin(a)+t*Math.sin(b))};}
 static JsonObject defaults(){JsonObject value=new JsonObject();value.addProperty("enabled",true);value.addProperty("chargeColor","AUTO");value.addProperty("linePoints",12);value.addProperty("groundPoints",18);value.addProperty("particleSize",.6);value.addProperty("radiusScale",1);return value;}
}
