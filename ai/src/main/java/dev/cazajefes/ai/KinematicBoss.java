package dev.cazajefes.ai;

import org.bukkit.Location;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;

public final class KinematicBoss extends AbstractCustomBoss {
    private double fall;
    private int jumpWait,hopWait,impulseTicks=-1;
    private Vector impulse;
    private boolean hasEnteredWater,grounded;
    private int idleTicks,blockedTicks,verticalBlockedTicks,strafe=1,pursuitTicks;
    private double jump;
    private int farmingResponseTicks; // tracks how long we've been trying to reach an elevated player
    private int stuckInWaterTicks;   // tracks how long the boss has been stuck in water

    // Ranged-melee weapon swap controller
    private final RangedMeleeSwap weaponSwap = new RangedMeleeSwap();

    // Magnetism controller: pulls players toward the boss under certain conditions
    private final BossMagnetism magnetism = new BossMagnetism();

    // Retreat run-away: tracks whether we are running away facing forward
    private int retreatRunTicks; // how long we've been in retreat-run mode
    private double retreatYaw;   // target yaw when running away (180° from target)

    public KinematicBoss(LivingEntity body,BossProfile profile,BossEnvironment environment){
        super(body,profile,environment);
        // Configure weapon swap from the boss profile
        weaponSwap.configure(profile.rangedMeleeSwap());
        // Configure magnetism from the boss profile
        magnetism.configure(profile.magnetism());
    }

    @Override public boolean meleeMode(){return weaponSwap.meleeActive();}
    public void push(Vector velocity){
        impulse=velocity.clone();
        impulseTicks=-1;
        grounded=false;
        stun(16);
    }

    /** Accepted ordinary hits react physically without cancelling the attack FSM. */
    public void recoil(Vector velocity,int recoveryTicks){if(impulse!=null&&impulseTicks<0)return;impulse=velocity.clone();impulseTicks=Math.clamp(recoveryTicks,2,12);grounded=false;}

    private void applyImpulse(){
        Location next=body().getLocation();
        int steps=Math.max(1,(int)Math.ceil(impulse.length()/.25));
        Vector step=impulse.clone().multiply(1.0/steps);
        for(int i=0;i<steps;i++){
            Location vertical=next.clone().add(0,step.getY(),0);
            if(clear(vertical))next=vertical;
            else {
                impulse.setY(0);
                step.setY(0);
            }
            Location lateral=next.clone().add(step.getX(),0,step.getZ());
            if(clear(lateral))next=lateral;
            else {
                impulse.setX(0).setZ(0);
                step.setX(0).setZ(0);
            }
        }
        body().teleport(next);
        if(impulseTicks>0&&--impulseTicks==0){fall=Math.min(0,impulse.getY());impulse=null;return;}
        impulse.setX(impulse.getX()*.82).setZ(impulse.getZ()*.82);
        if(Math.abs(impulse.getY())<.001&&impulse.lengthSquared()<.004){
            impulse=null;
            fall=0;
        }else impulse.setY(Math.max(-.9,impulse.getY()-.15));
    }

    @Override protected void prepareCombat(Player target){weaponSwap.evaluate(this,target);}
    @Override protected void move(Player target,boolean approach){
        if(body().getVelocity().lengthSquared()>.0001)body().setVelocity(new Vector());
        if(impulse!=null){applyImpulse();return;}
        Location origin=body().getLocation();
        boolean wet=body().isInWater()||water(origin);if(wet)hasEnteredWater=true;
        boolean swimming=profile().aquatic()&&wet,flying=environment().flying(this);
        boolean sliding=body() instanceof org.bukkit.entity.Slime&&!swimming&&environment().caveSliding(this);
        boolean hopping=body() instanceof org.bukkit.entity.Slime&&!swimming&&!sliding;
        grounded=!flying&&!swimming&&!clear(origin.clone().subtract(0,.06,0));
        Double surface=!flying&&!profile().aquatic()&&environment().waterWalking(this)?WaterSurface.level(origin):null;
        if(surface!=null&&Math.abs(origin.getY()-surface)<.15&&fall<=0)grounded=true;
        if(jumpWait>0)jumpWait--;if(hopWait>0)hopWait--;if(pursuitTicks>0)pursuitTicks--;
        magnetism.tick();
        Vector direction=target==null?new Vector():target.getEyeLocation().toVector().subtract(body().getEyeLocation().toVector());
        Vector horizontal=direction.clone().setY(0);double distance=horizontal.length();
        if(!approach||distance<.01)horizontal.zero();else{
            horizontal.normalize().multiply(Math.min(distance,profile().speed()*environment().movementSpeed(this)));
            var decision=weaponSwap.meleeActive()?CombatStyle.Tactics.Move.APPROACH:profile().tactics().move(distance,pursuitTicks==0&&environment().canSee(this,target));
            if(weaponSwap.meleeActive()&&distance<Math.max(1.2,body().getWidth()*.5+.3))horizontal.zero();
            if(decision==CombatStyle.Tactics.Move.RETREAT){horizontal.multiply(-1);retreatRunTicks++;}
            else{retreatRunTicks=0;if(decision==CombatStyle.Tactics.Move.ORBIT)horizontal.rotateAroundY(strafe*Math.PI/2).multiply(profile().tactics().orbit());}
        }
        if(sliding)horizontal.multiply(environment().caveSlideSpeed(this));
        double gravity=Math.max(.02,profile().gravity());
        if(swimming)fall=approach?Math.clamp(direction.getY()*.12,-.25,.25):0;
        else if(flying)fall=target!=null&&(approach||environment().flightHoverHeight(this)>0)?Math.clamp((direction.getY()+environment().flightHoverHeight(this))*.12,-.25,.25):0;
        else{
            fall=grounded?0:Math.max(-.9,fall-gravity);
            boolean canPursue=target!=null&&(!target.isFlying()||environment().pursueFlyingPlayers(this));
            Location probe=origin.clone().add(horizontal.lengthSquared()>.001?horizontal.clone().normalize().multiply(Math.max(.6,Math.min(1.2,body().getWidth()))):new Vector());
            boolean obstacle=horizontal.lengthSquared()>.001&&!clear(probe);
            boolean high=canPursue&&JumpPhysics.elevated(origin.getY(),target.getY())&&distance<=8;
            boolean jump=grounded&&jumpWait==0&&environment().jumpHeight(this)>0&&(obstacle||high);
            if(hopping)jump=grounded&&hopWait==0&&state()!=BossState.STUNNED;
            double height=hopping?environment().hopHeight(this):environment().jumpHeight(this);
            // An escape is still a ballistic jump: never fly toward a flying/unreachable target.
            if(canPursue&&approach&&obstacle&&distance<=8&&target.getY()-origin.getY()>.5
                &&target.getY()-origin.getY()<=environment().escapeJumpHeight(this)-.25){
                height=Math.max(height,Math.min(environment().escapeJumpHeight(this),target.getY()-origin.getY()+.65));
                if(grounded&&jumpWait==0)jump=true;
            }
            if(jump&&clear(origin.clone().add(0,.12,0))){
                // Check the swept headroom, not only the destination, so low ceilings remain solid.
                double available=0;for(double y=.2;y<=height+.2;y+=.2){if(!clear(origin.clone().add(0,y,0)))break;available=Math.min(y,height);}
                if(available>=.4){fall=JumpPhysics.launch(available,gravity);grounded=false;jumpWait=environment().jumpCooldown(this);environment().jumped(this,hopping);}
            }
            if(hopping){if(grounded)horizontal.zero();else horizontal.multiply(1.25);}
            if(surface!=null&&fall<=0&&origin.getY()<=surface+.2){fall=WaterSurface.rise(origin.getY(),surface);grounded=Math.abs(surface-origin.getY())<.15;}
        }
        Location next=origin.clone();
        int verticalSteps=Math.max(1,(int)Math.ceil(Math.abs(fall)/.2));double step=fall/verticalSteps;
        for(int i=0;i<verticalSteps;i++){
            Location moved=next.clone().add(0,step,0);
            if(clear(moved))next=moved;
            else{
                // Settle at the collision surface; a rejected whole step leaves a visible hover gap.
                double low=0,high=1;
                for(int search=0;search<8;search++){double fraction=(low+high)*.5;if(clear(next.clone().add(0,step*fraction,0)))low=fraction;else high=fraction;}
                next.add(0,step*low,0);
                if(fall<0){if(!grounded)environment().landed(this,hopping);grounded=true;if(hopping)hopWait=environment().hopPause(this);}
                fall=0;break;
            }
        }
        if(horizontal.lengthSquared()>.0001){
            int steps=Math.max(1,(int)Math.ceil(horizontal.length()/.25));Vector delta=horizontal.clone().multiply(1.0/steps);
            for(int i=0;i<steps;i++){
                Location moved=next.clone().add(delta);
                if(clear(moved)){next=moved;blockedTicks=0;continue;}
                blockedTicks++;
                if(target!=null&&environment().blocked(this,target,moved))pursuitTicks=40;
                if(clear(moved))next=moved;
                else{Vector side=new Vector(-delta.getZ(),0,delta.getX()).multiply(strafe);if(clear(next.clone().add(side)))next.add(side);else if(clear(next.clone().subtract(side))){next.subtract(side);strafe=-strafe;}}
                break;
            }
        }
        if(direction.lengthSquared()>.001){next.setDirection(direction);}
        if(next.distanceSquared(origin)>.000001){body().teleport(next);body().setVelocity(new Vector());}
        else if(Math.abs(next.getYaw()-origin.getYaw())>1||Math.abs(next.getPitch()-origin.getPitch())>1)body().setRotation(next.getYaw(),next.getPitch());
    }

    private boolean clear(Location destination){
        return Geometry.loaded(destination,body().getWidth()*.5) && environment().mayMove(this,destination)
            && (!profile().aquatic()||!hasEnteredWater||water(destination))
            && !body().collidesAt(destination);
    }

    private static boolean water(Location at){
        if(!at.isChunkLoaded())return false;
        var block=at.getBlock();
        return switch(block.getType()){
            case WATER, BUBBLE_COLUMN, KELP, KELP_PLANT, SEAGRASS, TALL_SEAGRASS -> true;
            default -> block.getBlockData() instanceof org.bukkit.block.data.Waterlogged waterlogged && waterlogged.isWaterlogged();
        };
    }

    /**
     * Apply magnetism pull toward the boss if conditions are met.
     * Called from AbstractCustomBoss with the detected player behavior.
     */
    @Override protected void applyMagnetism(Player target,BehaviorTracker.PlayerBehavior behavior,int phase){
        if(target!=null) magnetism.evaluate(this,target,behavior,phase);
    }
}
