package dev.cazajefes;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import dev.cazajefes.ai.BossProfile;

final class BossFamilyAttacks {
    private BossFamilyAttacks(){}

    static JsonObject withDefaults(BossCatalog.Definition boss,boolean aquatic){
        var original=boss.custom().ai();
        var config=original==null?BossProfile.defaults(boss.custom().damage(),aquatic):original.deepCopy();
        // Merge missing cadence controls without replacing custom attacks, items or damage.
        BossTuning.merge(config,"melee",BossDifficulty.meleeDefaults(boss.tier(),boss.mini()));

        var attacks=config.has("attacks")?config.getAsJsonArray("attacks")
            :BossProfile.defaults(boss.custom().damage(),aquatic).getAsJsonArray("attacks");
        var magnet=spec("magnetismo","Magnetismo","MAGNETISM",0);magnet.addProperty("radius",30);magnet.addProperty("cooldownTicks",400);magnet.addProperty("warningTicks",40);magnet.addProperty("weight",10);add(attacks,magnet);config.add("attacks",attacks);
        if(SkeletonCombat.archer(boss.entityType()))SkeletonCombatProfile.complete(config,boss.custom().damage());
        if(boss.entityType()==org.bukkit.entity.EntityType.RAVAGER){var ram=spec("embestida_devastadora","Ariete de la Ruina","RAVAGER_CHARGE",boss.custom().damage()*1.35);ram.addProperty("cooldownTicks",160);ram.addProperty("warningTicks",20);ram.addProperty("radius",1.25);ram.addProperty("speed",.75);ram.addProperty("durationTicks",24);add(attacks,ram);}
        if(boss.entityType()==org.bukkit.entity.EntityType.BLAZE)BlazeCombatProfile.complete(config,boss.custom().damage());
        if(CrossbowCombatProfile.matches(boss))CrossbowCombatProfile.complete(config,boss.custom().damage());
        if(!boss.custom().options().legacyAttacks())return config;
        if(attacks.isEmpty())return config;
        double damage=boss.custom().damage();
        switch(boss.entityType()){
            case DROWNED -> {
                add(attacks,volley("arpon_de_la_fosa","Arpón de la Fosa","TRIDENT",3,1,9,damage*.85,0,true));
                var tide=spec("marea_de_arrastre","Marea de Arrastre","SHOCKWAVE",damage*1.1);
                tide.addProperty("radius",6);
                tide.addProperty("cooldownTicks",230);
                add(attacks,tide);
            }
            case PILLAGER -> {
                add(attacks,volley("andanada_del_saqueador","Andanada del Saqueador","ARROW",6,5,6,damage*.65,0,true));
                add(attacks,volley("bateria_de_cohetes","Batería de Cohetes","FIREWORK",6,1,12,damage*.85,3.5,true));
            }
            case SHULKER -> add(attacks,volley("orbita_del_umbral","Órbita del Umbral","SHULKER",5,4,5,8,0,true));
            case SKELETON, STRAY, BOGGED -> add(attacks,volley("triada_del_eclipse","Tríada del Eclipse","ARROW",1,3,5,damage,0,true));
            case EVOKER, ILLUSIONER, WITCH -> {
                add(attacks,volley("runas_de_entropia","Runas de Entropía","SPELL",3,1,9,damage,0,false));
                if(boss.entityType()==org.bukkit.entity.EntityType.EVOKER){
                    var storm=spec("juicio_de_las_seis_tormentas","Juicio de las Seis Tormentas","LIGHTNING_CHAIN",6);
                    storm.addProperty("radius",24);
                    storm.addProperty("minimumPhase",3);
                    add(attacks,storm);
                }
            }
            default -> {}
        }
        config.add("attacks",attacks);
        return config;
    }

    private static void add(JsonArray attacks,JsonObject spec){
        if(attacks.size()<24&&attacks.asList().stream().noneMatch(row->spec.get("id").equals(row.getAsJsonObject().get("id"))))
            attacks.add(spec);
    }

    private static JsonObject volley(String id,String name,String kind,int salvos,int shots,int interval,double damage,double area,boolean guided){
        var row=spec(id,name,"FAMILY_VOLLEY",damage);
        row.addProperty("projectile",kind);
        row.addProperty("salvos",salvos);
        row.addProperty("shots",shots);
        row.addProperty("intervalTicks",interval);
        row.addProperty("speed",kind.equals("SHULKER")?.75:1.8);
        row.addProperty("area",area);
        row.addProperty("guided",guided);
        return row;
    }

    private static JsonObject spec(String id,String name,String type,double damage){
        var row=new JsonObject();
        row.addProperty("id",id);
        row.addProperty("name",name);
        row.addProperty("type",type);
        row.addProperty("category","MIXED");
        row.addProperty("radius",.42);
        row.addProperty("weight",4);
        row.addProperty("damage",Math.min(500,damage));
        row.addProperty("cooldownTicks",260);
        row.addProperty("warningTicks",32);
        return row;
    }
}
