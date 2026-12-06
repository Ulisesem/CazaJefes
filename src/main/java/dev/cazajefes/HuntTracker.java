package dev.cazajefes;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerItemHeldEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.scoreboard.DisplaySlot;
import org.bukkit.scoreboard.Objective;
import org.bukkit.scoreboard.Scoreboard;
import org.bukkit.scoreboard.ScoreboardManager;

public final class HuntTracker implements Listener {
   private final JavaPlugin plugin;
   private final BossManager bosses;
   private final RelicItems items;
   private final Map<UUID, HuntTracker.Session> sessions = new HashMap<>();
   private final BukkitTask task;
   private final Map<UUID,Long> nextArrow=new HashMap<>();
   private final Map<UUID,Long> nextClick=new HashMap<>();
   private final Map<UUID,String> signal=new HashMap<>();
   private final Map<UUID,UUID> activeTargets=new HashMap<>();
   private final Map<UUID,Location> compassTargets=new HashMap<>();

   public HuntTracker(JavaPlugin var1, BossManager var2, RelicItems var3) {
      this.plugin = var1;
      this.bosses = var2;
      this.items = var3;
      this.task = var1.getServer().getScheduler().runTaskTimer(var1, this::update, 1L, 4L);
   }

   static List<BossManager.TrackedEncounter> eggTargets(List<BossManager.TrackedEncounter> all){return all.stream().filter(BossManager.TrackedEncounter::egg).toList();}
   private void update() {
      var encounters=bosses.trackedEncounters();
      double radius=Math.clamp(plugin.getConfig().getDouble("tracker.active-boss-radius",64),16,96);
      for(Player player:Bukkit.getOnlinePlayers()){
         boolean compass=hasCompass(player);
         var selected=HuntDisplay.select(encounters,player.getLocation(),activeTargets.get(player.getUniqueId()),compass,radius);
         if(selected==null){
            clearTracking(player,!compass);
            if(compass)announceSignal(player,"none:"+player.getWorld().getUID(),"✦ Brújula · No hay huevos de bosses activos por el momento en este mundo.");
         }else if(!HuntDisplay.navigates(selected)){
            stopNavigation(player);
            activeTargets.put(player.getUniqueId(),selected.id());
            signal.put(player.getUniqueId(),"active:"+selected.id());
            showTarget(player,selected,selected.location());
         }else{
            activeTargets.remove(player.getUniqueId());
            announceSignal(player,selected.id().toString(),"✦ Brújula · Huevo detectado: "+selected.name());
            Location target=selected.location().clone();
            compassTargets.putIfAbsent(player.getUniqueId(),player.getCompassTarget().clone());player.setCompassTarget(target);
            target.add(.5,.8,.5);drawTrail(player,target);showTarget(player,selected,target);
         }
      }
   }

   private void announceSignal(Player player,String key,String message){if(!key.equals(signal.put(player.getUniqueId(),key)))player.sendMessage(Component.text(message,NamedTextColor.GREEN));}
   private boolean hasCompass(Player var1) {
      return this.items.isTracker(var1.getInventory().getItemInMainHand())||this.items.isTracker(var1.getInventory().getItemInOffHand());
   }

   private void drawTrail(Player player,Location target){
      long now=System.currentTimeMillis();if(now<nextArrow.getOrDefault(player.getUniqueId(),0L))return;
      nextArrow.put(player.getUniqueId(),now+10000);
      Location start=player.getLocation().add(0,.45,0);org.bukkit.util.Vector direction=target.toVector().subtract(start.toVector()).setY(0);if(direction.lengthSquared()<.25)return;
      int index=0;for(var point:CompassArrow.points(direction,direction.length())){Location at=start.clone().add(point);arrowPoint(player,at);if(index++%5==0)for(var spark:CompassArrow.star())arrowPoint(player,at.clone().add(spark));}
   }
   private void arrowPoint(Player player,Location point){CosmeticFX.to(player,Particle.DUST,point,1,0,0,0,0,new Particle.DustOptions(org.bukkit.Color.fromRGB(170,255,30),1.05f));}
   @EventHandler(priority=org.bukkit.event.EventPriority.HIGHEST)
   public void activate(org.bukkit.event.player.PlayerInteractEvent event){
      if((event.getAction()!=org.bukkit.event.block.Action.RIGHT_CLICK_BLOCK&&event.getAction()!=org.bukkit.event.block.Action.RIGHT_CLICK_AIR)||!items.isTracker(event.getItem()))return;
      event.setCancelled(true);Player player=event.getPlayer();long now=System.currentTimeMillis();if(now<nextClick.getOrDefault(player.getUniqueId(),0L))return;nextClick.put(player.getUniqueId(),now+1000);
      var nearest=eggTargets(bosses.trackedEncounters()).stream().filter(e->e.location().getWorld().equals(player.getWorld())).min(java.util.Comparator.comparingDouble(e->e.location().distanceSquared(player.getLocation()))).orElse(null);
      if(nearest==null){update();signal.put(player.getUniqueId(),"none:"+player.getWorld().getUID());player.sendMessage(Component.text("✦ Brújula · No hay huevos de bosses activos por el momento en este mundo.",NamedTextColor.GREEN).decorate(net.kyori.adventure.text.format.TextDecoration.BOLD));}
      else{signal.remove(player.getUniqueId());update();}
   }

   private void showTarget(Player var1, BossManager.TrackedEncounter var2, Location var3) {
      HuntTracker.Session var4 = this.session(var1);
      List var5 = List.of(
         "§6Bosses derrotados: §f"+((CazaJefesPlugin)plugin).statistics.total(var1.getUniqueId()),
         "§7Objetivo",
         "§f" + var2.name(),
         "§6Rango: " + var2.tier() + (var2.mini() ? " • MINI" : ""),
         var2.egg() ? "§eHuevo: clic derecho" : "§cVida: " + (int)Math.ceil(var2.health()) + "/" + (int)var2.maxHealth(),
         "§dDespertó: " + (var2.egg() ? "nadie" : this.shorten(var2.awakenedBy())),
         "§8────────────"
      );
      this.setLines(var4, var5);
      if(!BossWarnings.active(var1))var1.sendActionBar(Component.text(var2.egg()?"➜ "+var2.name()+" · "+(int)var1.getLocation().distance(var3)+" m":"Combate activo · "+var2.name(),NamedTextColor.AQUA));
   }

   private void showNoSignal(Player var1) {
      HuntTracker.Session var2 = this.session(var1);
      this.setLines(var2, List.of("§6Bosses derrotados: §f"+((CazaJefesPlugin)plugin).statistics.total(var1.getUniqueId()),
         "§7Objetivo", "§fSin rastro cercano", "§7No hay huevos o jefes", "§7en este mundo.", "§8────────────"));
   }

   private HuntTracker.Session session(Player var1) {
      return this.sessions.computeIfAbsent(var1.getUniqueId(), var1x -> {
         ScoreboardManager var2 = Bukkit.getScoreboardManager();
         Scoreboard var3 = var2.getNewScoreboard();
         Objective var4 = var3.registerNewObjective("cazajefes", "dummy", Component.text("CAZA DE JEFES", NamedTextColor.LIGHT_PURPLE));
         var4.setDisplaySlot(DisplaySlot.SIDEBAR);
         HuntTracker.Session var5 = new HuntTracker.Session(var1.getScoreboard(), var3, var4);
         var1.setScoreboard(var3);
         return var5;
      });
   }

   private void setLines(HuntTracker.Session var1, List<String> var2) {
      if(var1.lines.equals(var2))return;var1.lines=List.copyOf(var2);
      for (String var4 : var1.board.getEntries()) {
         var1.board.resetScores(var4);
      }

      int var6 = var2.size();

      for (String var5 : var2) {
         var1.objective.getScore(var5).setScore(var6--);
      }
   }

   private String shorten(String var1) {
      if (var1 != null && !var1.isBlank()) {
         return var1.length() > 13 ? var1.substring(0, 12) + "…" : var1;
      } else {
         return "?";
      }
   }

   private void stopNavigation(Player player){nextArrow.remove(player.getUniqueId());Location previous=compassTargets.remove(player.getUniqueId());if(previous!=null)player.setCompassTarget(previous.getWorld().equals(player.getWorld())?previous:player.getWorld().getSpawnLocation());}
   private void restore(Player var1){clearTracking(var1,true);}
   private void clearTracking(Player var1,boolean resetSignal) {
      if(resetSignal)signal.remove(var1.getUniqueId());activeTargets.remove(var1.getUniqueId());stopNavigation(var1);
      HuntTracker.Session var2 = this.sessions.remove(var1.getUniqueId());
      if (var2 != null && var1.getScoreboard() == var2.board) {
         var1.setScoreboard(var2.previous);
      }
   }

   @EventHandler
   public void onQuit(PlayerQuitEvent var1) {
      activeTargets.remove(var1.getPlayer().getUniqueId());nextClick.remove(var1.getPlayer().getUniqueId());this.sessions.remove(var1.getPlayer().getUniqueId());compassTargets.remove(var1.getPlayer().getUniqueId());nextArrow.remove(var1.getPlayer().getUniqueId());signal.remove(var1.getPlayer().getUniqueId());
   }

   @EventHandler
   public void onHotbarChange(PlayerItemHeldEvent var1) {
      this.plugin.getServer().getScheduler().runTask(this.plugin, this::update);
   }

   public void stop() {
      this.task.cancel();

      for (Player var2 : Bukkit.getOnlinePlayers()) {
         this.restore(var2);
      }

      this.sessions.clear();activeTargets.clear();nextClick.clear();nextArrow.clear();signal.clear();
   }

   private static final class Session {final Scoreboard previous,board;final Objective objective;List<String> lines=List.of();Session(Scoreboard previous,Scoreboard board,Objective objective){this.previous=previous;this.board=board;this.objective=objective;}}
}
