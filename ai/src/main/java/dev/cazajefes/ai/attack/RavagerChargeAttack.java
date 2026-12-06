package dev.cazajefes.ai.attack;
import dev.cazajefes.ai.*;import org.bukkit.*;import org.bukkit.entity.Player;import java.util.*;
/** Swept body movement: obstacles go through the encounter's protected terrain journal. */
public final class RavagerChargeAttack extends BossAttack {
 private final double speed;private final int duration;
 public RavagerChargeAttack(String id,String name,int weight,long cooldown,double radius,double damage,int warning,double speed,int duration){super(id,name,AttackCategory.MIXED,weight,cooldown,radius,damage,warning);this.speed=speed;this.duration=duration;}
 @Override public boolean inRange(CustomBoss boss,Player target,double distance){return distance<=24;}
 @Override public AttackMotion execute(CustomBoss boss,Player target){
  var aim=target.getLocation().toVector().subtract(boss.body().getLocation().toVector()).setY(0);if(aim.lengthSquared()<.001)aim.setX(1);aim.normalize();
  return new AttackMotion(){int ticks;boolean impacted;final Set<UUID> hits=new HashSet<>();
   public boolean mobile(){return false;}
   private void impact(){if(!impacted){impacted=true;boss.environment().impact(boss,RavagerChargeAttack.this,boss.body().getLocation());}}
   public boolean tick(){
    if(++ticks>duration){impact();return true;}
    int steps=Math.max(1,(int)Math.ceil(speed/.2));var step=aim.clone().multiply(speed/steps);
    for(int i=0;i<steps;i++){
     var next=boss.body().getLocation().add(step);
     if(!Geometry.loaded(next,boss.body().getWidth()/2)||!boss.environment().mayMove(boss,next)){impact();return true;}
     if(boss.body().collidesAt(next)){
      boolean opened=boss.environment().blocked(boss,target,next);
      if(boss.body().collidesAt(next)){if(opened)return false;impact();return true;}
     }
     if(!boss.body().teleport(next)){impact();return true;}
     for(Player victim:next.getWorld().getNearbyPlayers(next,boss.body().getWidth()+radius())){
      if(hits.contains(victim.getUniqueId())||!boss.environment().validTarget(boss,victim)||!boss.environment().mayHit(boss,victim)||!boss.environment().canSee(boss,victim)
        ||Geometry.gapSquared(boss.body().getBoundingBox(),victim.getBoundingBox())>radius()*radius())continue;
      hits.add(victim.getUniqueId());boss.environment().damage(boss,victim,damage());
      victim.setVelocity(aim.clone().multiply(1.7).setY(.65));boss.environment().attackHit(boss,victim,RavagerChargeAttack.this);
     }
    }
    if(ticks%4==0)boss.environment().chargeStep(boss,boss.body().getLocation());
    return false;
   }
   public void close(){}
  };
 }
}
