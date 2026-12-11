package dev.cazajefes;
import com.google.gson.JsonObject;
/** Validated per-boss knobs for pursuit and egg presentation. */
final class BossTuning {
 static JsonObject section(BossCatalog.Definition boss,String name){var root=boss.custom().options().json();return root.has(name)&&root.get(name).isJsonObject()?root.getAsJsonObject(name):new JsonObject();}
 static double number(JsonObject json,String key,double fallback,double min,double max){try{double value=json.has(key)?json.get(key).getAsDouble():fallback;return Double.isFinite(value)?Math.clamp(value,min,max):fallback;}catch(RuntimeException ex){return fallback;}}
 static boolean flag(JsonObject json,String key,boolean fallback){try{return json.has(key)?json.get(key).getAsBoolean():fallback;}catch(RuntimeException ex){return fallback;}}
 static org.bukkit.Color color(JsonObject json,String key,org.bukkit.Color fallback){try{return org.bukkit.Color.fromRGB(Integer.parseInt(json.get(key).getAsString().replace("#",""),16));}catch(RuntimeException invalid){return fallback;}}
 static JsonObject mobilityDefaults(){var j=new JsonObject();j.addProperty("pursueFlyingPlayers",false);j.addProperty("climbSpeed",.35);j.addProperty("climbRange",6);j.addProperty("waterWalking",true);j.addProperty("jumpHeight",1.45);j.addProperty("jumpCooldownTicks",12);j.addProperty("slimeHopHeight",1.05);j.addProperty("slimeHopPauseTicks",6);j.addProperty("escapeJumpHeight",6);j.addProperty("slimeSlideInCaves",true);j.addProperty("slimeCaveSpeedMultiplier",1.35);j.addProperty("caveRoofScan",12);return j;}
 static JsonObject eggDefaults(){return EggAuraSettings.defaults();}
 /** Add only missing options; keep every administrator override and attack definition. */
 static boolean complete(JsonObject document){
  boolean changed=false;
  if(!document.has("combat")){document.add("combat",new JsonObject());changed=true;}
  if(!document.get("combat").isJsonObject())return changed;
  var combat=document.getAsJsonObject("combat");
  for(String section:java.util.List.of("minionSupport","crossbowSupport"))if(combat.has(section)&&combat.get(section).isJsonObject()){
   var horde=combat.getAsJsonObject(section);if(number(horde,"populationRevision",0,0,10)<1){horde.addProperty("count",5);horde.addProperty("populationRevision",1);changed=true;}
  }
  changed|=merge(combat,"mobility",mobilityDefaults());
  changed|=merge(combat,"auraSpacing",AuraSpacing.defaults());
  changed|=merge(combat,"hatching",HatchSettings.defaults());
  if(combat.has("eggParticles")&&combat.get("eggParticles").isJsonObject()){
   var old=combat.getAsJsonObject("eggParticles");
   if(!old.has("shape")&&old.has("radii")){old.addProperty("radius",EggAuraSettings.read(old.deepCopy().getAsJsonObject()).radii().get(2));
    try{old.addProperty("radius",old.getAsJsonArray("radii").get(2).getAsDouble());}catch(RuntimeException ignored){}
    old.addProperty("shape","SPHERE");changed=true;
   }
   if(!old.has("radii")&&old.has("points")&&number(old,"points",48,24,64)==32){old.addProperty("points",48);changed=true;}
  }
  changed|=merge(combat,"eggParticles",eggDefaults());
  changed|=merge(combat,"opportunities",OpportunityRules.defaults());
  changed|=merge(combat,"telegraph",TelegraphSettings.defaults());
  changed|=merge(combat,"hitReaction",RecoilSettings.defaults());var death=new JsonObject();death.addProperty("audienceRadius",64);changed|=merge(combat,"deathVisuals",death);
  changed|=merge(combat,"excavation",BreachSettings.defaults());
  changed|=merge(combat,"axeThrow",AxeThrowSettings.defaults());
  changed|=merge(combat,"crossbowSupport",SupportHordeSettings.defaults());
  changed|=merge(combat,"minionSupport",SupportHordeSettings.defaults());
  BossCatalog.Tier tier=BossCatalog.Tier.COMMON;boolean mini=true;org.bukkit.entity.EntityType entity=org.bukkit.entity.EntityType.ZOMBIE;
  try{if(document.has("tier"))tier=BossCatalog.Tier.valueOf(document.get("tier").getAsString());
      if(document.has("mini"))mini=document.get("mini").getAsBoolean();
      if(document.has("entity"))entity=org.bukkit.entity.EntityType.valueOf(document.get("entity").getAsString());
  }catch(RuntimeException invalid){/* Catalog validation handles malformed identities. */}
  changed|=merge(combat,"packModel",PackModelSettings.defaults(BossStyle.of(entity).name().toLowerCase(java.util.Locale.ROOT)));
  if(entity==org.bukkit.entity.EntityType.RAVAGER){var excavation=combat.getAsJsonObject("excavation");if(number(excavation,"ramRevision",0,0,10)<1){excavation.addProperty("onlyInCaves",false);excavation.addProperty("ramRevision",1);changed=true;}}
  if(entity==org.bukkit.entity.EntityType.SHULKER)changed|=merge(combat,"shulkerShell",ShulkerShellSettings.defaults());
  if(entity==org.bukkit.entity.EntityType.ARMADILLO)changed|=merge(combat,"armadilloShell",ArmadilloShellSettings.defaults());
  changed|=merge(combat,"difficulty",BossDifficulty.defaults(tier,mini));
  changed|=merge(combat,"specialWeaponLoot",SpecialWeaponLoot.defaults(entity,tier,mini));
  if(!document.has("ai")){document.add("ai",new JsonObject());changed=true;}
  if(document.get("ai").isJsonObject()){
   var ai=document.getAsJsonObject("ai");changed|=merge(ai,"melee",BossDifficulty.meleeDefaults(tier,mini));
   if(number(ai,"pressureRevision",0,0,10)<1){var melee=ai.getAsJsonObject("melee");melee.addProperty("intervalTicks",10);melee.addProperty("warningTicks",1);melee.addProperty("duringMobileSpecials",true);melee.addProperty("comboIntervalTicks",10);ai.addProperty("basicRecoveryTicks",1);ai.addProperty("pressureRevision",1);changed=true;}
   if(SkeletonCombat.archer(entity)){
    var settings=new JsonObject();settings.addProperty("focusedRotation",true);changed|=merge(combat,"skeletonCombat",settings);
    var skeleton=combat.getAsJsonObject("skeletonCombat");if(number(skeleton,"revision",0,0,10)<1){ai.add("rangedMeleeSwap",SkeletonCombatProfile.swap());skeleton.addProperty("revision",1);changed=true;}
    int previous=ai.has("attacks")?ai.getAsJsonArray("attacks").size():0;SkeletonCombatProfile.complete(ai,number(document,"damage",tier.damage,1,500));changed|=ai.getAsJsonArray("attacks").size()!=previous;
   }
   if(entity==org.bukkit.entity.EntityType.BLAZE){
    var settings=new JsonObject();settings.addProperty("focusedRotation",true);changed|=merge(combat,"blazeCombat",settings);
    var flying=new JsonObject();flying.addProperty("flightHoverHeight",2.5);changed|=merge(combat,"mobility",flying);
    int previous=ai.has("attacks")?ai.getAsJsonArray("attacks").size():0;BlazeCombatProfile.complete(ai,number(document,"damage",tier.damage,1,500));changed|=ai.getAsJsonArray("attacks").size()!=previous;
   }
   if(entity==org.bukkit.entity.EntityType.PILLAGER){
    var settings=new JsonObject();settings.addProperty("focusedRotation",true);changed|=merge(combat,"crossbowCombat",settings);
    int previous=ai.has("attacks")?ai.getAsJsonArray("attacks").size():0;
    CrossbowCombatProfile.complete(ai,number(document,"damage",tier.damage,1,500));changed|=ai.getAsJsonArray("attacks").size()!=previous;
    if(!ai.has("basicRecoveryTicks")){ai.addProperty("basicRecoveryTicks",2);changed=true;}
    if(!ai.has("specialRecoveryTicks")){ai.addProperty("specialRecoveryTicks",30);changed=true;}
   }
  }
  return changed;
 }
 static boolean merge(JsonObject parent,String name,JsonObject defaults){
  if(!parent.has(name)){parent.add(name,defaults.deepCopy());return true;}
  if(!parent.get(name).isJsonObject())return false;
  boolean changed=false;var target=parent.getAsJsonObject(name);
  for(var entry:defaults.entrySet())if(!target.has(entry.getKey())){target.add(entry.getKey(),entry.getValue().deepCopy());changed=true;}
  return changed;
 }
}
