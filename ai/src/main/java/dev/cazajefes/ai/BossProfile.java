package dev.cazajefes.ai;

import com.google.gson.JsonObject;
import dev.cazajefes.ai.attack.LinearProjectileAttack;
import dev.cazajefes.ai.attack.MeteoriteAoEAttack;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;

public record BossProfile(double speed,double gravity,double detectionRange,int globalCooldown,int basicRecovery,int specialRecovery,
                          boolean aquatic,CombatStyle.Tactics tactics,List<BossAttack> attacks,
                          RangedMeleeSwap.Config rangedMeleeSwap,
                          BossMagnetism.Config magnetism,MeleeSettings melee) {
    public BossProfile {
        attacks=List.copyOf(attacks);
    }

    public BossProfile(double speed,double gravity,double detectionRange,int globalCooldown,int basicRecovery,int specialRecovery,
                       boolean aquatic,CombatStyle.Tactics tactics,List<BossAttack> attacks,
                       RangedMeleeSwap.Config rangedMeleeSwap,BossMagnetism.Config magnetism) {
        this(speed,gravity,detectionRange,globalCooldown,basicRecovery,specialRecovery,aquatic,tactics,attacks,
            rangedMeleeSwap,magnetism,new MeleeSettings(10,1,true));
    }

    public static BossProfile read(JsonObject json,double baseDamage,boolean aquatic) {
        return read(json,baseDamage,aquatic,aquatic?CombatStyle.AQUATIC:CombatStyle.BRAWLER);
    }

    public static BossProfile read(JsonObject json,double baseDamage,boolean aquatic,CombatStyle defaultStyle) {
        if(json==null)json=defaults(baseDamage,aquatic);
        double speed=number(json,"speed",.29,.02,1);
        double gravity=number(json,"gravity",.08,0,.35);
        double range=number(json,"detectionRange",60,3,60);
        int gcd=integer(json,"globalCooldownTicks",18,1,600);
        int basicRecovery=integer(json,"basicRecoveryTicks",8,1,100);
        int specialRecovery=integer(json,"specialRecoveryTicks",55,10,600);
        var melee=MeleeSettings.read(json);
        var entries=new ArrayList<BossAttack>();
        {
            var attacks=json.has("attacks")?json.getAsJsonArray("attacks"):defaults(baseDamage,aquatic).getAsJsonArray("attacks");
            if(attacks.size()>24)throw new IllegalArgumentException("máximo 24 ataques");
            var ids=new HashSet<String>();
            for(var element:attacks){
                var row=element.getAsJsonObject();
                String id=text(row,"id","");
                if(!ids.add(id))throw new IllegalArgumentException("ataque duplicado: "+id);
                String name=text(row,"name",id);
                var category=AttackCategory.valueOf(text(row,"category","MIXED"));
                int weight=integer(row,"weight",1,0,10000);
                long cooldown=integer(row,"cooldownTicks",120,1,72000);
                int warn=integer(row,"warningTicks",25,1,200);
                double radius=number(row,"radius",2,0,60);
                double damage=number(row,"damage",Math.min(baseDamage,500),0,500);
                entries.add(switch(text(row,"type","")){
                    case "RAVAGER_CHARGE" -> new dev.cazajefes.ai.attack.RavagerChargeAttack(id,name,weight,cooldown,radius,damage,warn,number(row,"speed",.75,.2,1.2),integer(row,"durationTicks",24,8,40));
                    case "FAMILY_VOLLEY" -> new dev.cazajefes.ai.attack.FamilyVolleyAttack(id,name,category,weight,cooldown,
                        radius,damage,warn,dev.cazajefes.ai.visual.BossVisuals.Projectile.valueOf(text(row,"projectile","ARROW")),
                        integer(row,"salvos",3,1,9),integer(row,"shots",3,1,32),integer(row,"intervalTicks",8,3,40),
                        number(row,"speed",1.6,.1,4),number(row,"area",0,0,8),row.has("guided")&&row.get("guided").getAsBoolean(),
                        !row.has("special")||row.get("special").getAsBoolean(),number(row,"maxRange",30,3,60));
                    case "LIGHTNING_CHAIN" -> new dev.cazajefes.ai.attack.LightningChainAttack(id,name,category,weight,cooldown,
                        radius,damage,warn,integer(row,"strikes",6,1,9),integer(row,"intervalTicks",20,5,60),integer(row,"minimumPhase",1,1,3));
                    case "MAGNETISM" -> new dev.cazajefes.ai.attack.MagnetismAttack(id,name,weight,cooldown,radius,warn);
                    case "SHOCKWAVE" -> new dev.cazajefes.ai.attack.ShockwaveAttack(id,name,weight,cooldown,radius,damage,warn);
                    case "FAULT_LINE" -> new dev.cazajefes.ai.attack.FaultLineAttack(id,name,weight,cooldown,radius,damage,warn);
                    case "MELEE_SWEEP" -> new dev.cazajefes.ai.attack.MeleeSweep(id,name,category,weight,
                        melee.intervalTicks(),radius,damage,melee.warningTicks());
                    case "LINEAR_PROJECTILE" -> new LinearProjectileAttack(id,name,category,weight,cooldown,
                        radius,damage,warn,number(row,"speed",1.4,.1,4),integer(row,"lifetimeTicks",30,1,100));
                    case "METEORITE_AOE" -> new MeteoriteAoEAttack(id,name,category,weight,cooldown,radius,damage,warn,
                        number(row,"height",10,2,24),number(row,"speed",.85,.1,3),
                        text(row,"material","MAGMA_BLOCK"),text(row,"texture",""),
                        number(row,"showerRadius",20,0,24),integer(row,"durationTicks",200,1,300),
                        integer(row,"intervalTicks",10,5,60));
                    default -> throw new IllegalArgumentException("tipo de ataque desconocido: "+id);
                });
            }
        }
        if(!entries.isEmpty()&&entries.size()<24&&!(json.has("disableDefaultFaultLine")&&json.get("disableDefaultFaultLine").getAsBoolean())
            &&entries.stream().noneMatch(attack->attack instanceof dev.cazajefes.ai.attack.FaultLineAttack||attack.id().equals("falla_del_terreno"))){
            entries.add(new dev.cazajefes.ai.attack.FaultLineAttack("falla_del_terreno","Falla del Terreno",12,50,12,
                Math.min(baseDamage*.9,500),16));
        }
        if(!entries.isEmpty()&&entries.size()<24&&!(json.has("disableDefaultShockwave")&&json.get("disableDefaultShockwave").getAsBoolean())
            &&entries.stream().noneMatch(attack->attack instanceof dev.cazajefes.ai.attack.ShockwaveAttack||attack.id().equals("pulso_de_fractura"))){
            entries.add(new dev.cazajefes.ai.attack.ShockwaveAttack("pulso_de_fractura","Pulso de Fractura",4,40,7,
                Math.min(baseDamage*1.2,500),14));
        }
        var config=json.has("tactics")?json.getAsJsonObject("tactics"):new JsonObject();
        String styleName=text(config,"style","AUTO");
        var style=styleName.equalsIgnoreCase("AUTO")?defaultStyle
            :CombatStyle.valueOf(styleName.toUpperCase(java.util.Locale.ROOT));
        double far=number(config,"preferredMax",Math.min(style.far,range),.5,range);
        double near=number(config,"preferredMin",Math.min(style.near,far),0,far);
        double orbit=number(config,"orbitSpeed",style.orbit,0,1);
        boolean mobile=config.has("mobileWindup")?config.get("mobileWindup").getAsBoolean():style.mobileWindup;
        var tactics=new CombatStyle.Tactics(style,near,far,orbit,mobile);
        var swapConfig=RangedMeleeSwap.readConfig(json);
        var magnetismConfig=BossMagnetism.readConfig(json);
        return new BossProfile(speed,gravity,range,gcd,basicRecovery,specialRecovery,json.has("aquatic")?json.get("aquatic").getAsBoolean():aquatic,tactics,entries,swapConfig,magnetismConfig,melee);
    }

    public static JsonObject defaults(double baseDamage,boolean aquatic){
        var json=new JsonObject();
        json.addProperty("speed",aquatic?.32:.29);
        json.addProperty("gravity",.08);
        json.addProperty("detectionRange",60);
        json.addProperty("globalCooldownTicks",5);
        json.addProperty("basicRecoveryTicks",2);
        json.addProperty("specialRecoveryTicks",15);
        json.addProperty("aquatic",aquatic);
        json.add("equipment",new JsonObject());
        var attacks=new com.google.gson.JsonArray();
        attacks.add(defaultAttack("golpe_cercano","Ruptura de Guardia","MELEE_SWEEP","SHORT_RANGE",6,12,8,3,baseDamage));
        var shot=defaultAttack("descarga_media","Descarga de la Grieta","LINEAR_PROJECTILE","MID_RANGE",6,20,12,.45,baseDamage*.85);
        shot.addProperty("speed",1.65);
        shot.addProperty("lifetimeTicks",30);
        attacks.add(shot);
        var meteor=defaultAttack("meteoro","Meteorito de la Grieta","METEORITE_AOE","MID_RANGE",2,60,20,4,baseDamage*1.25);
        meteor.addProperty("height",10);
        meteor.addProperty("speed",.85);
        meteor.addProperty("material","MAGMA_BLOCK");
        attacks.add(meteor);
        var far=defaultAttack("meteoro_distante","Lluvia Incandescente","METEORITE_AOE","LONG_RANGE",2,70,25,4.5,baseDamage*1.35);
        far.addProperty("height",12);
        far.addProperty("speed",1);
        far.addProperty("material","MAGMA_BLOCK");
        far.addProperty("showerRadius",20);
        far.addProperty("durationTicks",200);
        far.addProperty("intervalTicks",10);
        attacks.add(far);
        json.add("attacks",attacks);
        return json;
    }

    private static JsonObject defaultAttack(String id,String name,String type,String category,
        int weight,int cooldown,int warning,double radius,double damage){
        var row=new JsonObject();
        row.addProperty("id",id);
        row.addProperty("name",name);
        row.addProperty("type",type);
        row.addProperty("category",category);
        row.addProperty("weight",weight);
        row.addProperty("cooldownTicks",cooldown);
        row.addProperty("warningTicks",warning);
        row.addProperty("radius",radius);
        row.addProperty("damage",Math.clamp(damage,0,500));
        return row;
    }

    private static int integer(JsonObject json,String key,int fallback,int min,int max){
        double n=number(json,key,fallback,min,max);
        if(n!=Math.rint(n))throw new IllegalArgumentException(key+" requiere entero");
        return (int)n;
    }

    private static double number(JsonObject json,String key,double fallback,double min,double max){
        if(!json.has(key))return fallback;
        var value=json.get(key);
        if(!value.isJsonPrimitive()||!value.getAsJsonPrimitive().isNumber())throw new IllegalArgumentException(key+" requiere número");
        double n=value.getAsDouble();
        if(!Double.isFinite(n)||n<min||n>max)throw new IllegalArgumentException(key+" fuera de rango");
        return n;
    }

    private static String text(JsonObject json,String key,String fallback){
        return json.has(key)?json.get(key).getAsString():fallback;
    }
}
