package dev.cazajefes;
import org.bukkit.entity.Armadillo;
import org.bukkit.entity.memory.MemoryKey;
/** Native fear stays disabled. Shell presentation is sent separately through PacketEvents. */
final class ArmadilloMotion {
 static boolean startUnroll(Armadillo.State state){return state!=Armadillo.State.IDLE&&state!=Armadillo.State.UNROLLING;}
 static boolean open(Armadillo entity){entity.setAI(false);entity.setMemory(MemoryKey.DANGER_DETECTED_RECENTLY,null);if(entity.getState()!=Armadillo.State.IDLE&&!dev.cazajefes.integration.NbtItems.idleArmadillo(entity)){if(startUnroll(entity.getState()))entity.rollOut();}return entity.getState()==Armadillo.State.IDLE;}
}
