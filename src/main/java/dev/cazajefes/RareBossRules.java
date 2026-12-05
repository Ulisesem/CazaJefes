package dev.cazajefes;

/** The same debuff has an explicit meaning for the custom movement/combat engine. */
final class RareBossRules {
 private RareBossRules(){}
 static double speed(int haste,int slow,boolean nausea){
  double factor=(1+.2*Math.max(0,haste))*(1-Math.min(.85,.15*Math.max(0,slow)));
  return Math.max(.1,factor*(nausea?1-RareBalance.bossNumber("nauseaSpeedReduction",.15,0,.8):1));
 }
 static double outgoing(int weakness,boolean blind){
  return Math.max(.2,(1-Math.min(.7,RareBalance.bossNumber("weaknessReductionPerLevel",.12,0,.5)*Math.max(0,weakness)))
   *(blind?1-RareBalance.bossNumber("blindnessDamageReduction",.15,0,.8):1));
 }
 static double guardBonus(double bonus,int level){return Math.max(0,bonus)*(1-Math.min(.8,RareBalance.damage("piel_adamantina",.1*Math.max(0,Math.min(4,level)))));}
 static double dot(int amplifier){return Math.min(3,RareBalance.bossNumber("damageOverTimePerLevel",.75,0,3)*(1+Math.max(0,Math.min(3,amplifier))));}
}
