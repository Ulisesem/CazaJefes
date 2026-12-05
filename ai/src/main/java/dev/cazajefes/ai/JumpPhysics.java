package dev.cazajefes.ai;
/** Ballistic launch speed; gravity, not target elevation, controls the following ticks. */
public final class JumpPhysics {
 private JumpPhysics(){}
 public static double launch(double height,double gravity){return Math.sqrt(2*Math.max(.02,gravity)*Math.clamp(height,.2,6));}
 public static boolean elevated(double bossY,double targetY){return targetY-bossY>.5;}
}
