package dev.cazajefes;
import com.google.gson.*;
import java.nio.file.*;
import java.util.*;
import org.bukkit.*;
import org.bukkit.attribute.Attribute;
import org.bukkit.entity.*;
import org.bukkit.event.*;
import org.bukkit.event.entity.*;
import org.bukkit.event.inventory.*;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.world.*;
import org.bukkit.inventory.*;
import org.bukkit.persistence.PersistentDataType;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;

/** Safe training targets are never registered as bosses: no loot, victories or phase events. */
final class CombatLab implements Listener {
 static final NamespacedKey KEY=new NamespacedKey("cazajefes","training_dummy");
 private record Dummy(UUID entity,UUID owner,long until){}
 private final CazaJefesPlugin plugin;
 private final Map<UUID,Dummy> dummies=new HashMap<>();
 private final Map<UUID,CombatSample> reports=new HashMap<>();
 private final Map<UUID,UUID> selected=new HashMap<>();
 private final org.bukkit.scheduler.BukkitTask timer;
 private JsonObject settings=new JsonObject();
 CombatLab(CazaJefesPlugin plugin){this.plugin=plugin;reload();for(World world:Bukkit.getWorlds())for(Entity entity:world.getEntities())if(dummy(entity))entity.remove();timer=Bukkit.getScheduler().runTaskTimer(plugin,this::tick,20,20);}
 static boolean dummy(Entity entity){return entity!=null&&entity.getPersistentDataContainer().has(KEY,PersistentDataType.BYTE);}
 void reload(){try{Path file=plugin.getDataFolder().toPath().resolve("training-room.json");JsonObject value=Files.exists(file)?JsonParser.parseString(Files.readString(file)).getAsJsonObject():new JsonObject();if(!value.has("enabled"))value.addProperty("enabled",true);for(var entry:Map.of("health",1024,"windowSeconds",30,"timeoutSeconds",600,"maximumDummies",16,"simulatedHitDamage",2).entrySet())if(!value.has(entry.getKey()))value.addProperty(entry.getKey(),entry.getValue());Files.writeString(file,new GsonBuilder().setPrettyPrinting().create().toJson(value)+"\n");settings=value;}catch(Exception error){plugin.getLogger().warning("No se pudo cargar training-room.json; se conserva la configuración: "+error.getMessage());}}
 private int number(String key,int fallback,int min,int max){return (int)BossTuning.number(settings,key,fallback,min,max);}
 private CombatSample sample(Player player){if(!reports.containsKey(player.getUniqueId())&&reports.size()>=256){reports.entrySet().removeIf(e->System.currentTimeMillis()-e.getValue().touched()>300000);if(reports.size()>=256)return new CombatSample();}return reports.computeIfAbsent(player.getUniqueId(),id->new CombatSample());}
 void command(org.bukkit.command.CommandSender sender,String[] args){
  if(!(sender instanceof Player player)){sender.sendMessage("La sala de pruebas requiere un jugador.");return;}
  String action=args.length>1?args[1].toLowerCase(Locale.ROOT):"ver";
  switch(action){case "crear"->create(player);case "retirar"->removeOwner(player.getUniqueId());case "reiniciar"->{reports.remove(player.getUniqueId());open(player);}default->open(player);}
 }
 private boolean admin(Player player){return player.hasPermission("rareitemhunter.admin.diagnostico")||player.hasPermission("cazajefes.admin");}
 void create(Player player){
  if(!BossTuning.flag(settings,"enabled",true)){player.sendMessage("§bPruebas §8» §7La creación de objetivos está desactivada en este servidor.");return;}
  if(!admin(player)){player.sendMessage("§bPruebas §8» §7Un administrador debe colocar el muñeco con /ri pruebas crear.");return;}
  if(dummies.size()>=number("maximumDummies",16,1,64)&&dummies.values().stream().noneMatch(d->d.owner().equals(player.getUniqueId()))){player.sendMessage("§bPruebas §8» §7Se alcanzó el límite de muñecos.");return;}
  Location at=player.getLocation().add(player.getLocation().getDirection().setY(0).normalize().multiply(3));
  if(!at.getBlock().isPassable()||!at.clone().add(0,1,0).getBlock().isPassable()||at.clone().add(0,-1,0).getBlock().isPassable()){player.sendMessage("§bPruebas §8» §7Necesitas suelo firme y dos bloques libres delante.");return;}
  Zombie body=at.getWorld().spawn(at,Zombie.class,CreatureSpawnEvent.SpawnReason.CUSTOM,z->{z.getPersistentDataContainer().set(KEY,PersistentDataType.BYTE,(byte)1);z.setAI(false);z.setGravity(true);z.setSilent(true);z.setPersistent(false);z.setRemoveWhenFarAway(false);z.setCanPickupItems(false);z.setCollidable(false);z.setAdult();z.getEquipment().clear();z.getAttribute(Attribute.MAX_HEALTH).setBaseValue(number("health",1024,20,1024));z.setHealth(z.getMaxHealth());z.getAttribute(Attribute.ARMOR).setBaseValue(0);z.getAttribute(Attribute.ATTACK_DAMAGE).setBaseValue(0);z.customName(Component.text("Objetivo de práctica",NamedTextColor.AQUA));z.setCustomNameVisible(true);});
  if(!body.isValid())return;removeOwner(player.getUniqueId());dummies.put(body.getUniqueId(),new Dummy(body.getUniqueId(),player.getUniqueId(),System.currentTimeMillis()+1000L*number("timeoutSeconds",600,30,3600)));selected.put(player.getUniqueId(),body.getUniqueId());player.sendMessage("§b§lSALA DE PRUEBAS §8» §fGolpea al objetivo con tu equipo. §7Usa /ri pruebas para consultar daño, activaciones y recargas.");
 }
 private void removeOwner(UUID owner){for(var data:List.copyOf(dummies.values()))if(data.owner().equals(owner))remove(data.entity());}
 private void remove(UUID id){Entity entity=Bukkit.getEntity(id);if(entity!=null)entity.remove();dummies.remove(id);selected.values().removeIf(value->value.equals(id));}
 private Player source(Entity entity){return entity instanceof Player player?player:entity instanceof Projectile shot&&shot.getShooter() instanceof Player player?player:null;}
 @EventHandler(priority=EventPriority.HIGHEST,ignoreCancelled=true) public void protect(EntityDamageEvent event){
  if(dummy(event.getEntity())&&event.getEntity() instanceof LivingEntity target){if(!(event instanceof EntityDamageByEntityEvent hit)||source(hit.getDamager())==null){event.setCancelled(true);return;}double damage=event.getFinalDamage();if(damage>0)SafeDamage.scale(event,Math.min(1,Math.max(0,target.getHealth()-1)/damage));}
  if(event instanceof EntityDamageByEntityEvent hit&&dummy(hit.getDamager())&&hit.getEntity() instanceof Player player){double damage=event.getFinalDamage();if(damage>0)SafeDamage.scale(event,Math.min(1,Math.max(0,player.getHealth()-1)/damage));}
 }
 @EventHandler(priority=EventPriority.MONITOR,ignoreCancelled=true) public void hit(EntityDamageByEntityEvent event){
  if(!dummy(event.getEntity())||event.getFinalDamage()<=0)return;Player player=source(event.getDamager());if(player==null)return;selected.put(player.getUniqueId(),event.getEntity().getUniqueId());sample(player).hit(System.currentTimeMillis(),event.getFinalDamage());
 }
 @EventHandler public void proc(dev.cazajefes.api.event.RareProcEvent event){Player player=Bukkit.getPlayer(event.owner());Entity target=Bukkit.getEntity(event.target());if(player!=null&&(dummy(target)||event.defensive()&&target==player&&nearSelected(player))){if(dummy(target))selected.put(player.getUniqueId(),target.getUniqueId());sample(player).proc(System.currentTimeMillis(),event.rare(),event.level(),event.defensive(),event.cooldownSeconds());}}
 @EventHandler(priority=EventPriority.HIGHEST) public void fire(EntityCombustEvent event){if(dummy(event.getEntity()))event.setCancelled(true);}
 @EventHandler(priority=EventPriority.HIGHEST) public void transform(EntityTransformEvent event){if(dummy(event.getEntity()))event.setCancelled(true);}
 @EventHandler public void death(EntityDeathEvent event){if(dummy(event.getEntity())){event.getDrops().clear();event.setDroppedExp(0);dummies.remove(event.getEntity().getUniqueId());}}
 @EventHandler public void load(ChunkLoadEvent event){for(Entity entity:event.getChunk().getEntities())if(dummy(entity)&&!dummies.containsKey(entity.getUniqueId()))entity.remove();}
 @EventHandler public void unload(ChunkUnloadEvent event){for(Entity entity:event.getChunk().getEntities())if(dummy(entity))remove(entity.getUniqueId());}
 @EventHandler public void quit(PlayerQuitEvent event){removeOwner(event.getPlayer().getUniqueId());reports.remove(event.getPlayer().getUniqueId());selected.remove(event.getPlayer().getUniqueId());}
 private static final class Panel implements InventoryHolder {Inventory inventory;final MenuActionGate gate=new MenuActionGate();final Map<Integer,Runnable> actions=new HashMap<>();public Inventory getInventory(){return inventory;}}
 void open(Player player){Panel panel=new Panel();panel.inventory=Bukkit.createInventory(panel,54,PremiumStyle.heading("Sala de pruebas",NamedTextColor.AQUA));RecipePresentation.frame(panel.inventory,Material.BLUE_STAINED_GLASS_PANE);CombatSample report=sample(player);long now=System.currentTimeMillis();int seconds=number("windowSeconds",30,5,120);
  panel.inventory.setItem(4,PremiumStyle.tile(Material.TARGET,"Tu equipo, tus resultados",NamedTextColor.AQUA,true,"Objetivo sin protección de boss ni recompensas.","Últimos "+seconds+" segundos · El daño muestra HP reales.","1 corazón = 2 HP. Un boss real puede mitigar más."));
  panel.inventory.setItem(10,PremiumStyle.tile(Material.IRON_SWORD,"Daño: "+decimal(report.damage(now,seconds))+" HP",NamedTextColor.GOLD,true,report.hits(now,seconds).size()+" impactos con daño a vida."));
  panel.inventory.setItem(13,PremiumStyle.tile(Material.CLOCK,"Ritmo: "+decimal(report.dps(now,seconds))+" HP/s",NamedTextColor.AQUA,true,"Promedio desde el primer impacto de la muestra.","La recarga de cada rare se indica debajo."));
  panel.inventory.setItem(16,PremiumStyle.tile(Material.SPYGLASS,"Qué significa",NamedTextColor.AQUA,false,"Una activación depende de probabilidad y recarga.","Un golpe bloqueado no cuenta ni fuerza un proc.","Los counters defensivos requieren recibir un golpe.","Las reducciones pasivas se reflejan en el daño; no siempre generan una activación."));
  var procs=report.procs();int[] slots=RareMenuStyle.slots(procs.size());for(int i=0;i<procs.size();i++){var proc=procs.get(i);int slot=slots[i];panel.inventory.setItem(slot,PremiumStyle.tile(Material.MAGMA_CREAM,RareAppearance.title(proc.id())+" "+RareAppearance.roman(proc.level()),proc.defensive()?NamedTextColor.GREEN:NamedTextColor.GOLD,true,proc.defensive()?"Defensa o counter activado":"Rare ofensiva activada","Recarga restante: "+Math.max(0,(proc.until()-now+999)/1000)+" s"));}
  button(panel,39,Material.BOOK,"Guía de counters",()->plugin.counterGuide.open(player,null,0,()->open(player)));button(panel,40,Material.CLOCK,"Actualizar medición",()->open(player));button(panel,41,Material.MILK_BUCKET,"Reiniciar medición",()->{reports.remove(player.getUniqueId());open(player);});
  button(panel,45,Material.SPIDER_EYE,"Probar Poison I · 2 segundos",()->{if(nearSelected(player)&&CombatGuard.eligible(player))player.addPotionEffect(new org.bukkit.potion.PotionEffect(org.bukkit.potion.PotionEffectType.POISON,40,0));open(player);});
  button(panel,47,Material.IRON_CHESTPLATE,"Simular golpe no letal",()->{simulate(player);open(player);});button(panel,49,Material.NETHER_STAR,"Volver a recetas",()->Bukkit.dispatchCommand(player,"rares"));if(admin(player))button(panel,51,Material.TARGET,"Colocar objetivo delante",()->{player.closeInventory();create(player);});player.openInventory(panel.inventory);
 }
 private void button(Panel panel,int slot,Material material,String name,Runnable action){panel.inventory.setItem(slot,PremiumStyle.tile(material,name,NamedTextColor.AQUA,false));panel.actions.put(slot,action);}
 private boolean nearSelected(Player player){UUID id=selected.get(player.getUniqueId());Entity target=id==null?null:Bukkit.getEntity(id);return dummy(target)&&target.getWorld().equals(player.getWorld())&&target.getLocation().distanceSquared(player.getLocation())<=36;}
 private void simulate(Player player){Entity entity=Bukkit.getEntity(selected.getOrDefault(player.getUniqueId(),player.getUniqueId()));if(!(entity instanceof LivingEntity target)||!dummy(target)||!target.getWorld().equals(player.getWorld())||target.getLocation().distanceSquared(player.getLocation())>36||!CombatGuard.eligible(player)){player.sendMessage("§bPruebas §8» §7Acércate a un objetivo y golpéalo primero.");return;}player.damage(number("simulatedHitDamage",2,1,10),target);}
 private static String decimal(double value){return String.format(Locale.ROOT,"%.2f",value);}
 @EventHandler public void click(InventoryClickEvent event){if(!(event.getView().getTopInventory().getHolder() instanceof Panel panel))return;event.setCancelled(true);if(!(event.getWhoClicked() instanceof Player player)||!MenuActions.isActivation(event.getClick(),event.getRawSlot(),54))return;var action=panel.actions.get(event.getRawSlot());if(action!=null)MenuActions.dispatch(plugin,player,panel,panel.gate,action);}
 @EventHandler public void drag(InventoryDragEvent event){if(event.getView().getTopInventory().getHolder() instanceof Panel)event.setCancelled(true);}
 private void tick(){long now=System.currentTimeMillis();for(var data:List.copyOf(dummies.values())){Entity entity=Bukkit.getEntity(data.entity());if(entity==null||!entity.isValid()||data.until()<now){remove(data.entity());continue;}if(entity instanceof LivingEntity body){if(body.getHealth()<body.getMaxHealth()*.2)body.setHealth(body.getMaxHealth());CosmeticFX.emit(Particle.END_ROD,body.getLocation().add(0,body.getHeight()+.2,0),2,.15,.1,.15,0);}}reports.entrySet().removeIf(e->now-e.getValue().touched()>300000);}
 void stop(){timer.cancel();for(UUID id:List.copyOf(dummies.keySet()))remove(id);reports.clear();selected.clear();}
}
