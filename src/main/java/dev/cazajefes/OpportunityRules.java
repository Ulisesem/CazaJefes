package dev.cazajefes;
import com.google.gson.JsonObject;
import org.bukkit.entity.EntityType;
record OpportunityRules(boolean enabled,int windowTicks,int cooldownTicks,int interruptHits,int coverTicks,int stunTicks,double bonus,double dodgeRadius){
 enum Family { MELEE, RANGED, MAGE, AQUATIC, FLYING }
 static Family family(EntityType type){return switch(type){case EVOKER,ILLUSIONER,WITCH->Family.MAGE;case PILLAGER,SKELETON,STRAY,BOGGED,BLAZE,GHAST,SHULKER->Family.RANGED;case DROWNED,GUARDIAN,ELDER_GUARDIAN,DOLPHIN,SQUID,GLOW_SQUID,AXOLOTL,TURTLE,COD,SALMON,PUFFERFISH,TROPICAL_FISH->Family.AQUATIC;case BEE,BAT,PHANTOM,VEX,ALLAY,PARROT->Family.FLYING;default->Family.MELEE;};}
 static OpportunityRules read(JsonObject json){return new OpportunityRules(BossTuning.flag(json,"enabled",true),(int)BossTuning.number(json,"windowTicks",60,10,200),Math.max((int)BossTuning.number(json,"cooldownTicks",160,60,2400),(int)BossTuning.number(json,"windowTicks",60,10,200)+20),(int)BossTuning.number(json,"interruptHits",3,2,20),(int)BossTuning.number(json,"coverTicks",10,5,80),(int)BossTuning.number(json,"stunTicks",15,0,60),BossTuning.number(json,"bonusDamage",.2,0,1),BossTuning.number(json,"dodgeRadius",3.5,2,12));}
 static JsonObject defaults(){JsonObject value=new JsonObject();value.addProperty("enabled",true);value.addProperty("windowTicks",60);value.addProperty("cooldownTicks",160);value.addProperty("interruptHits",3);value.addProperty("coverTicks",10);value.addProperty("stunTicks",15);value.addProperty("bonusDamage",.2);value.addProperty("dodgeRadius",3.5);return value;}
}
