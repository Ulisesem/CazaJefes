package dev.cazajefes.ai;

import dev.cazajefes.ai.visual.BossVisuals;
import org.bukkit.Location;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;

public interface BossEnvironment {
    default double escapeJumpHeight(CustomBoss boss){return 6;}
    default boolean caveSliding(CustomBoss boss){return false;}
    default double caveSlideSpeed(CustomBoss boss){return 1.35;}
    default double jumpHeight(CustomBoss boss){return 1.45;}
    default int jumpCooldown(CustomBoss boss){return 12;}
    default double hopHeight(CustomBoss boss){return 1.05;}
    default int hopPause(CustomBoss boss){return 6;}
    default double flightHoverHeight(CustomBoss boss){return boss.body().getType()==org.bukkit.entity.EntityType.BLAZE?2.5:0;}
    default boolean flying(CustomBoss boss){return switch(boss.body().getType()){case BLAZE,BEE,BAT,PARROT,ALLAY,VEX,GHAST,PHANTOM->true;default->false;};}
    default void jumped(CustomBoss boss,boolean hopping){}
    default void landed(CustomBoss boss,boolean hopping){}
    default boolean pursueFlyingPlayers(CustomBoss boss){return false;}
    default double climbSpeed(CustomBoss boss){return .35;}
    default double climbRange(CustomBoss boss){return 6;}
    default boolean waterWalking(CustomBoss boss){return !boss.profile().aquatic();}
    /** A temporary attack owns the main hand until its weapon cycle completes. */
    default void afterMove(CustomBoss boss){}
    default void weaponChanged(CustomBoss boss){}
    default boolean weaponLocked(CustomBoss boss){return false;}
    default java.util.List<String> preferredAttacks(CustomBoss boss){return java.util.List.of();}
    default boolean focusedRotation(CustomBoss boss){return false;}
    default void chargeStep(CustomBoss boss,Location at){}
    default void volleyShot(CustomBoss boss,dev.cazajefes.ai.visual.BossVisuals.Projectile kind,int salvo){}
    default void projectileImpact(CustomBoss boss,Location at,dev.cazajefes.ai.visual.BossVisuals.Projectile kind){visuals().explosion(at);}
    Player acquire(CustomBoss boss);
    boolean validTarget(CustomBoss boss, Player player);
    boolean mayMove(CustomBoss boss, Location destination);
    boolean mayHit(CustomBoss boss, LivingEntity entity);
    void damage(CustomBoss boss, LivingEntity victim, double damage);
    void warning(CustomBoss boss, Player player, BossAttack attack, int ticks);
    default boolean canSee(CustomBoss boss,Player target){return boss.body().hasLineOfSight(target);}
    default void attackHit(CustomBoss boss,Player target,BossAttack attack) {}
    default void projectileHit(CustomBoss boss,LivingEntity target,BossVisuals.Projectile kind) {}
    default int phase(CustomBoss boss){return 1;}
    default void lightning(CustomBoss boss,Location at) { visuals().explosion(at); }
    default void dislodge(CustomBoss boss,Player target) {}
    default void release(CustomBoss boss,BossAttack attack) {}
    default void impact(CustomBoss boss,BossAttack attack,Location at) { visuals().explosion(at); }
    default void heartbeat(CustomBoss boss) {}
    default AttackMotion signature(CustomBoss boss,Player target){return null;}
    default boolean occupied(CustomBoss boss){return false;}
    default boolean blocked(CustomBoss boss,Player target,Location attempted) {return false;}
    default void groundWarning(CustomBoss boss,Location center,double radius,int age) {}

    /** Check if the boss may affect the given entity (arena boundary, eligibility, etc.). Default delegates to mayHit. */
    default boolean mayAffect(CustomBoss boss, LivingEntity entity) { return mayHit(boss, entity); }

    /** Apply melee damage. Default delegates to damage(). */
    default void meleeDamage(CustomBoss boss, LivingEntity victim, double damage) { damage(boss, victim, damage); }

    /** Apply meteor (fixed) damage that bypasses normal damage events. Default delegates to damage(). */
    default void meteorDamage(CustomBoss boss, LivingEntity victim, double damage) { damage(boss, victim, damage); }

    /** Apply precision (fixed) damage. Default delegates to damage(). */
    default void precisionDamage(CustomBoss boss, LivingEntity victim, double damage) { damage(boss, victim, damage); }

    /** Return the movement speed multiplier for the boss. Default is 1.0 (no modification). */
    default double movementSpeed(CustomBoss boss) { return 1.0; }

    /** Return true to show a meteor trail particle effect. Default is false. */
    default boolean meteorTrail(CustomBoss boss) { return false; }

    BossVisuals visuals();
}
