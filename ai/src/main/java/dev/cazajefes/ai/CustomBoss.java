package dev.cazajefes.ai;

import org.bukkit.Location;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;

public interface CustomBoss {
    LivingEntity body();
    BossProfile profile();
    BossState state();
    Player target();
    BossEnvironment environment();
    default Location origin() { return body().getEyeLocation(); }
    default boolean meleeMode(){return false;}
    default double meleeMultiplier(){return 1;}
    void tick(long tick);
    void stun(int ticks);
    default boolean canStartSpecial(){return true;}
    default void holdSpecial(int ticks){stun(ticks);}
    default boolean trackProjectile(AttackMotion flight){return false;}
    void close();
}
