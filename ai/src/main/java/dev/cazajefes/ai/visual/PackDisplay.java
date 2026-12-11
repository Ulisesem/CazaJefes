package dev.cazajefes.ai.visual;

import com.github.retrooper.packetevents.PacketEvents;
import com.github.retrooper.packetevents.protocol.entity.data.EntityData;
import com.github.retrooper.packetevents.protocol.entity.data.EntityDataTypes;
import com.github.retrooper.packetevents.protocol.entity.type.EntityTypes;
import com.github.retrooper.packetevents.util.Vector3d;
import com.github.retrooper.packetevents.util.Vector3f;
import com.github.retrooper.packetevents.wrapper.PacketWrapper;
import com.github.retrooper.packetevents.wrapper.play.server.*;
import io.github.retrooper.packetevents.util.SpigotConversionUtil;
import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Predicate;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

/** Client-only ornament. No Bukkit entity, collision, physics or damage authority. */
public final class PackDisplay implements AutoCloseable {
    private static final AtomicInteger IDS = new AtomicInteger(1_500_000_000);
    private final int id = IDS.getAndDecrement();
    private final UUID uuid = UUID.randomUUID();
    private final Set<UUID> viewers = new HashSet<>();
    private final ItemStack item;
    private final Predicate<Player> ready;
    private final double range;
    private final int period;
    private Location previous;
    private int nextAudience;
    private float lastScale = -1;
    private boolean closed;

    public PackDisplay(ItemStack item, Predicate<Player> ready, double range, int period) {
        this.item=item.clone();this.ready=ready;this.range=Math.clamp(range,16,64);this.period=Math.clamp(period,2,10);
    }

    public void move(Location at, float scale) {
        if(closed || at.getWorld()==null) return;
        if(previous!=null && previous.getWorld()!=at.getWorld()) { destroy(); nextAudience=0; }
        boolean resize=Math.abs(scale-lastScale)>.015;
        if(Bukkit.getCurrentTick()>=nextAudience) {
            var eligible=new HashSet<UUID>();
            for(var player:at.getWorld().getNearbyPlayers(at,range)) {
                if(!ready.test(player) || player.getLocation().distanceSquared(at)>range*range) continue;
                eligible.add(player.getUniqueId());
                if(viewers.add(player.getUniqueId())) spawn(player,at,scale);
            }
            viewers.removeIf(key->{if(eligible.contains(key))return false;var p=Bukkit.getPlayer(key);if(p!=null)send(p,new WrapperPlayServerDestroyEntities(id));return true;});
            nextAudience=Bukkit.getCurrentTick()+10;
        }
        for(UUID key:viewers) {
            var player=Bukkit.getPlayer(key);
            if(player==null || player.getWorld()!=at.getWorld())continue;
            // Native display teleport interpolation smooths the four-tick updates on the client.
            send(player,new WrapperPlayServerEntityTeleport(id,point(at),at.getYaw(),at.getPitch(),false));
            if(resize) send(player,new WrapperPlayServerEntityMetadata(id,List.of(
                new EntityData<>(8,EntityDataTypes.INT,0),new EntityData<>(12,EntityDataTypes.VECTOR3F,new Vector3f(scale,scale,scale)))));
        }
        previous=at.clone();lastScale=scale;
    }

    private void spawn(Player player,Location at,float scale) {
        send(player,new WrapperPlayServerSpawnEntity(id,Optional.of(uuid),EntityTypes.ITEM_DISPLAY,point(at),at.getPitch(),at.getYaw(),at.getYaw(),0,Optional.empty()));
        send(player,new WrapperPlayServerEntityMetadata(id,List.of(
            new EntityData<>(5,EntityDataTypes.BOOLEAN,true),
            new EntityData<>(8,EntityDataTypes.INT,0),
            new EntityData<>(9,EntityDataTypes.INT,period),
            new EntityData<>(10,EntityDataTypes.INT,period),
            new EntityData<>(12,EntityDataTypes.VECTOR3F,new Vector3f(scale,scale,scale)),
            new EntityData<>(16,EntityDataTypes.INT,15<<4|15<<20),
            new EntityData<>(17,EntityDataTypes.FLOAT,2f),
            new EntityData<>(20,EntityDataTypes.FLOAT,8f),
            new EntityData<>(21,EntityDataTypes.FLOAT,8f),
            new EntityData<>(23,EntityDataTypes.ITEMSTACK,SpigotConversionUtil.fromBukkitItemStack(item)),
            new EntityData<>(24,EntityDataTypes.BYTE,(byte)8))));
    }
    private static Vector3d point(Location at){return new Vector3d(at.getX(),at.getY(),at.getZ());}
    private static void send(Player player,PacketWrapper<?> packet){PacketEvents.getAPI().getPlayerManager().sendPacket(player,packet);}
    private void destroy(){for(var key:viewers){var p=Bukkit.getPlayer(key);if(p!=null)send(p,new WrapperPlayServerDestroyEntities(id));}viewers.clear();}
    @Override public void close(){if(!closed){closed=true;destroy();}}
}
