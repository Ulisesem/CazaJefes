package dev.cazajefes.ai.visual;
/** Paper peek is 0..1; the 1.21.11 client metadata stores a byte percentage. */
public final class ShulkerPose {
 private ShulkerPose(){}
 public static void apply(org.bukkit.entity.Shulker shulker,boolean defending){shulker.setPeek(defending?0:1);}
 public static byte peek(double value){return (byte)Math.round((Double.isFinite(value)?Math.clamp(value,0,1):1)*100);}
}
