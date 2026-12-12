package dev.cazajefes;

import dev.cazajefes.ai.visual.PackDisplay;
import dev.cazajefes.api.event.BossAttackEvent;
import java.io.File;
import java.util.*;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.NamespacedKey;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.*;
import org.bukkit.event.inventory.InventoryOpenEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.scheduler.BukkitTask;

/** Presentation only: the existing AI remains responsible for hitboxes, timing and damage. */
final class VisualPack implements Listener {
    private final CazaJefesPlugin plugin;
    private final Map<UUID,Attached> attached=new HashMap<>();
    private final Set<UUID> localPreview=new HashSet<>();
    private final BukkitTask task;
    private final PackFigureGallery gallery;
    private String sha1="";
    private static final NamespacedKey GUI=new NamespacedKey("cazajefes","interface");

    private static final class Attached {
        final LivingEntity body;
        final PackModelSettings settings;
        final PackDisplay display;
        boolean charging;
        int released, nextSound;
        Attached(LivingEntity body,PackModelSettings settings,PackDisplay display){this.body=body;this.settings=settings;this.display=display;}
    }

    VisualPack(CazaJefesPlugin plugin) {
        this.plugin=plugin;
        gallery=new PackFigureGallery(plugin,this);
        File zip=new File(plugin.getDataFolder(),"visual-pack/CazaJefes-Visual.zip");
        try(var bundled=plugin.getResource("visual-pack/CazaJefes-Visual.zip")) {
            if(bundled!=null){zip.getParentFile().mkdirs();java.nio.file.Files.copy(bundled,zip.toPath(),java.nio.file.StandardCopyOption.REPLACE_EXISTING);
                sha1=java.util.HexFormat.of().formatHex(java.security.MessageDigest.getInstance("SHA-1").digest(java.nio.file.Files.readAllBytes(zip.toPath())));
                java.nio.file.Files.writeString(new File(zip.getParentFile(),"CazaJefes-Visual.sha1").toPath(),sha1+"\n");}
        } catch(java.io.IOException|java.security.NoSuchAlgorithmException failure){plugin.getLogger().warning("No se pudo extraer el paquete visual: "+failure.getMessage());}
        task=Bukkit.getScheduler().runTaskTimer(plugin,this::tick,4,4);
        Bukkit.getPluginManager().registerEvents(this,plugin);
    }

    boolean ready(Player player){return (!plugin.cinematics.required() && localPreview.contains(player.getUniqueId())) || plugin.cinematics.loaded(player);}

    void attach(LivingEntity body,BossCatalog.Definition definition) {
        remove(body.getUniqueId());
        if(!plugin.getConfig().getBoolean("visual-pack.ornaments",true))return;
        var settings=PackModelSettings.read(BossTuning.section(definition,"packModel"),BossStyle.of(body.getType()).name().toLowerCase(Locale.ROOT));
        if(!settings.enabled())return;
        double range=Math.clamp(plugin.getConfig().getDouble("visual-pack.view-distance",40),16,64);
        String figure=PackFigures.select(settings.figure(),body.getType());
        ItemStack item=figure==null?VisualPackItems.ornament(settings.family()):VisualPackItems.figure(figure);
        attached.put(body.getUniqueId(),new Attached(body,settings,new PackDisplay(item,this::ready,range,4)));
    }

    private void tick() {
        int tick=Bukkit.getCurrentTick();
        for(var iterator=attached.values().iterator();iterator.hasNext();) {
            var model=iterator.next();
            if(!model.body.isValid() || model.body.isDead()){model.display.close();iterator.remove();continue;}
            if(!plugin.customEncounter.attacking(model.body))model.charging=false;
            double phase=(tick+model.body.getEntityId()%120)*.05;
            double pulse=model.charging?1.12+.06*Math.sin(phase*7):tick-model.released<8?1.2:1;
            double width=Math.max(.65,Math.min(4,model.body.getWidth()+.65));
            var at=model.body.getLocation().add(0,model.body.getHeight()*model.settings.height()+Math.sin(phase)*.035,0);
            at.setYaw(model.settings.followFacing()?model.body.getLocation().getYaw()+(float)(Math.sin(phase)*model.settings.rotationSpeed()*3):(float)(tick*model.settings.rotationSpeed()));at.setPitch(0);
            model.display.move(at,(float)(width*model.settings.scale()*pulse));
        }
    }

    @EventHandler public void attack(BossAttackEvent event) {
        var model=attached.get(event.boss());
        if(model==null || !plugin.customEncounter.special(model.body,event.attack()))return;
        if(event.stage()==BossAttackEvent.Stage.CHARGE)model.charging=true;
        else if(event.stage()==BossAttackEvent.Stage.RELEASE){model.charging=false;model.released=Bukkit.getCurrentTick();}
        // One sound per cast stage; repeated projectile impacts do not create an audio storm.
        if(event.stage()==BossAttackEvent.Stage.IMPACT)return;
        if(Bukkit.getCurrentTick()<model.nextSound)return;
        model.nextSound=Bukkit.getCurrentTick()+4;
        var definition=BossCatalog.get(model.body.getPersistentDataContainer().get(new NamespacedKey("cazajefes","boss_type"),org.bukkit.persistence.PersistentDataType.STRING));
        if(definition!=null)plugin.cinematics.play(model.body,definition,event.stage()==BossAttackEvent.Stage.CHARGE?BossStyle.Beat.PREPARE:BossStyle.Beat.IMPACT);
    }

    @EventHandler(priority=EventPriority.MONITOR,ignoreCancelled=true)
    public void menu(InventoryOpenEvent event) {
        var inventory=event.getInventory();
        var holder=inventory.getHolder();
        if(holder==null || !holder.getClass().getName().startsWith("dev.cazajefes."))return;
        if(!plugin.getConfig().getBoolean("visual-pack.menu-icons",true))return;
        // Copies in read-only menus only; recipe ingredients and owned items keep their identity.
        for(int slot=0;slot<inventory.getSize();slot++) {
            ItemStack original=inventory.getItem(slot);if(original==null)continue;
            ItemStack item=VisualPackItems.decorate(original.clone());
            var meta=item.getItemMeta();
            if(!meta.hasCustomModelData()) {
                int model=switch(item.getType()){
                    case NETHER_STAR->620300; case ARROW->620301; case ENCHANTED_BOOK,BOOK->620302;
                    case DIAMOND_CHESTPLATE,NETHERITE_CHESTPLATE->620303; case DIAMOND_SWORD,NETHERITE_SWORD->620304;
                    case BOW->620305; case CROSSBOW->620306; case TRIDENT->620307;
                    case BLACK_STAINED_GLASS_PANE->620308;
                    case BLUE_STAINED_GLASS_PANE,CYAN_STAINED_GLASS_PANE,LIGHT_BLUE_STAINED_GLASS_PANE->620309;
                    default->0;};
                if(model!=0){meta.setCustomModelData(model);item.setItemMeta(meta);}
            }
            inventory.setItem(slot,item);
        }
    }

    Component heading(Player player,Component title) {
        if(!ready(player) || !plugin.getConfig().getBoolean("visual-pack.menu-background",true))return title;
        return Component.text("\uE101\uE100\uE102",NamedTextColor.WHITE).font(GUI)
            .append(title.font(NamespacedKey.minecraft("default")));
    }

    void command(CommandSender sender,String[] args) {
        if(!(sender instanceof Player player)){sender.sendMessage("Este comando requiere un jugador.");return;}
        if(args.length>1&&args[1].equalsIgnoreCase("figuras")){if(ready(player))gallery.open(player,0);else{player.sendMessage("§eEspera a que termine de cargarse el paquete para abrir la galería.");plugin.cinematics.offer(player);}return;}
        if(args.length>1 && args[1].equalsIgnoreCase("local")){
            if(!player.hasPermission("cazajefes.admin")){player.sendMessage("No tienes permiso para activar la prueba local.");return;}
            if(plugin.cinematics.required()){player.sendMessage("§eEl paquete es obligatorio y su carga se verifica automáticamente. Usa /ri pack cargar si aún no se ha enviado.");return;}
            localPreview.add(player.getUniqueId());
            player.sendMessage("§bPaquete local activado: instala antes CazaJefes-Visual.zip en tus paquetes de recursos.");
        } else if(args.length>1 && args[1].equalsIgnoreCase("off"))localPreview.remove(player.getUniqueId());
        else if(args.length>1 && args[1].equalsIgnoreCase("cargar"))plugin.cinematics.offer(player);
        player.sendMessage(ready(player)?"§aRecursos de CazaJefes activos. Abre /bestiario o /rares y despierta un jefe.":"§ePaquete pendiente de carga. Usa /ri pack cargar y acepta los recursos del servidor.");
        if(player.hasPermission("cazajefes.admin"))player.sendMessage("§7SHA-1 del paquete ofrecido: "+plugin.cinematics.deliveryHash());
    }
    @EventHandler public void quit(PlayerQuitEvent event){localPreview.remove(event.getPlayer().getUniqueId());}
    void remove(UUID id){var model=attached.remove(id);if(model!=null)model.display.close();}
    void stop(){task.cancel();for(var model:attached.values())model.display.close();attached.clear();localPreview.clear();}
}
