package dev.cazajefes.ai.attack;

import dev.cazajefes.ai.*;
import dev.cazajefes.ai.visual.BossVisuals.Projectile;
import java.util.ArrayList;
import org.bukkit.entity.Player;

public final class FamilyVolleyAttack extends BossAttack {
    private final Projectile kind;
    private final int salvos,shots,interval;
    private final LinearProjectileAttack projectile;
    private final double area;
    private final boolean guided;
    private final boolean special;private final double maxRange;

    public FamilyVolleyAttack(String id,String name,AttackCategory category,int weight,long cooldown,double radius,
                              double damage,int warning,Projectile kind,int salvos,int shots,int interval,
                              double speed,double area,boolean guided){
        this(id,name,category,weight,cooldown,radius,damage,warning,kind,salvos,shots,interval,speed,area,guided,true,30);
    }
    public FamilyVolleyAttack(String id,String name,AttackCategory category,int weight,long cooldown,double radius,
                              double damage,int warning,Projectile kind,int salvos,int shots,int interval,
                              double speed,double area,boolean guided,boolean special,double maxRange){
        super(id,name,category,weight,cooldown,radius,damage,warning);
        this.special=special;this.maxRange=maxRange;
        this.kind=kind;
        this.salvos=salvos;
        this.shots=shots;
        this.interval=interval;
        this.area=area;
        this.guided=guided;
        projectile=new LinearProjectileAttack(id,name,category,weight,cooldown,radius,damage,warning,speed,45);
    }

    @Override public boolean special(){return special;}
    @Override public boolean inRange(CustomBoss boss,Player target,double distance){
        return distance<=maxRange&&super.inRange(boss,target,distance);
    }

    @Override public AttackMotion execute(CustomBoss boss,Player target){
        return new AttackMotion(){
            final ArrayList<AttackMotion> active=new ArrayList<>();
            int tick,fired;

            @Override public boolean tick(){
                if(fired<salvos&&tick++%interval==0){
                    fired++;
                    var origin=boss.origin();
                    var hits=new java.util.HashSet<java.util.UUID>();
                    for(int i=0;i<shots;i++){
                        double offset=i==0?0:Math.toRadians((i%2==1?-1:1)*((i+1)/2.0)*24.5/Math.max(1,shots/2.0));
                        var flight=projectile.launch(boss,target,origin.clone(),kind,guided&&(shots<=8||kind!=Projectile.ARROW||i==0),area,offset,hits);
                        if(!boss.trackProjectile(flight))active.add(flight);
                    }
                    boss.environment().volleyShot(boss,kind,fired);
                }
                for(var iterator=active.iterator();iterator.hasNext();){
                    var flight=iterator.next();
                    if(flight.tick()){flight.close();iterator.remove();}
                }
                return fired>=salvos&&active.isEmpty();
            }

            @Override public void close(){active.forEach(AttackMotion::close);active.clear();}
        };
    }
}
