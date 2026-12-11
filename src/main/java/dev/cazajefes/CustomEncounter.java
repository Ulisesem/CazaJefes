package dev.cazajefes;

import com.google.gson.JsonElement;
import dev.cazajefes.ai.BossAttack;
import dev.cazajefes.ai.BossEnvironment;
import dev.cazajefes.ai.BossProfile;
import dev.cazajefes.ai.CustomBoss;
import dev.cazajefes.ai.KinematicBoss;
import dev.cazajefes.ai.visual.BossVisuals;
import dev.cazajefes.ai.visual.PacketBossVisuals;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Registry;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;

final class CustomEncounter implements BossEnvironment {
    private final CazaJefesPlugin plugin;
    private final dev.cazajefes.ai.BossManager loop;
    private final BossDisplacement displacement;
    private final CavePassages caves;
    private final BossVisuals visuals;
    private final Map<UUID,CaveSample> caveSamples=new HashMap<>();
    private record CaveSample(long tick,boolean covered){}
    private final Map<String,BossProfile> profiles=new HashMap<>();
    private final Map<UUID,Boolean> nextRockets=new HashMap<>();
    private final Map<UUID,BossStages> stages=new HashMap<>();

    CustomEncounter(CazaJefesPlugin plugin){
        this.plugin=plugin;
        this.visuals=new PacketBossVisuals(player->plugin.visualPack.ready(player),VisualPackItems::meteor);
        this.displacement=new BossDisplacement(plugin);
        this.caves=new CavePassages(plugin);
        for(var definition:BossCatalog.all()){
            profiles.put(definition.id(),read(definition));
        }
        loop=new dev.cazajefes.ai.BossManager(plugin);
    }

    private BossProfile read(BossCatalog.Definition definition){
        boolean aquatic=AquaticCombat.aquatic(definition.entityType());
        var style=defaultStyle(definition.entityType(),aquatic);
        try{
            return BossProfile.read(BossFamilyAttacks.withDefaults(definition,aquatic),definition.custom().damage(),aquatic,style);
        }catch(RuntimeException invalid){
            plugin.getLogger().warning("IA "+definition.id()+": "+invalid.getMessage()+". Se usan sus ataques base.");
            return BossProfile.read(null,definition.custom().damage(),aquatic,style);
        }
    }

    private static dev.cazajefes.ai.CombatStyle defaultStyle(org.bukkit.entity.EntityType type,boolean aquatic){
        if(aquatic)return dev.cazajefes.ai.CombatStyle.AQUATIC;
        return switch(type){
            case EVOKER, ILLUSIONER, WITCH, GHAST, SHULKER -> dev.cazajefes.ai.CombatStyle.ARTILLERY;
            case SKELETON, STRAY, BOGGED, WITHER_SKELETON, PILLAGER, BLAZE, BREEZE -> dev.cazajefes.ai.CombatStyle.RANGED;
            case SPIDER, CAVE_SPIDER, FOX, BEE, VEX, PHANTOM, ENDERMAN -> dev.cazajefes.ai.CombatStyle.SKIRMISHER;
            default -> dev.cazajefes.ai.CombatStyle.BRAWLER;
        };
    }

    BossProfile profile(BossCatalog.Definition definition){return profiles.computeIfAbsent(definition.id(),id->read(definition));}

    void attach(LivingEntity body,BossCatalog.Definition definition){
        remove(body.getUniqueId());
        equip(body,definition);
        if(body instanceof org.bukkit.entity.Mob mob)mob.setAggressive(true);
        if(body instanceof org.bukkit.entity.Shulker shulker)shulker.setPeek(1);
        stages.put(body.getUniqueId(),new BossStages(body,definition,plugin.languages));
        loop.add(new KinematicBoss(body,profile(definition),this));
        plugin.visualPack.attach(body,definition);
    }

    void remove(UUID uuid){
        loop.remove(uuid);
        plugin.visualPack.remove(uuid);
        caveSamples.remove(uuid);nextRockets.remove(uuid);
        stages.remove(uuid);
        displacement.remove(uuid);
        caves.release(uuid);
        plugin.species.remove(uuid);
        plugin.abilities.clearCentral(uuid);
    }

    boolean owns(LivingEntity entity){return loop.owns(entity.getUniqueId());}

    dev.cazajefes.ai.CustomBoss active(UUID id){return loop.get(id);}

    void interrupt(LivingEntity body,int ticks){var boss=loop.get(body.getUniqueId());if(boss!=null)boss.stun(ticks);}
    boolean special(LivingEntity body,String id){var boss=loop.get(body.getUniqueId());return boss!=null&&boss.profile().attacks().stream().anyMatch(attack->attack.id().equals(id)&&attack.special());}
    double attackRadius(LivingEntity body,String id,double fallback){var boss=loop.get(body.getUniqueId());return boss==null?fallback:boss.profile().attacks().stream().filter(attack->attack.id().equals(id)).mapToDouble(dev.cazajefes.ai.BossAttack::radius).findFirst().orElse(fallback);}
    void reserveBreach(LivingEntity entity,int ticks){var boss=loop.get(entity.getUniqueId());if(boss!=null)boss.holdSpecial(ticks);}
    boolean pursuing(LivingEntity entity){var boss=loop.get(entity.getUniqueId());return boss!=null&&boss.state()==dev.cazajefes.ai.BossState.MOVING;}

    boolean attacking(LivingEntity entity){
        var boss=loop.get(entity.getUniqueId());
        return boss!=null&&boss.state()==dev.cazajefes.ai.BossState.ATTACKING;
    }

    boolean recoil(org.bukkit.entity.Entity entity,org.bukkit.util.Vector velocity,int recovery){if(!(loop.get(entity.getUniqueId()) instanceof KinematicBoss boss))return false;boss.recoil(velocity,recovery);return true;}
    boolean push(org.bukkit.entity.Entity entity,org.bukkit.util.Vector velocity){
        if(!(loop.get(entity.getUniqueId()) instanceof KinematicBoss boss))return false;
        displacement.remove(entity.getUniqueId());
        boss.push(velocity);
        return true;
    }

    void stop(){nextRockets.clear();caveSamples.clear();loop.stop();stages.clear();displacement.clear();caves.stop();}

    @Override public double flightHoverHeight(CustomBoss boss){var d=definition(boss);return boss.body().getType()==org.bukkit.entity.EntityType.BLAZE?BossTuning.number(d==null?new com.google.gson.JsonObject():BossTuning.section(d,"mobility"),"flightHoverHeight",2.5,.5,6):0;}
    @Override public double escapeJumpHeight(CustomBoss boss){var d=definition(boss);return d==null?6:BossTuning.number(BossTuning.section(d,"mobility"),"escapeJumpHeight",6,0,6);}
    @Override public double caveSlideSpeed(CustomBoss boss){var d=definition(boss);return d==null?1.35:BossTuning.number(BossTuning.section(d,"mobility"),"slimeCaveSpeedMultiplier",1.35,1,2);}
    @Override public boolean caveSliding(CustomBoss boss){
        if(!(boss.body() instanceof org.bukkit.entity.Slime))return false;
        var d=definition(boss);var config=d==null?new com.google.gson.JsonObject():BossTuning.section(d,"mobility");
        if(!BossTuning.flag(config,"slimeSlideInCaves",true))return false;
        long tick=org.bukkit.Bukkit.getCurrentTick();var id=boss.body().getUniqueId();var cached=caveSamples.get(id);
        if(cached!=null&&tick-cached.tick()<10)return cached.covered();
        boolean covered=RoofCover.covered(boss.body().getLocation().add(0,boss.body().getHeight(),0),(int)BossTuning.number(config,"caveRoofScan",12,3,24));
        caveSamples.put(id,new CaveSample(tick,covered));return covered;
    }
    @Override public double jumpHeight(CustomBoss boss){var d=definition(boss);return d==null?1.45:BossTuning.number(BossTuning.section(d,"mobility"),"jumpHeight",1.45,0,3);}
    @Override public int jumpCooldown(CustomBoss boss){var d=definition(boss);return d==null?12:(int)BossTuning.number(BossTuning.section(d,"mobility"),"jumpCooldownTicks",12,4,60);}
    @Override public double hopHeight(CustomBoss boss){var d=definition(boss);return d==null?1.05:BossTuning.number(BossTuning.section(d,"mobility"),"slimeHopHeight",1.05,.3,2);}
    @Override public int hopPause(CustomBoss boss){var d=definition(boss);return d==null?6:(int)BossTuning.number(BossTuning.section(d,"mobility"),"slimeHopPauseTicks",6,2,30);}
    @Override public void jumped(CustomBoss boss,boolean hopping){if(hopping)boss.body().getWorld().playSound(boss.body().getLocation(),boss.body().getType()==org.bukkit.entity.EntityType.MAGMA_CUBE?org.bukkit.Sound.ENTITY_MAGMA_CUBE_JUMP:org.bukkit.Sound.ENTITY_SLIME_JUMP,.55f,1.1f);}
    @Override public void landed(CustomBoss boss,boolean hopping){if(hopping)boss.body().getWorld().playSound(boss.body().getLocation(),org.bukkit.Sound.ENTITY_SLIME_SQUISH,.4f,.8f);}
    @Override public boolean pursueFlyingPlayers(CustomBoss boss){var d=definition(boss);return d!=null&&BossTuning.flag(BossTuning.section(d,"mobility"),"pursueFlyingPlayers",false);}
    @Override public double climbSpeed(CustomBoss boss){var d=definition(boss);return d==null?.35:BossTuning.number(BossTuning.section(d,"mobility"),"climbSpeed",.35,0,.6);}
    @Override public double climbRange(CustomBoss boss){var d=definition(boss);return d==null?6:BossTuning.number(BossTuning.section(d,"mobility"),"climbRange",6,0,12);}
    @Override public boolean waterWalking(CustomBoss boss){var d=definition(boss);return !boss.profile().aquatic()&&(d==null||BossTuning.flag(BossTuning.section(d,"mobility"),"waterWalking",true));}
    @Override public void afterMove(CustomBoss boss){if(boss.body() instanceof org.bukkit.entity.Shulker shulker)dev.cazajefes.ai.visual.ShulkerPose.apply(shulker,plugin.species.defending(shulker));}
    @Override public void weaponChanged(CustomBoss boss){dev.cazajefes.integration.PacketBridge.equipment(boss.body());}
    @Override public boolean weaponLocked(CustomBoss boss){return ThrownAxeHand.inUse(boss.body());}
    @Override public java.util.List<String> preferredAttacks(CustomBoss boss){var d=definition(boss);if(d!=null&&SkeletonCombat.archer(d.entityType()))return boss.meleeMode()?java.util.List.of():java.util.List.of("lluvia_osea","disparo_esqueletico");if(d!=null&&d.entityType()==org.bukkit.entity.EntityType.RAVAGER)return java.util.List.of("embestida_devastadora");if(d!=null&&d.entityType()==org.bukkit.entity.EntityType.BLAZE)return java.util.List.of("rafaga_ignea","bola_de_fuego");if(d==null||!CrossbowCombatProfile.matches(d))return java.util.List.of();return nextRockets.getOrDefault(boss.body().getUniqueId(),false)?java.util.List.of("bateria_de_cohetes","andanada_del_saqueador","disparo_ballesta"):java.util.List.of("andanada_del_saqueador","bateria_de_cohetes","disparo_ballesta");}
    @Override public boolean focusedRotation(CustomBoss boss){var d=definition(boss);return d!=null&&(SkeletonCombat.archer(d.entityType())&&BossTuning.flag(BossTuning.section(d,"skeletonCombat"),"focusedRotation",true)||CrossbowCombatProfile.matches(d)&&BossTuning.flag(BossTuning.section(d,"crossbowCombat"),"focusedRotation",true)||d.entityType()==org.bukkit.entity.EntityType.BLAZE&&BossTuning.flag(BossTuning.section(d,"blazeCombat"),"focusedRotation",true));}
    @Override public void volleyShot(CustomBoss boss,BossVisuals.Projectile kind,int salvo){visuals.swing(boss.body());boss.body().getWorld().playSound(boss.body().getLocation(),kind==BossVisuals.Projectile.SPELL?org.bukkit.Sound.ENTITY_BLAZE_SHOOT:kind==BossVisuals.Projectile.FIREWORK?org.bukkit.Sound.ENTITY_FIREWORK_ROCKET_LAUNCH:org.bukkit.Sound.ITEM_CROSSBOW_SHOOT,.85f,kind==BossVisuals.Projectile.FIREWORK?.8f:1.05f);}
    @Override public void chargeStep(CustomBoss boss,Location at){CosmeticFX.emit(org.bukkit.Particle.DUST,at.clone().add(0,.25,0),8,.7,.2,.7,0,new org.bukkit.Particle.DustOptions(org.bukkit.Color.fromRGB(140,105,65),.8f));}
    @Override public void projectileImpact(CustomBoss boss,Location at,BossVisuals.Projectile kind){if(kind!=BossVisuals.Projectile.FIREWORK)return;CosmeticFX.emit(org.bukkit.Particle.FIREWORK,at,28,.65,.65,.65,.12);CosmeticFX.emit(org.bukkit.Particle.EXPLOSION,at,1,0,0,0,0);at.getWorld().playSound(at,org.bukkit.Sound.ENTITY_FIREWORK_ROCKET_BLAST,1,.9f);}
    @Override public Player acquire(CustomBoss boss){
        double range=boss.profile().detectionRange();
        if(boss.profile().aquatic()&&boss.body().isInWater()){
            var swimmer=ThreatTable.pick(boss.body(),range,player->AquaticCombat.water(player.getLocation()));
            if(swimmer!=null)return swimmer;
        }
        return ThreatTable.pick(boss.body(),range,player->true);
    }

    @Override public boolean validTarget(CustomBoss boss,Player player){
        double range=boss.profile().detectionRange();
        return player!=null&&CombatGuard.eligible(player)&&player.getWorld()==boss.body().getWorld()
            &&player.getLocation().distanceSquared(boss.body().getLocation())<=range*range
            &&ArenaBoundary.allows(boss.body(),player.getLocation())&&PvpRelations.allowsAt(player.getLocation());
    }

    @Override public boolean mayMove(CustomBoss boss,Location destination){
        return destination.getWorld()==boss.body().getWorld()&&destination.getWorld().getWorldBorder().isInside(destination)&&PvpRelations.allowsAt(destination)
            &&ArenaBoundary.allows(boss.body(),destination);
    }

    @Override public boolean mayHit(CustomBoss boss,LivingEntity victim){
        var data=victim.getPersistentDataContainer();
        return victim.isValid()&&!victim.isDead()&&!victim.isInvulnerable()&&victim!=boss.body()
            &&!BossIntegrity.boss(victim)&&!data.has(new NamespacedKey("cazajefes","boss_minion"),PersistentDataType.BYTE)
            &&!data.has(new NamespacedKey("cazajefes","death_visual"),PersistentDataType.BYTE)
            &&(!(victim instanceof Player player)||CombatGuard.eligible(player)&&PvpRelations.allowsAt(player.getLocation()))
            &&ArenaBoundary.allows(boss.body(),victim.getLocation());
    }

    @Override public void damage(CustomBoss boss,LivingEntity victim,double damage){
        if(damage<=0||!mayHit(boss,victim))return;
        if(victim instanceof Player player)AbilityDamage.hit(player,boss.body(),damage,true);
        else victim.damage(damage,boss.body());
    }

    @Override public void meleeDamage(CustomBoss boss,LivingEntity victim,double damage){
        BossHitContext.melee(()->damage(boss,victim,damage+ThrownAxeHand.meleeBonus(boss.body())));
    }

    @Override public void meteorDamage(CustomBoss boss,LivingEntity victim,double damage){
        if(damage<=0)return;
        if(victim instanceof Player player)
            SpecialDamage.hit(boss.body(),player,damage);
        else if(mayHit(boss,victim))
            victim.damage(damage,boss.body());
    }

    @Override public void warning(CustomBoss boss,Player target,BossAttack attack,int ticks){
        var at=boss.body().getLocation();
        var definition=BossCatalog.get(boss.body().getPersistentDataContainer().get(
            new NamespacedKey("cazajefes","boss_type"),PersistentDataType.STRING));
        if(attack.special()){
            effect(boss,attack,"charge",BossParticles.Shape.RING,at,
                Math.max(.85,boss.body().getWidth()*.65),boss.body().getHeight(),true);
            CombatTelegraph.charge(boss.body(),target,attack);
        }
        plugin.getServer().getPluginManager().callEvent(new dev.cazajefes.api.event.BossAttackEvent(
            boss.body().getUniqueId(),target.getUniqueId(),attack.id(),
            dev.cazajefes.api.event.BossAttackEvent.Stage.CHARGE,at));
        if(!attack.special())return;
        for(Player viewer:at.getWorld().getNearbyPlayers(at,32)){
            if(!ArenaBoundary.allows(boss.body(),viewer.getLocation()))continue;
            String id=definition==null?attack.id():definition.id()+"."+attack.id();
            String name=plugin.languages.attack(viewer,id,attack.name());
            BossWarnings.send(viewer,Component.text("⚠ "+plugin.languages.text(viewer,"attack.loading","CARGANDO")
                +" · "+name+" · "+String.format(Locale.ROOT,"%.1f",ticks/20.0)+" s",NamedTextColor.GOLD));
        }
    }

    @Override public void release(CustomBoss boss,BossAttack attack){
        if(attack.id().equals("embestida_devastadora"))boss.body().getWorld().playSound(boss.body().getLocation(),org.bukkit.Sound.ENTITY_RAVAGER_ROAR,1.3f,.8f);
        if(attack.id().equals("andanada_del_saqueador"))nextRockets.put(boss.body().getUniqueId(),true);
        if(attack.id().equals("bateria_de_cohetes"))nextRockets.put(boss.body().getUniqueId(),false);
        var at=boss.body().getLocation();
        if(attack.special()){
            effect(boss,attack,"release",BossParticles.Shape.BEAM,at,
                Math.max(.8,boss.body().getWidth()*.55),boss.body().getHeight(),false);
            CombatTelegraph.release(boss.body(),attack);
        }
        plugin.getServer().getPluginManager().callEvent(new dev.cazajefes.api.event.BossAttackEvent(
            boss.body().getUniqueId(),null,attack.id(),
            dev.cazajefes.api.event.BossAttackEvent.Stage.RELEASE,at));
    }

    @Override public void impact(CustomBoss boss,BossAttack attack,Location at){
        if(attack.id().equals("embestida_devastadora"))at.getWorld().playSound(at,org.bukkit.Sound.ENTITY_RAVAGER_ATTACK,1.2f,.7f);
        if(attack.id().equals("marea_de_arrastre")){
            CosmeticFX.emit(org.bukkit.Particle.BUBBLE_POP,at.clone().add(0,.5,0),30,2,.5,2,.12);
            at.getWorld().playSound(at,org.bukkit.Sound.ITEM_TRIDENT_RIPTIDE_2,1,.75f);
        }
        if(attack.special())effect(boss,attack,"impact",BossParticles.Shape.PULSE,at,
            Math.max(1,attack.radius()),1.1,false);
        else{
            visuals.swing(boss.body());
            CosmeticFX.emit(org.bukkit.Particle.CRIT,at.clone().add(0,.7,0),4,.2,.3,.2,.02);
            at.getWorld().playSound(at,org.bukkit.Sound.ENTITY_PLAYER_ATTACK_STRONG,.4f,1.15f);
        }
        if(attack.special())VisualProviders.impact(boss.body());
        plugin.getServer().getPluginManager().callEvent(new dev.cazajefes.api.event.BossAttackEvent(
            boss.body().getUniqueId(),null,attack.id(),
            dev.cazajefes.api.event.BossAttackEvent.Stage.IMPACT,at));
    }

    private void effect(CustomBoss boss,BossAttack attack,String stage,BossParticles.Shape fallback,
                        Location at,double radius,double height,boolean warning){
        var id=boss.body().getPersistentDataContainer().get(new NamespacedKey("cazajefes","boss_type"),PersistentDataType.STRING);
        var definition=BossCatalog.get(id);
        if(definition==null)return;
        var style=CreatureAura.of(definition.entityType());
        var effect=BossParticles.attack(definition,attack.id(),stage,fallback);
        double angle=effect.shape()==BossParticles.Shape.PULSE&&effect.speed()>0?-Math.PI*.5/effect.speed():org.bukkit.Bukkit.getCurrentTick()*.21;
        effect.show(at,radius,height,angle,style.primary,style.accent,warning);
        if(effect.shape()==BossParticles.Shape.PULSE&&effect.speed()>0){
            for(int frame=1;frame<=2;frame++){
                double renderedAngle=angle+frame*Math.PI*.5/effect.speed();
                plugin.getServer().getScheduler().runTaskLater(plugin,()->{
                    if(at.isChunkLoaded())effect.show(at,radius,height,renderedAngle,style.primary,style.accent,warning);
                },frame*3L);
            }
        }
    }

    @Override public boolean occupied(CustomBoss boss){
        return boss.body().isInvulnerable()||plugin.abilities.occupied(boss.body())||displacement.busy(boss.body().getUniqueId());
    }

    @Override public dev.cazajefes.ai.AttackMotion signature(CustomBoss boss,Player target){
        return signature(boss,target,null);
    }

    dev.cazajefes.ai.AttackMotion signature(CustomBoss boss,Player target,String requested){
        var definition=definition(boss);
        if(definition==null||!definition.custom().options().legacyAttacks()
            ||target.getLocation().distanceSquared(boss.body().getLocation())>576)return null;
        return plugin.abilities.signature(boss.body(),definition,target,BossStages.phase(boss.body()),requested);
    }

    @Override public double movementSpeed(CustomBoss boss){var effect=boss.body().getPotionEffect(org.bukkit.potion.PotionEffectType.SPEED);var slow=boss.body().getPotionEffect(org.bukkit.potion.PotionEffectType.SLOWNESS);return caves.speed(boss.body())*RareBossRules.speed(effect==null?0:effect.getAmplifier()+1,slow==null?0:slow.getAmplifier()+1,boss.body().hasPotionEffect(org.bukkit.potion.PotionEffectType.NAUSEA));}
    @Override public void heartbeat(CustomBoss boss){
        BossBuffs.apply(boss.body());
        var tracker=stages.get(boss.body().getUniqueId());
        if(tracker!=null)tracker.update();
        var body=boss.body();
        var definition=BossCatalog.get(body.getPersistentDataContainer().get(
            new NamespacedKey("cazajefes","boss_type"),PersistentDataType.STRING));
        if(definition!=null&&boss.canStartSpecial()&&!occupied(boss)
            &&plugin.pillagers.support(body,definition,boss.target(),System.currentTimeMillis())){
            boss.holdSpecial(20);
            return;
        }
        if(definition!=null&&definition.custom().options().legacyAttacks()
            &&plugin.species.tick(body,System.currentTimeMillis(),boss.canStartSpecial()&&!occupied(boss),true)){
            boss.holdSpecial(6);
            return;
        }
        if(definition!=null&&!body.isInvulnerable()&&definition.custom().options().legacyAttacks()
            &&plugin.abilities.centralGaze(body,definition,BossStages.phase(body),System.currentTimeMillis(),
                !boss.canStartSpecial()||occupied(boss))){
            boss.holdSpecial(6);
            return;
        }
        if(definition!=null&&!body.isInvulnerable()
            &&displacement.tick(body,definition,BossStages.phase(body),System.currentTimeMillis(),
                !boss.canStartSpecial()||occupied(boss))){
            boss.holdSpecial(6);
        }
        if(boss.body().isInWater())boss.body().setRemainingAir(boss.body().getMaximumAir());
    }

    @Override public int phase(CustomBoss boss){return BossStages.phase(boss.body());}

    @Override public void projectileHit(CustomBoss boss,LivingEntity target,BossVisuals.Projectile kind){
        if(kind==BossVisuals.Projectile.SPELL&&boss.body().getType()==org.bukkit.entity.EntityType.BLAZE&&mayHit(boss,target)){
            var fire=new org.bukkit.event.entity.EntityCombustByEntityEvent(boss.body(),target,3f);
            if(fire.callEvent()&&!target.isDead())target.setFireTicks(Math.max(target.getFireTicks(),(int)(fire.getDuration()*20)));
            CosmeticFX.emit(org.bukkit.Particle.FLAME,target.getLocation().add(0,.7,0),8,.2,.3,.2,.015);return;
        }
        if(kind==BossVisuals.Projectile.TRIDENT){
            BossEffects.applyFrom(boss.body(),target,BossEffects.effect(org.bukkit.potion.PotionEffectType.SLOWNESS,100,1));
            CosmeticFX.emit(org.bukkit.Particle.SPLASH,target.getLocation().add(0,1,0),20,.35,.55,.35,.12);
            return;
        }
        if(kind!=BossVisuals.Projectile.SHULKER)return;
        for(var type:java.util.List.of(org.bukkit.potion.PotionEffectType.POISON,org.bukkit.potion.PotionEffectType.WITHER,
            org.bukkit.potion.PotionEffectType.LEVITATION)){
            BossEffects.applyFrom(boss.body(),target,BossEffects.effect(type,80,0));
        }
    }

    @Override public void attackHit(CustomBoss boss,Player target,BossAttack attack){
        if(!attack.id().equals("marea_de_arrastre"))return;
        BossEffects.applyFrom(boss.body(),target,BossEffects.effect(org.bukkit.potion.PotionEffectType.MINING_FATIGUE,100,1));
        var pull=boss.body().getLocation().toVector().subtract(target.getLocation().toVector());
        if(pull.lengthSquared()>.01)target.setVelocity(pull.normalize().multiply(.95).setY(target.isInWater()?-.25:.15));
    }

    @Override public void lightning(CustomBoss boss,Location at){
        CosmeticFX.emit(org.bukkit.Particle.ELECTRIC_SPARK,at.clone().add(0,1.4,0),22,.35,1.2,.35,.12);
        at.getWorld().playSound(at,org.bukkit.Sound.ENTITY_LIGHTNING_BOLT_IMPACT,.9f,1.15f);
    }

    @Override public boolean canSee(CustomBoss boss,Player target){
        return boss.body().hasLineOfSight(target)||CombatHitbox.visible(target,boss.body());
    }

    @Override public void dislodge(CustomBoss boss,Player target){
        var toward=boss.body().getLocation().toVector().subtract(target.getLocation().toVector()).setY(0);
        if(toward.lengthSquared()<.001)toward=boss.body().getLocation().getDirection().setY(0);
        target.setVelocity(toward.normalize().multiply(1.1).setY(-.55));
    }

    @Override public boolean blocked(CustomBoss boss,Player target,Location attempted){
        var definition=definition(boss);
        return definition!=null&&definition.custom().options().caveBreach()
            &&plugin.getConfig().getBoolean("combat.cave-breach",true)&&caves.open(boss.body(),target,attempted);
    }

    private BossCatalog.Definition definition(CustomBoss boss){
        return BossCatalog.get(boss.body().getPersistentDataContainer().get(
            new NamespacedKey("cazajefes","boss_type"),PersistentDataType.STRING));
    }

    @Override public void groundWarning(CustomBoss boss,Location center,double radius,int age){
        if(!center.isChunkLoaded())return;
        var viewers=CinematicFX.audience(center,radius+20);
        if(viewers.isEmpty())return;
        var dust=new org.bukkit.Particle.DustTransition(org.bukkit.Color.ORANGE,org.bukkit.Color.RED,1.25f);
        for(int i=0;i<56;i++){
            double angle=age*.021+i*2.399963229728653;
            double distance=i<24?radius:radius*Math.sqrt((i-23.5)/32);
            var point=center.clone().add(Math.cos(angle)*distance,1.25,Math.sin(angle)*distance);
            if(!point.isChunkLoaded()||!mayMove(boss,point))continue;
            var floor=point.getWorld().rayTraceBlocks(point,new org.bukkit.util.Vector(0,-1,0),5,
                org.bukkit.FluidCollisionMode.NEVER,true);
            if(floor==null)continue;
            var ground=floor.getHitPosition().toLocation(point.getWorld()).add(0,.12,0);
            for(var viewer:viewers)if(ArenaBoundary.allows(boss.body(),viewer.getLocation()))
                CosmeticFX.warning(viewer,ground,null,dust);
        }
    }

    @Override public BossVisuals visuals(){return visuals;}

    private void equip(LivingEntity body,BossCatalog.Definition definition){
        var config=definition.custom().ai();
        if(config==null||!config.has("equipment")||body.getEquipment()==null)return;
        var items=new java.util.EnumMap<EquipmentSlot,ItemStack>(EquipmentSlot.class);
        try{
            for(var entry:config.getAsJsonObject("equipment").entrySet()){
                EquipmentSlot slot=switch(entry.getKey()){
                    case "mainHand" -> EquipmentSlot.HAND;
                    case "offHand" -> EquipmentSlot.OFF_HAND;
                    case "helmet" -> EquipmentSlot.HEAD;
                    case "chestplate" -> EquipmentSlot.CHEST;
                    case "leggings" -> EquipmentSlot.LEGS;
                    case "boots" -> EquipmentSlot.FEET;
                    default -> throw new IllegalArgumentException("ranura inválida: "+entry.getKey());
                };
                items.put(slot,item(entry.getValue()));
            }
        }catch(RuntimeException invalid){
            plugin.getLogger().warning("Equipo IA "+definition.id()+": "+invalid.getMessage());
            return;
        }
        items.forEach((slot,item)->{
            body.getEquipment().setItem(slot,item,true);
            body.getEquipment().setDropChance(slot,0);
        });
    }

    private static ItemStack item(JsonElement value){
        var detail=value.isJsonObject()?value.getAsJsonObject():null;
        var material=Material.matchMaterial(detail==null?value.getAsString():detail.get("material").getAsString());
        if(material==null||(!material.isItem()&&!material.isAir()))throw new IllegalArgumentException("material inválido");
        var stack=new ItemStack(material);
        if(detail==null||material.isAir())return stack;
        var meta=stack.getItemMeta();
        if(detail.has("unbreakable"))meta.setUnbreakable(detail.get("unbreakable").getAsBoolean());
        if(detail.has("enchantments"))for(var enchant:detail.getAsJsonObject("enchantments").entrySet()){
            var key=NamespacedKey.fromString(enchant.getKey());
            var type=key==null?null:Registry.ENCHANTMENT.get(key);
            int level=enchant.getValue().getAsInt();
            if(type==null||level<1||level>100)throw new IllegalArgumentException("encantamiento inválido: "+enchant.getKey());
            meta.addEnchant(type,level,true);
        }
        stack.setItemMeta(meta);
        return stack;
    }
}
