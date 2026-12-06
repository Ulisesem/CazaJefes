package dev.cazajefes;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.TextComponent;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.title.Title;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.Registry;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.boss.BarColor;
import org.bukkit.boss.BarFlag;
import org.bukkit.boss.BarStyle;
import org.bukkit.boss.BossBar;
import org.bukkit.entity.Ageable;
import org.bukkit.entity.Bee;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Mob;
import org.bukkit.entity.Piglin;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.entity.EntityCombustEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.entity.EntityTargetLivingEntityEvent;
import org.bukkit.event.entity.EntityTransformEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.world.ChunkLoadEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.util.NumberConversions;
import org.bukkit.util.Vector;

public final class BossManager implements Listener {
   private final JavaPlugin plugin;
   private final NamespacedKey bossKey;
   private final NamespacedKey encounterKey;
   private final NamespacedKey typeKey;
   private final NamespacedKey awakenerKey;
   private final NamespacedKey minionKey;
   private final RelicItems relicItems;
   private final Map<UUID, BossManager.Encounter> encounters = new HashMap<>();
   private final Map<String, BossManager.Encounter> eggsByBlock = new HashMap<>();
   private final Map<UUID, BukkitTask> attacks = new HashMap<>();
   private final Map<UUID, BukkitTask> barTasks = new HashMap<>();
   private final Map<UUID, BukkitTask> eggEffects = new HashMap<>();
   private final Map<UUID, BossBar> healthBars = new HashMap<>();

   public BossManager(JavaPlugin var1, NamespacedKey var2, RelicItems var3) {
      this.plugin = var1;
      this.relicItems = var3;
      this.bossKey = new NamespacedKey(var1, BossKeys.BOSS);
      this.encounterKey = new NamespacedKey(var1, "encounter_id");
      this.typeKey = new NamespacedKey(var1, "boss_type");
      this.awakenerKey = new NamespacedKey(var1, "awakened_by");
      this.minionKey = new NamespacedKey(var1, "boss_minion");
      this.restoreEggs();
      var1.getServer().getScheduler().runTask(var1, this::normalizeLoadedCombatants);
   }

   private void normalizeLoadedCombatants() {
      for (World var2 : this.plugin.getServer().getWorlds()) {
         for (Entity var4 : var2.getEntities()) {
            if (var4 instanceof LivingEntity var5) {
               PersistentDataContainer var6 = var5.getPersistentDataContainer();
               if (var6.has(this.bossKey, PersistentDataType.BYTE)) {
                  var5.removePotionEffect(PotionEffectType.RESISTANCE);
                  AttributeInstance var7 = var5.getAttribute(Attribute.ARMOR);
                  if (var7 != null) {
                     var7.setBaseValue(0.0);
                  }

                  resumeBoss(var5);
                  var5.setInvulnerable(false);
                  if (var5 instanceof Mob var8) {
                     var8.setAI(false);
                  }
               } else if (var6.has(this.minionKey, PersistentDataType.BYTE)) {
                  var5.removePotionEffect(PotionEffectType.RESISTANCE);
                  AttributeInstance var9 = var5.getAttribute(Attribute.ARMOR);
                  if (var9 != null) {
                     var9.setBaseValue(0.0);
                  }

                  AttributeInstance var10 = var5.getAttribute(Attribute.KNOCKBACK_RESISTANCE);
                  if (var10 != null) {
                     var10.setBaseValue(0.1);
                  }
               }
            }
         }
      }
   }

   @EventHandler
   public void onChunkLoad(ChunkLoadEvent event) {
      for (Entity entity:event.getChunk().getEntities()) if (entity instanceof LivingEntity living
          && entity.getPersistentDataContainer().has(bossKey,PersistentDataType.BYTE)) resumeBoss(living);
   }
   @EventHandler
   public void onChunkUnload(org.bukkit.event.world.ChunkUnloadEvent event) {
      for (Entity entity:event.getChunk().getEntities()) if (entity instanceof LivingEntity living
          && entity.getPersistentDataContainer().has(bossKey,PersistentDataType.BYTE)) {
         try {
            UUID id=UUID.fromString(entity.getPersistentDataContainer().get(encounterKey,PersistentDataType.STRING));
            BukkitTask task=attacks.remove(id);if(task!=null)task.cancel();removeBossBar(id);encounters.remove(id);
            ((CazaJefesPlugin)plugin).customEncounter.remove(living.getUniqueId());
            living.setInvulnerable(false);living.setAI(false);
         } catch (IllegalArgumentException invalid) { plugin.getLogger().warning("Boss con encuentro inválido al descargar chunk"); }
      }
   }
   private void resumeBoss(LivingEntity boss) {
      PersistentDataContainer data=boss.getPersistentDataContainer();
      BossCatalog.Definition definition=BossCatalog.get(data.get(typeKey,PersistentDataType.STRING));
      if (definition==null) return;
      ArenaBoundary.pin(boss,boss.getLocation());
      try {
         UUID id=UUID.fromString(data.get(encounterKey,PersistentDataType.STRING));
         data.set(typeKey,PersistentDataType.STRING,definition.id()); boss.customName(bossDisplay(definition));
         encounters.put(id,new Encounter(id,definition,boss.getLocation(),boss,data.getOrDefault(awakenerKey,PersistentDataType.STRING,"")));
         startBossSystems(id,boss,definition,plugin.getConfig().getLong("bosses.attack-interval-ticks",10));
      } catch (IllegalArgumentException invalid) { plugin.getLogger().warning("Boss con identificador de encuentro inválido: " + boss.getUniqueId()); }
   }

   public List<String> bossIds() {
      return BossCatalog.ids();
   }

   public String bossName(String var1) {
      BossCatalog.Definition var2 = BossCatalog.get(var1);
      return var2 == null ? null : var2.name();
   }

   public boolean placeEggNear(String id,Player player) {
      Block target=player.getTargetBlockExact(8);
      if(target!=null&&placeEgg(id,target.getRelative(BlockFace.UP).getLocation()))return true;
      if(target==null&&placeEgg(id,player.getEyeLocation().add(player.getEyeLocation().getDirection().multiply(4)).getBlock().getLocation()))return true;
      Location base=player.getLocation().getBlock().getLocation();
      for(int[] offset:new int[][]{{2,0},{-2,0},{0,2},{0,-2},{2,2},{-2,-2}})
         for(int dy:new int[]{0,-1,1})if(placeEgg(id,base.clone().add(offset[0],dy,offset[1])))return true;
      return false;
   }

   public boolean placeEgg(String var1, Location var2) {
      if(var2.getWorld()==null||var2.getY()<=var2.getWorld().getMinHeight()||var2.getY()+1>=var2.getWorld().getMaxHeight())return false;
      BossCatalog.Definition var3 = BossCatalog.get(var1);
      if (var3 != null && var2.getWorld() != null) {
         Block var4 = var2.getBlock();
         if (!var4.isEmpty() || !var4.getRelative(BlockFace.UP).isEmpty() || this.eggsByBlock.containsKey(this.key(var2))) {
            return false;
         } else {
            Block var5 = var4.getRelative(BlockFace.DOWN);
            String var6 = var5.getBlockData().getAsString();
            if (!EggPlacement.allowed(var4.isEmpty(),var4.getRelative(BlockFace.UP).isEmpty(),EggPlacement.support(var5.isEmpty(),var5.getType().isOccluding(),var5.getState() instanceof org.bukkit.block.TileState),var5.getState() instanceof org.bukkit.block.TileState,
                this.eggsByBlock.containsKey(this.key(var5.getLocation())) || this.eggsByBlock.containsKey(this.key(var4.getRelative(BlockFace.UP).getLocation())))) return false;
            var5.setType(Material.BEDROCK,false);
            var4.setType(Material.DRAGON_EGG, false);
            UUID var7 = UUID.randomUUID();
            BossManager.Encounter var8 = new BossManager.Encounter(var7, var3, var4.getLocation(), null, "", var6);
            this.encounters.put(var7, var8);
            this.eggsByBlock.put(this.key(var4.getLocation()), var8);
            this.saveEggs();
            this.startEggEffects(var8);
            CombatVisuals.egg(var4.getLocation().add(.5,.7,.5),var3,0);
            var4.getWorld().playSound(var4.getLocation(), Sound.BLOCK_RESPAWN_ANCHOR_CHARGE, 1.2F, 0.6F);
            return true;
         }
      } else {
         return false;
      }
   }

   public LivingEntity spawnBoss(String var1, Location var2, String var3) {return spawnBoss(var1,var2,var3,false);}
   private LivingEntity spawnBoss(String var1, Location var2, String var3,boolean fromEgg) {
      BossCatalog.Definition var4 = BossCatalog.get(var1);
      if (var4 != null && var2.getWorld() != null) {
         LivingEntity var5;
         try {
            Entity var6 = var2.getWorld().spawnEntity(var2,var4.entityType(),org.bukkit.event.entity.CreatureSpawnEvent.SpawnReason.CUSTOM,entity->{entity.setVisibleByDefault(false);if(entity instanceof LivingEntity body){body.setAI(false);body.setGravity(false);}entity.getPersistentDataContainer().set(this.bossKey,PersistentDataType.BYTE,(byte)1);entity.getPersistentDataContainer().set(this.typeKey,PersistentDataType.STRING,var4.id());});
            if (!(var6 instanceof LivingEntity var7)) {
               var6.remove();
               return null;
            }

            var5 = var7;
            if(var5 instanceof org.bukkit.entity.Slime slime)slime.setSize(4); // Set native size BEFORE custom attributes.
         } catch (IllegalArgumentException var18) {
            this.plugin.getLogger().warning("No se pudo crear el jefe " + var4.id() + " en este servidor: "+var18.getMessage());
            return null;
         }

         if(!var5.isValid()){plugin.getLogger().warning("Aparición cancelada por el servidor u otro plugin: "+var4.id());var5.remove();return null;}
         var hatchBounds=var5.getBoundingBox();
         double hatchInitialScale=var5.getAttribute(Attribute.SCALE)==null?1:var5.getAttribute(Attribute.SCALE).getValue();
         UUID var19 = UUID.randomUUID();
         var5.customName(this.bossDisplay(var4));
         var5.setCustomNameVisible(true);
         var5.setPersistent(true);
         var5.setRemoveWhenFarAway(false);
         PersistentDataContainer var20 = var5.getPersistentDataContainer();
         var20.set(this.bossKey, PersistentDataType.BYTE, (byte)1);
         var20.set(this.encounterKey, PersistentDataType.STRING, var19.toString());
         var20.set(this.typeKey, PersistentDataType.STRING, var4.id());
         var20.set(this.awakenerKey, PersistentDataType.STRING, var3);
         double var8 = var4.custom().scale();
         double var10 = var4.custom().health();
         double var12 = var4.custom().damage();
         this.setAttribute(var5, Attribute.MAX_HEALTH, var10);
         this.setAttribute(var5, Attribute.ATTACK_DAMAGE, var12);
         this.setAttribute(var5, Attribute.KNOCKBACK_RESISTANCE, Math.min(1.0, 0.45 + var4.tier().ordinal() * 0.12));
         double var14 = var4.id().equals("kitsar_acechador_carmesi")
            ? 0.28
            : (
               var4.id().equals("melisara_emperatriz_del_enjambre")
                  ? 0.38
                  : (var4.id().equals("brakk_colmillo_del_averno") ? 0.43 : (var4.id().equals("volkar_corazon_del_cataclismo") ? 0.27 : 0.28 + var4.tier().ordinal() * 0.025))
            );
         this.setAttribute(var5, Attribute.MOVEMENT_SPEED, var4.custom().options().speed(var14));
         if (var5 instanceof Bee var16 && var4.id().equals("melisara_emperatriz_del_enjambre")) {
            var16.setAnger(24000);
         }

         if (var5 instanceof Piglin var21) {
            var21.setImmuneToZombification(true);
         }

         BossEffects.apply(var5,BossEffects.effect(PotionEffectType.SPEED, 100, var4.id().equals("kitsar_acechador_carmesi")?0:1, true, false));
         this.setScale(var5, var8);
         var5.setHealth(Math.min(var10, var5.getAttribute(Attribute.MAX_HEALTH).getValue()));
         AnimalBossSizing.apply(var5,var4);MiniBossSizing.apply(var5,var4);
         if(fromEgg){
            var hatchConfig=BossTuning.section(var4,"hatching");
            var hatchScale=var5.getAttribute(Attribute.SCALE);
            double currentScale=hatchScale==null?1:hatchScale.getValue();
            double baseWidth=Math.max(hatchBounds.getWidthX(),hatchBounds.getWidthZ())/Math.max(.01,hatchInitialScale);
            double baseHeight=hatchBounds.getHeight()/Math.max(.01,hatchInitialScale);
            if(var5 instanceof org.bukkit.entity.Shulker)baseHeight=Math.max(2,baseHeight);
            final double openingHeight=baseHeight;
            var sizes=HatchAdaptation.choices(currentScale,baseWidth,openingHeight,BossTuning.number(hatchConfig,"minimumScale",.25,.25,2),
                hatchScale!=null&&var4.custom().options().compactBody()&&BossTuning.flag(hatchConfig,"compactFallback",true));
            var rejected=new java.util.LinkedHashSet<String>();
            final LivingEntity openingBoss=var5;
            boolean opened=HatchAdaptation.open(sizes,scale->{if(hatchScale!=null)hatchScale.setBaseValue(scale);},
                scale->HatchSpace.clear(openingBoss,baseWidth*scale,openingHeight*scale,((CazaJefesPlugin)plugin).terrain,hatchConfig,rejected));
            if(!opened){plugin.getLogger().warning("[Apertura "+plugin.getPluginMeta().getVersion()+"] "+var4.id()+" en "+var2.getWorld().getName()+" "+var2.getBlockX()+","+var2.getBlockY()+","+var2.getBlockZ()+" · escalas="+sizes+" · restricciones="+rejected);var5.remove();return null;}
         }
         fitBossBody(var5,var4);
         // Egg clearance already validates the chosen scaled volume. The native bounding box may still reflect the pre-scale body this tick.
         if(!fromEgg&&!((CazaJefesPlugin)plugin).safety.place(var5)){plugin.getLogger().warning("Sin espacio seguro para "+var4.id()+" en "+var2.getWorld().getName()+" "+var2.getBlockX()+","+var2.getBlockY()+","+var2.getBlockZ());var5.remove();return null;}
         ArenaBoundary.pin(var5,var5.getLocation());
         this.encounters.put(var19, new BossManager.Encounter(var19, var4, var5.getLocation(), var5, var3));
         long var22 = this.plugin.getConfig().getLong("bosses.attack-interval-ticks", 50L);
         this.startBossSystems(var19, var5, var4, var22);
         var5.getWorld().playSound(var5.getLocation(), Sound.ENTITY_WITHER_SPAWN, 1.5F, 0.65F);
         CombatVisuals.awakening(var5.getLocation(),var4);
         return var5;
      }
      return null;
   }

   private Component bossDisplay(BossCatalog.Definition var1) {
      String var2 = var1.mini() ? "MINI JEFE • " : "";
      return ((TextComponent)Component.text(var2 + var1.name(), var1.tier().color).decorate(TextDecoration.BOLD)).decoration(TextDecoration.ITALIC, false);
   }

   private void startBossSystems(UUID var1, LivingEntity var2, BossCatalog.Definition var3, long var4) {
      var owner=(CazaJefesPlugin)plugin;
      if(!owner.customEncounter.owns(var2)){
         BossIntegrity.restore(var2);
         AnimalBossSizing.apply(var2,var3);
         MiniBossSizing.apply(var2,var3);
         fitBossBody(var2,var3);
         var2.getPersistentDataContainer().set(typeKey,PersistentDataType.STRING,var3.id());
         BossEquipment.apply(var2,var3);
         ThrownAxeHand.restore(var2,plugin);
         owner.customEncounter.attach(var2,var3);
         plugin.getServer().getScheduler().runTask(plugin,()->{
            if(var2.isValid()&&!var2.isDead())fitBossBody(var2,var3);
         });
      }
      owner.auras.track(var2,var3);
      if (!this.healthBars.containsKey(var1)) {
         BossBar var8 = Bukkit.createBossBar("", this.barColor(var3.tier()), BarStyle.SEGMENTED_12, new BarFlag[0]);
         var8.setVisible(true);
         this.healthBars.put(var1, var8);
         this.barTasks.put(var1, this.plugin.getServer().getScheduler().runTaskTimer(this.plugin, () -> this.updateBossBar(var1, var2, var3, var8), 1L, 5L));
      }
   }

   private BarColor barColor(BossCatalog.Tier var1) {
      return switch (var1) {
         case COMMON -> BarColor.GREEN;
         case RARE -> BarColor.BLUE;
         case EPIC -> BarColor.PURPLE;
         case LEGENDARY -> BarColor.YELLOW;
         case MYTHIC -> BarColor.RED;
         case ABYSSAL -> BarColor.PURPLE;
      };
   }

   private void updateBossBar(UUID var1, LivingEntity var2, BossCatalog.Definition var3, BossBar var4) {
      if (var2.isValid() && !var2.isDead()) {
         double var5 = Math.max(1.0, var2.getAttribute(Attribute.MAX_HEALTH).getValue());
         var4.setProgress(Math.max(0.0, Math.min(1.0, var2.getHealth() / var5)));
         var4.setTitle(var3.name()+"  "+String.format(java.util.Locale.ROOT,"%.1f / %.0f HP",var2.getHealth(),var5));
         HashSet<Player> var7 = new HashSet<>();

         for (Player var9 : var2.getWorld().getPlayers()) {
            if (var9.getLocation().distanceSquared(var2.getLocation()) <= 4096.0) {
               var7.add(var9);
            }
         }

         for (Player var12 : new HashSet<Player>(var4.getPlayers())) {
            if (!var7.contains(var12)) {
               var12.sendExperienceChange(var12.getExp(), var12.getLevel());
               var4.removePlayer(var12);
            }
         }

         for (Player var13 : var7) {
            if (!var4.getPlayers().contains(var13)) {
               var4.addPlayer(var13);
            }

            var13.sendExperienceChange((float)Math.max(0.0, Math.min(1.0, var2.getHealth() / var5)), (int)Math.ceil(var2.getHealth()));
         }
      } else {
         this.removeBossBar(var1);
      }
   }

   private void removeBossBar(UUID var1) {
      BukkitTask var2 = this.barTasks.remove(var1);
      if (var2 != null) {
         var2.cancel();
      }

      BossBar var3 = this.healthBars.remove(var1);
      if (var3 != null) {
         for (Player var5 : var3.getPlayers()) {
            var5.sendExperienceChange(var5.getExp(), var5.getLevel());
         }

         var3.removeAll();
         var3.setVisible(false);
      }
   }

   public List<BossManager.TrackedEncounter> trackedEncounters() {
      ArrayList var1 = new ArrayList();

      for (BossManager.Encounter var3 : this.encounters.values()) {
         if (var3.boss == null || var3.boss.isValid() && !var3.boss.isDead()) {
            Location var4 = var3.boss == null ? var3.location : var3.boss.getLocation();
            double var5 = var3.boss == null ? 0.0 : var3.boss.getHealth();
            double var7 = var3.boss == null ? 0.0 : var3.boss.getAttribute(Attribute.MAX_HEALTH).getValue();
            var1.add(
               new BossManager.TrackedEncounter(
                  var3.id,
                  var3.definition.id(),
                  var3.definition.name(),
                  var3.definition.tier().display,
                  var3.definition.mini(),
                  var4,
                  var3.boss == null,
                  var5,
                  var7,
                  var3.awakenedBy
               )
            );
         }
      }

      return var1;
   }

   @EventHandler(priority = EventPriority.HIGHEST)
   public void onEggInteract(PlayerInteractEvent var1) {
      if (var1.getAction() == Action.RIGHT_CLICK_BLOCK && var1.getClickedBlock() != null) {
         BossManager.Encounter var2 = this.eggsByBlock.get(this.key(var1.getClickedBlock().getLocation()));
         if(var2==null)var2=this.eggsByBlock.get(this.key(var1.getClickedBlock().getRelative(BlockFace.UP).getLocation()));
         if (var2 != null) {
            var1.setCancelled(true);
            Player var3 = var1.getPlayer();
            boolean hatch=EggActivation.permission(var3.isPermissionSet("cazajefes.hunter.hatch"),var3.hasPermission("cazajefes.hunter.hatch"),var3.hasPermission("rareitemhunter.hunter.hatch"));
            if(!hatch){var3.sendMessage("No tienes permiso para despertar huevos: cazajefes.hunter.hatch.");return;}
            if(!((CazaJefesPlugin)plugin).guard.canAttackBoss(var3)){var3.sendMessage("Despierta el huevo en supervivencia o aventura.");return;}
            var shell=var2.location.getBlock().getState();var2.location.getBlock().setType(Material.AIR,false);
            LivingEntity awakened;try{awakened=this.spawnBoss(var2.definition.id(),var2.location.clone().add(.5,0,.5),var3.getName(),true);}catch(RuntimeException failure){shell.update(true,false);plugin.getLogger().log(java.util.logging.Level.SEVERE,"Error al despertar "+var2.definition.id(),failure);var3.sendMessage("No se pudo despertar; el huevo se ha conservado. Revisa la consola.");return;}
            if(awakened==null){shell.update(true,false);var3.sendMessage("[CazaJefes "+plugin.getPluginMeta().getVersion()+"] No se pudo abrir el huevo incluso ajustando el tamaño. El huevo se conserva; el motivo está en consola bajo [Apertura].");return;}
            for(Player online:plugin.getServer().getOnlinePlayers())online.sendMessage(BossAnnouncements.awakened(var3.getName(),var2.definition));
            this.eggsByBlock.remove(this.key(var2.location));
            this.encounters.remove(var2.id);
            this.stopEggEffects(var2.id);
            var2.location.getBlock().setType(Material.AIR, false);
            this.restoreSupport(var2);
            this.saveEggs();
            CosmeticFX.emit(Particle.EXPLOSION, var2.location.clone().add(0.5, 0.7, 0.5), 1);
            CosmeticFX.emit(Particle.PORTAL, var2.location.clone().add(0.5, 0.6, 0.5), 110, 0.9, 1.0, 0.9, 0.16);
            var2.location.getWorld().playSound(var2.location, Sound.BLOCK_RESPAWN_ANCHOR_DEPLETE, 1.4F, 0.7F);
            var3.showTitle(
               Title.title(
                  Component.text(var3.getName() + " despertó al jefe", var2.definition.tier().color).decorate(TextDecoration.BOLD),
                  Component.text(var2.definition.name(), var2.definition.tier().color)
               )
            );

         }
      }
   }

   @EventHandler
   public void onlyTargetPlayers(EntityTargetLivingEntityEvent var1) {
      PersistentDataContainer var2 = var1.getEntity().getPersistentDataContainer();
      if (!var2.has(this.minionKey, PersistentDataType.BYTE)
         || var1.getTarget() == null
         || !var1.getTarget().getPersistentDataContainer().has(this.bossKey, PersistentDataType.BYTE)
            && !var1.getTarget().getPersistentDataContainer().has(this.minionKey, PersistentDataType.BYTE)) {
         if (var2.has(this.minionKey, PersistentDataType.BYTE)
            && "hoglin_guard".equals(var2.get(new NamespacedKey(this.plugin, "minion_kind"), PersistentDataType.STRING))
            && !var2.has(new NamespacedKey(this.plugin, "guard_active"), PersistentDataType.BYTE)) {
            var1.setCancelled(true);
         } else if (var1.getEntity().getPersistentDataContainer().has(this.bossKey, PersistentDataType.BYTE)) {
            if (var1.getTarget() != null && !(var1.getTarget() instanceof Player)) {
               var1.setCancelled(true);
            }
         }
      } else {
         var1.setCancelled(true);
      }
   }

   @EventHandler(ignoreCancelled = true)
   public void preventBossTransformation(EntityTransformEvent var1) {
      if (var1.getEntity().getPersistentDataContainer().has(this.bossKey, PersistentDataType.BYTE)) {
         var1.setCancelled(true);
      }
   }

   @EventHandler(ignoreCancelled = true)
   public void bossesOnlyDamagePlayers(EntityDamageByEntityEvent var1) {
      if (var1.getEntity() instanceof LivingEntity var2 && var2.getPersistentDataContainer().has(this.bossKey, PersistentDataType.BYTE)) {
         var2.setFireTicks(0);
         String var10 = (String)var2.getPersistentDataContainer().get(this.typeKey, PersistentDataType.STRING);
         if ("brakk_colmillo_del_averno".equals(var10)) {
            Player var4 = var1.getDamager() instanceof Player var7
               ? var7
               : (var1.getDamager() instanceof Projectile var6 && var6.getShooter() instanceof Player var5 ? var5 : null);
            if (var4 != null) {
               for (Entity var19 : var2.getNearbyEntities(30.0, 16.0, 30.0)) {
                  PersistentDataContainer var23 = var19.getPersistentDataContainer();
                  if (var23.has(this.minionKey, PersistentDataType.BYTE)
                     && "hoglin_guard".equals(var23.get(new NamespacedKey(this.plugin, "minion_kind"), PersistentDataType.STRING))) {
                     var23.set(new NamespacedKey(this.plugin, "guard_active"), PersistentDataType.BYTE, (byte)1);
                     if (var19 instanceof Mob var26) {
                        var26.setTarget(var4);
                     }

                     if (var19 instanceof LivingEntity var27) {
                        BossEffects.apply(var27,BossEffects.effect(PotionEffectType.SPEED, 1200, 1, true, false));
                     }
                  }
               }
            }
         }
      }

      LivingEntity var9 = var1.getDamager() instanceof LivingEntity var17
         ? var17
         : (var1.getDamager() instanceof Projectile var14 && var14.getShooter() instanceof LivingEntity var11 ? var11 : null);
      if (var1.getEntity() instanceof Player && var9 != null && var9.getPersistentDataContainer().has(this.bossKey, PersistentDataType.BYTE)) {
         String var12 = (String)var9.getPersistentDataContainer().get(this.typeKey, PersistentDataType.STRING);
         BossCatalog.Definition var15 = BossCatalog.get(var12);

         double var18 = switch (var15 == null ? BossCatalog.Tier.COMMON : var15.tier()) {
            case COMMON -> 4.0;
            case RARE -> 6.0;
            case EPIC -> 8.0;
            case LEGENDARY -> 10.0;
            case MYTHIC -> 12.0;
            case ABYSSAL -> 16.0;
         };
         if(!LightningRetaliation.isActive()&&!AbilityDamage.active())SafeDamage.setBase(var1,var18+(var15==null?6:BattleRules.strengthBonus(var15)));
      }

      if (var9 != null && var9.getPersistentDataContainer().has(this.bossKey, PersistentDataType.BYTE) && !(var1.getEntity() instanceof Player)) {
         boolean var13 = "kitsar_acechador_carmesi".equals(var9.getPersistentDataContainer().get(this.typeKey, PersistentDataType.STRING))
            && var1.getEntity().getPersistentDataContainer().has(this.minionKey, PersistentDataType.BYTE)
            && "fox_sheep".equals(var1.getEntity().getPersistentDataContainer().get(new NamespacedKey(this.plugin, "minion_kind"), PersistentDataType.STRING));
         if (!var13) {
            var1.setCancelled(true);
         }
      }

      if (var9 != null
         && var9.getPersistentDataContainer().has(this.minionKey, PersistentDataType.BYTE)
         && (
            var1.getEntity().getPersistentDataContainer().has(this.bossKey, PersistentDataType.BYTE)
               || var1.getEntity().getPersistentDataContainer().has(this.minionKey, PersistentDataType.BYTE)
         )) {
         var1.setCancelled(true);
      }
   }

   @EventHandler(ignoreCancelled = true)
   public void bossesCannotBurn(EntityCombustEvent var1) {
      if (var1.getEntity().getPersistentDataContainer().has(this.bossKey, PersistentDataType.BYTE)) {
         var1.setCancelled(true);
      }
   }

   @EventHandler(ignoreCancelled = true)
   public void bossesIgnoreFireDamage(EntityDamageEvent var1) {
      if (var1.getEntity().getPersistentDataContainer().has(this.bossKey, PersistentDataType.BYTE)) {
         switch (var1.getCause()) {
            case FIRE:
            case FIRE_TICK:
            case LAVA:
            case HOT_FLOOR:
            case CAMPFIRE:
               var1.setCancelled(true);
         }
      }
   }

   @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
   public void minionsAreDurableAndStayHostile(EntityDamageEvent var1) {
      if (var1.getEntity() instanceof LivingEntity var2) {
         PersistentDataContainer var10 = var2.getPersistentDataContainer();
         if (var10.has(this.minionKey, PersistentDataType.BYTE)) {
            String var4 = (String)var10.get(new NamespacedKey(this.plugin, "minion_kind"), PersistentDataType.STRING);
            if (!"fox_sheep".equals(var4)) {
               if (var2 instanceof Bee var5) {
                  var5.setAnger(24000);
                  Player var6 = var1 instanceof EntityDamageByEntityEvent var8 && var8.getDamager() instanceof Player var7 ? var7 : null;
                  if (var6 != null) {
                     var5.setTarget(var6);
                  }
               }
            }
         }
      }
   }

   @EventHandler
   public void onBossDeath(EntityDeathEvent var1) {
      LivingEntity var2 = var1.getEntity();
      PersistentDataContainer var3 = var2.getPersistentDataContainer();
      if (var3.has(this.minionKey, PersistentDataType.BYTE)) {
         String var12 = (String)var3.get(new NamespacedKey(this.plugin, "minion_parent"), PersistentDataType.STRING);
         String var13 = (String)var3.get(new NamespacedKey(this.plugin, "minion_kind"), PersistentDataType.STRING);
         if ("fox_sheep".equals(var13) && var12 != null) {
            try {
               BossManager.Encounter var14 = this.encounters.get(UUID.fromString(var12));
               if (var14 != null && var14.boss != null && var14.boss.isValid()) {
                  double var15 = var14.boss.getAttribute(Attribute.MAX_HEALTH).getValue();
                  var healing = new org.bukkit.event.entity.EntityRegainHealthEvent(var14.boss,var15 * .05,org.bukkit.event.entity.EntityRegainHealthEvent.RegainReason.CUSTOM);
                  this.plugin.getServer().getPluginManager().callEvent(healing);
                  if(!healing.isCancelled()&&Double.isFinite(healing.getAmount())&&healing.getAmount()>0)var14.boss.setHealth(Math.min(var15,var14.boss.getHealth()+Math.min(var15*.05,healing.getAmount())));
                  CosmeticFX.emit(Particle.HEART, var14.boss.getLocation().add(0.0, 1.0, 0.0), 5, 0.3, 0.4, 0.3, 0.02);
               }
            } catch (Exception var10) {
            }
         }

         var1.getDrops().clear();
         var1.setDroppedExp(0);
         if (var2.getKiller()!=null && ((CazaJefesPlugin)plugin).guard.canAttackBoss(var2.getKiller())
             && Math.random()<LootRules.probability(plugin.getConfig().getDouble("loot.minion-fragment-chance",0.005))) var1.getDrops().add(relicItems.fragment(1));
      } else if (var3.has(this.bossKey, PersistentDataType.BYTE)) {
         UUID var4;
         try {
            var4 = UUID.fromString((String)var3.get(this.encounterKey, PersistentDataType.STRING));
         } catch (Exception var11) {
            return;
         }

         BossManager.Encounter var5 = this.encounters.remove(var4);
         BukkitTask var6 = this.attacks.remove(var4);
         if (var6 != null) {
            var6.cancel();
         }

         this.removeBossBar(var4);
         var1.getDrops().clear();
         var1.setDroppedExp(0);
         BossCatalog.Definition var7 = var5 == null ? BossCatalog.get((String)var3.get(this.typeKey, PersistentDataType.STRING)) : var5.definition;
         if (var7 == null) {
            var7 = BossCatalog.get("gorath_quebrantador_de_mundos");
         }

         String var8 = var2.getKiller() == null ? (String)var3.get(this.awakenerKey, PersistentDataType.STRING) : var2.getKiller().getName();
         if (var8 == null || var8.isBlank()) {
            var8 = "un aventurero";
         }

         NamespacedKey paid = new NamespacedKey(plugin,"loot_paid");
         if (var3.has(paid, PersistentDataType.BYTE)) return;
         var3.set(paid, PersistentDataType.BYTE,(byte)1);
         ((CazaJefesPlugin)plugin).terrain.defeated(var2.getUniqueId());
         ((CazaJefesPlugin)plugin).customEncounter.remove(var2.getUniqueId());
         final boolean credited=((CazaJefesPlugin)plugin).guard.canDrop(var2);
         final BossCatalog.Definition defeated=var7;
         if(credited)((CazaJefesPlugin)plugin).statistics.defeated(var2,defeated,var4);
         final String winner=var8;
         final Location dropLocation=var2.getLocation().clone();
         boolean openSky=BossDeathVisuals.openSky(var2);
         ((CazaJefesPlugin)plugin).deathVisuals.show(var2,defeated,openSky,()->{
            RelicItems.LootResult result=credited&&defeated.custom().options().loot()?this.relicItems.dropBossLoot(dropLocation,defeated,var4,openSky):new RelicItems.LootResult(0,Component.text(credited?"sin drops: botín desactivado":"sin drops: no hay crédito de jugador válido"));
            this.plugin.getServer().broadcast(DamageLedger.report(var2,defeated,winner,result));
         });
         if(openSky){
            CosmeticFX.emit(Particle.TOTEM_OF_UNDYING,var2.getLocation().add(0,1,0),65,1.1,1.2,1.1,.1);
            var2.getWorld().playSound(var2.getLocation(),Sound.ENTITY_ENDER_DRAGON_DEATH,1,1.25f);
         }
      }
   }

   private void setAttribute(LivingEntity var1, Attribute var2, double var3) {
      AttributeInstance var5 = var1.getAttribute(var2);
      if (var5 != null) {
         var5.setBaseValue(var3);
      }
   }

   private static void fitBossBody(LivingEntity boss,BossCatalog.Definition definition){
      var scale=boss.getAttribute(Attribute.SCALE);
      if(scale==null||!definition.custom().options().compactBody())return;
      var bounds=boss.getBoundingBox();
      double width=Math.max(bounds.getWidthX(),bounds.getWidthZ());
      double reduction=Math.min(1,Math.min(1.7/Math.max(.1,width),2.85/Math.max(.1,bounds.getHeight())));
      if(reduction<1)scale.setBaseValue(Math.min(scale.getBaseValue(),Math.max(2.0,scale.getBaseValue()*reduction)));
   }

   private void setScale(LivingEntity boss,double scale) {
      this.setAttribute(boss,Attribute.SCALE,Math.max(2.0,scale));
   }

   private void restoreEggs() {
      for (Map var2 : this.plugin.getConfig().getMapList("active-eggs")) {
         try {
            World var3 = this.plugin.getServer().getWorld(String.valueOf(var2.get("world")));
            if (var3 != null) {
               Location var4 = new Location(var3, ((Number)var2.get("x")).intValue(), ((Number)var2.get("y")).intValue(), ((Number)var2.get("z")).intValue());
               BossCatalog.Definition var5 = BossCatalog.get(String.valueOf(var2.get("type")));
               if (var5 != null && var4.getBlock().getType() == Material.DRAGON_EGG) {
                  Object var6 = var2.get("support");
                  String var7 = var6 == null ? null : String.valueOf(var6);
                  UUID var8 = UUID.randomUUID();
                  BossManager.Encounter var9 = new BossManager.Encounter(var8, var5, var4, null, "", var7);
                  this.encounters.put(var8, var9);
                  this.eggsByBlock.put(this.key(var4), var9);
                  this.startEggEffects(var9);
               }
            }
         } catch (Exception var10) {
            this.plugin.getLogger().warning("Se omitió un huevo guardado con datos inválidos.");
         }
      }
   }

   private void saveEggs() {
      ArrayList var1 = new ArrayList();

      for (BossManager.Encounter var3 : this.eggsByBlock.values()) {
         HashMap var4 = new HashMap();
         var4.put("world", var3.location.getWorld().getName());
         var4.put("x", var3.location.getBlockX());
         var4.put("y", var3.location.getBlockY());
         var4.put("z", var3.location.getBlockZ());
         var4.put("type", var3.definition.id());
         var4.put("support", var3.supportData);
         var1.add(var4);
      }

      this.plugin.getConfig().set("active-eggs", var1);
      this.plugin.saveConfig();
   }

   private String key(Location var1) {
      return var1.getWorld().getUID() + ":" + var1.getBlockX() + ":" + var1.getBlockY() + ":" + var1.getBlockZ();
   }

   private void startEggEffects(final BossManager.Encounter var1) {
      if (var1.location.getWorld() != null && !this.eggEffects.containsKey(var1.id)) {
         this.eggEffects
            .put(
               var1.id,
               Bukkit.getScheduler()
                  .runTaskTimer(
                     this.plugin,
                     new Runnable() {
                        double angle;

                        @Override
                        public void run() {
                           if (BossManager.this.eggsByBlock.containsKey(BossManager.this.key(var1.location))
                              && var1.location.getBlock().getType() == Material.DRAGON_EGG) {
                              Location var1x = var1.location.clone().add(0.5, 0.7, 0.5);
                              this.angle += Math.PI / 12;
                              CombatVisuals.egg(var1x,var1.definition,this.angle);

                           } else {
                              BossManager.this.stopEggEffects(var1.id);
                           }
                        }
                     },
                     1L,
                     5L
                  )
            );
      }
   }

   private void stopEggEffects(UUID var1) {
      BukkitTask var2 = this.eggEffects.remove(var1);
      if (var2 != null) {
         var2.cancel();
      }
   }

   private void restoreSupport(BossManager.Encounter encounter) {
      if(encounter.location.getWorld()==null||encounter.supportData==null||!BossTuning.flag(BossTuning.section(encounter.definition,"eggParticles"),"removeGeneratedPedestal",true))return;
      Block support=encounter.location.getBlock().getRelative(BlockFace.DOWN);
      try{var original=Bukkit.createBlockData(encounter.supportData);if(original.getMaterial()!=Material.BEDROCK&&support.getType()==Material.BEDROCK)support.setBlockData(original,false);}catch(IllegalArgumentException bad){plugin.getLogger().warning("El pedestal se conservó porque sus datos originales no son válidos.");}
   }

   @EventHandler(ignoreCancelled = true)
   public void onEggBreak(BlockBreakEvent var1) {
      BossManager.Encounter var2 = this.eggsByBlock.remove(this.key(var1.getBlock().getLocation()));
      if (var2 != null) {
         this.encounters.remove(var2.id);
         this.stopEggEffects(var2.id);
         this.restoreSupport(var2);
         this.saveEggs();
      }
   }

   @EventHandler(priority=EventPriority.HIGHEST,ignoreCancelled=true)public void nativeMageHorde(org.bukkit.event.entity.EntitySpellCastEvent event){if(event.getEntity().getPersistentDataContainer().has(minionKey,PersistentDataType.BYTE)&&event.getSpell()==org.bukkit.entity.Spellcaster.Spell.SUMMON_VEX){event.setCancelled(true);return;}if(event.getSpell()!=org.bukkit.entity.Spellcaster.Spell.SUMMON_VEX||!event.getEntity().getPersistentDataContainer().has(bossKey,PersistentDataType.BYTE))return;event.setCancelled(true);LivingEntity mage=event.getEntity();if(((CazaJefesPlugin)plugin).customEncounter.owns(mage))return;if(((CazaJefesPlugin)plugin).abilities.occupied(mage)||((CazaJefesPlugin)plugin).mages.busy(mage.getUniqueId()))return;var definition=BossCatalog.get(mage.getPersistentDataContainer().get(typeKey,PersistentDataType.STRING));if(definition==null)return;Player target=new BossTactics(mage,definition).pickTarget();if(target!=null)new BossAttackTask(plugin,mage,definition,minionKey).summonMinions(target);}

   public boolean isEggBlock(org.bukkit.block.Block block) { return eggsByBlock.containsKey(key(block.getLocation())); }

   void summonConfiguredHorde(LivingEntity boss, BossCatalog.Definition definition, Player player) {
      new BossAttackTask(plugin,boss,definition,minionKey).summonMinions(player);
   }

   public void stopAllAttacks() {
      this.attacks.values().forEach(BukkitTask::cancel);
      this.attacks.clear();
      new ArrayList<>(this.healthBars.keySet()).forEach(this::removeBossBar);
   }

   private static final class BossAttackTask implements Runnable {
      private final JavaPlugin plugin;
      private final LivingEntity boss;
      private final BossCatalog.Definition definition;
      private final NamespacedKey minionKey;
      private int attacks;
      private int specialRotation;
      private long nextSpecialAt;
      private int phase = 1;
      private final BossTactics tactics;
      private final BossStages stages;
      private final Map<UUID, Long> meleeCooldowns = new HashMap<>();
      private final Map<UUID, Long> hotbarCooldowns = new HashMap<>();

      private BossAttackTask(JavaPlugin var1, LivingEntity var2, BossCatalog.Definition var3, NamespacedKey var4) {
         this.plugin = var1;
         this.boss = var2;
         this.definition = var3;
         this.minionKey = var4;
         this.tactics=new BossTactics(var2,var3);this.stages=new BossStages(var2,var3,((CazaJefesPlugin)var1).languages);this.phase=BossStages.phase(var2);
      }

      @Override
      public void run() {
         if (this.boss.isValid() && !this.boss.isDead()) {
            if (this.boss.isInvulnerable()) return;
            BossBuffs.apply(boss);
            if(boss instanceof Mob mob&&definition.custom().options().fearless())PassiveHostility.clearFear(mob);
            BossEquipment.maintainPiglin(boss,definition);
            AquaticCombat.maintain(boss);
            stages.update();if(((CazaJefesPlugin)plugin).species.defending(boss))return;
            Player var2=tactics.pickTarget();
            if (var2 != null) {
               if (boss instanceof org.bukkit.entity.Warden warden) { warden.setAnger(var2,150); warden.setDisturbanceLocation(var2.getLocation()); }
               var combat = (CazaJefesPlugin) plugin;
               if(!combat.abilities.casting(boss))tactics.face(var2);
               combat.crystals.check(boss, definition, var2);
               int nextPhase = BossStages.phase(boss);
               if (nextPhase > phase) {
                  if(combat.abilities.occupied(boss))return;
                  phase = nextPhase;
                  BossBuffs.apply(boss);
            if(boss instanceof Mob mob&&definition.custom().options().fearless())PassiveHostility.clearFear(mob);
            BossEquipment.maintainPiglin(boss,definition);
            AquaticCombat.maintain(boss);
                  combat.abilities.transition(boss, definition, phase);
                  plugin.getServer().getScheduler().runTaskLater(plugin,()->{
                     if(boss.isValid()&&!boss.isDead()&&CombatGuard.eligible(var2)
                        &&var2.getWorld().equals(boss.getWorld())&&!combat.abilities.casting(boss))summonMinions(var2);
                  },24);
                  return;
               }
               if(CombatHitbox.distanceSquared(var2.getEyeLocation(),boss)>576){tactics.tick(var2,phase);return;}
               if(((CazaJefesPlugin)plugin).abilities.tick(boss,definition,var2,phase))return;
               if(boss instanceof org.bukkit.entity.Shulker){

                  ((CazaJefesPlugin)plugin).shulkers.tick(boss,var2,phase);return;}
               long var3 = System.currentTimeMillis();
                  if (this.boss instanceof Mob var5) {
                     var5.setTarget(var2);
                  }

                  if (this.definition.mini()) {
                     this.attacks++;
                     this.pursue(var2);
                     this.attackNearby(var2);
                  } else {
                     this.pursue(var2);
                     this.attackNearby(var2);
                     this.attacks++;

                     if (this.attacks % 150 == 0) {
                        this.summonMinions(var2);
                     }

                     // Final-phase inventory disruption is handled centrally by CombatPhases.
                  }
            }
         }
      }

      private void pursue(Player target){tactics.tick(target,phase);}

      private long nextContact;
      private void attackNearby(Player var1) {
         long var2 = System.currentTimeMillis();
         if (CombatHitbox.visible(var1,boss) && CombatHitbox.distanceSquared(var1.getEyeLocation(),boss)<=7.84 && var2 >= nextContact) {
            String var6 = this.definition.id();

            double var4 = switch (var6) {
               case "melisara_emperatriz_del_enjambre" -> 9.0;
               case "kitsar_acechador_carmesi" -> 12.0;
               case "brakk_colmillo_del_averno" -> 16.0;
               case "volkar_corazon_del_cataclismo" -> 18.0;
               default -> 10.0;
            };
            var1.damage(definition.mini()?MiniAggression.damage(phase):var4,this.boss);
            BossEffects.applyFrom(boss,var1,BossEffects.effect(PotionEffectType.SLOWNESS, 45, 0));
            nextContact=var2+(definition.mini()?MiniAggression.INTERVAL:BattleRules.MELEE_COOLDOWN_MS);
            CosmeticFX.emit(Particle.DAMAGE_INDICATOR, var1.getLocation().add(0.0, 1.0, 0.0), 6, 0.3, 0.35, 0.3, 0.04);
         }
      }

      private boolean huntSpawnedSheep() {
         Entity var1 = this.boss
            .getNearbyEntities(22.0, 12.0, 22.0)
            .stream()
            .filter(
               var1x -> var1x instanceof LivingEntity
                  && var1x.getPersistentDataContainer().has(this.minionKey, PersistentDataType.BYTE)
                  && "fox_sheep".equals(var1x.getPersistentDataContainer().get(new NamespacedKey(this.plugin, "minion_kind"), PersistentDataType.STRING))
            )
            .min(
               (var1x, var2x) -> Double.compare(
                  var1x.getLocation().distanceSquared(this.boss.getLocation()), var2x.getLocation().distanceSquared(this.boss.getLocation())
               )
            )
            .orElse(null);
         if (var1 instanceof LivingEntity var2) {
            Vector var3 = var2.getLocation().toVector().subtract(this.boss.getLocation().toVector()).setY(0);
            if (this.boss instanceof Mob var4) {
               var4.setTarget(var2);
            }

            if (var3.lengthSquared() > 0.2) {
               this.boss.setVelocity(var3.normalize().multiply(0.72).setY(this.boss.getVelocity().getY()));
            }

            long var6 = System.currentTimeMillis();
            if (var2.getLocation().distanceSquared(this.boss.getLocation()) <= 9.0 && var6 >= this.meleeCooldowns.getOrDefault(var2.getUniqueId(), 0L)) {
               var2.damage(100.0, this.boss);
               this.meleeCooldowns.put(var2.getUniqueId(), var6 + 900L);
            }

            return true;
         } else {
            return false;
         }
      }

      private void miniSpecial(Player target,int rotation){
         if(rotation>=5){((CazaJefesPlugin)plugin).abilities.special(boss,definition,target,rotation-5);return;}
         if(BossWarnings.active(target))return;
         target.sendActionBar(Component.text("¡" + definition.name() + " prepara su ataque! · Aléjate", NamedTextColor.RED));
         Location warning = target.getLocation().clone();
         CosmeticFX.emit(Particle.FLAME, warning, 24, 0.8, 0.1, 0.8, 0);
         plugin.getServer().getScheduler().runTaskLater(plugin, () -> {
            if (!((CazaJefesPlugin)plugin).abilities.busy(boss)&&boss.isValid() && !boss.isDead() && !boss.isInvulnerable() && CombatGuard.eligible(target)
                && target.getWorld().equals(boss.getWorld()) && target.getLocation().distanceSquared(boss.getLocation()) <= 576
                && target.getLocation().distanceSquared(warning) <= 9 && boss.hasLineOfSight(target)) executeSpecial(target, rotation);
         }, 20L);
      }

      private void executeSpecial(Player var1, int var2) {
         CombatVisuals.special(boss,definition);
         switch (var2) {
            case 0:
               this.shockwave(var1);
               break;
            case 1:
               this.huntLunge(var1);
               break;
            case 2:
               this.targetedBurst(var1);
               break;
            case 3:
               this.summonMinions(var1);
               this.boss.getWorld().playSound(this.boss.getLocation(), Sound.ENTITY_EVOKER_PREPARE_SUMMON, 1.0F, 0.7F);
               break;
            default:
               this.specialDebuffWave(var1);
         }

         if (var2 == 4) {
            this.signatureSpecial(var1);
         }
      }

      private void specialDebuffWave(Player var1) {
         BossWarnings.send(var1,Component.text("¡" + this.definition.name() + " desata su poder!", this.definition.tier().color));
         Location var2 = this.boss.getLocation();
         Particle var3 = this.definition.tier() == BossCatalog.Tier.ABYSSAL
            ? Particle.DRAGON_BREATH
            : (this.definition.tier().ordinal() >= BossCatalog.Tier.MYTHIC.ordinal() ? Particle.SOUL_FIRE_FLAME : Particle.WITCH);
         this.boss.getWorld().playSound(var2, Sound.ENTITY_WARDEN_ATTACK_IMPACT, 1.3F, 0.75F);
         ParticleData.spawn(this.boss.getWorld(), var3, var2.clone().add(0.0, 1.0, 0.0), 100, 2.5, 1.1, 2.5, 0.08);
         double var4 = this.definition.mini() ? 5.0 : 8.0;

         for (Player var7 : this.boss.getWorld().getPlayers()) {
            if (!CombatGuard.eligible(var7)) continue;
            if (var7.getLocation().distanceSquared(var2) <= var4 * var4) {
               var7.damage(Math.max(3.0, this.definition.tier().damage * 0.16), this.boss);
               this.debuff(var7);
            }
         }

      }

      private void signatureSpecial(Player var1) {
         Location var2 = this.boss.getLocation();
         String var3 = this.definition.id();
         Particle var4 = var3.equals("melisara_emperatriz_del_enjambre")
            ? Particle.HAPPY_VILLAGER
            : (var3.equals("kitsar_acechador_carmesi") ? Particle.CRIT : (var3.equals("brakk_colmillo_del_averno") ? Particle.FLAME : Particle.CLOUD));
         this.boss.getWorld().playSound(var2, var3.equals("brakk_colmillo_del_averno") ? Sound.ENTITY_RAVAGER_ROAR : Sound.ENTITY_WARDEN_ATTACK_IMPACT, 1.5F, 0.8F);
         ParticleData.spawn(this.boss.getWorld(), var4, var2.clone().add(0.0, 1.0, 0.0), 85, 1.3, 0.8, 1.3, 0.15);
         if (var3.equals("kitsar_acechador_carmesi")) {
            this.summonMinions(var1);

            for (int var16 = 0; var16 < 3; var16++) {
               this.plugin.getServer().getScheduler().runTaskLater(this.plugin, () -> {
                  if (this.boss.isValid() && !this.boss.isDead()) {
            if (this.boss.isInvulnerable()) return;
                     Vector var2x = var1.getLocation().toVector().subtract(this.boss.getLocation().toVector()).setY(0);
                     if (var2x.lengthSquared() > 0.01) {
                        this.boss.setVelocity(var2x.normalize().multiply(0.60).setY(0.20));
                     }

                     if (var1.getLocation().distanceSquared(this.boss.getLocation()) < 20.25) {
                        var1.damage(8.0, this.boss);
                        BossEffects.applyFrom(boss,var1,BossEffects.effect(PotionEffectType.POISON, 45, 0));
                     }
                  }
               }, var16 * 5L);
            }
         } else if (var3.equals("brakk_colmillo_del_averno")) {
            Vector var15 = var1.getLocation().toVector().subtract(var2.toVector()).setY(0);
            if (var15.lengthSquared() > 0.01) {
               this.boss.setVelocity(var15.normalize().multiply(1.3).setY(0.35));
            }

            for (Player var7 : this.boss.getWorld().getPlayers()) {
            if (!CombatGuard.eligible(var7)) continue;
               if (var7.getLocation().distanceSquared(var2) <= 30.25) {
                  var7.damage(12.0, this.boss);
                  var7.setFireTicks(Math.max(var7.getFireTicks(), 100));
                  BossEffects.applyFrom(boss,var7,BossEffects.effect(PotionEffectType.WEAKNESS, 80, 0));
               }
            }

            CosmeticFX.emit(Particle.EXPLOSION, var2, 2, 0.7, 0.4, 0.7, 0.05);
         } else if (var3.equals("volkar_corazon_del_cataclismo")) {
            for (Player var21 : this.boss.getWorld().getPlayers()) {
            if (!CombatGuard.eligible(var21)) continue;
               if (var21.getLocation().distanceSquared(var2) <= 49.0) {
                  var21.damage(14.0, this.boss);
                  BossEffects.applyFrom(boss,var21,BossEffects.effect(PotionEffectType.SLOWNESS, 100, 1));
                  var21.setVelocity(var21.getLocation().toVector().subtract(var2.toVector()).normalize().multiply(0.7).setY(0.75));
               }
            }

            CosmeticFX.emit(Particle.BLOCK, var2, 55, 2.0, 0.3, 2.0, 0.1, Material.MOSS_BLOCK.createBlockData());
         } else {
            switch (this.definition.entityType()) {
               case ZOMBIE:
               case HUSK:
                  for (Player var20 : this.boss.getWorld().getPlayers()) {
            if (!CombatGuard.eligible(var20)) continue;
                     if (var20.getLocation().distanceSquared(var2) <= 25.0) {
                        var20.damage(11.0, this.boss);
                        BossEffects.applyFrom(boss,var20,BossEffects.effect(PotionEffectType.WEAKNESS, 100, 0));
                     }
                  }

                  CosmeticFX.emit(Particle.SOUL, var2, 60, 1.5, 0.7, 1.5, 0.08);
                  return;
               case SKELETON:
               case STRAY:
               case PILLAGER:
                  Vector var12 = var1.getLocation().toVector().subtract(var2.toVector()).normalize();

                  for (int var19 = 1; var19 <= 12; var19++) {
                     CosmeticFX.emit(Particle.CRIT, var2.clone().add(var12.clone().multiply(var19)).add(0.0, 1.0, 0.0), 5, 0.15, 0.15, 0.15, 0.02);
                  }

                  if (var1.getLocation().distanceSquared(var2) <= 169.0) {
                     var1.damage(14.0, this.boss);
                     BossEffects.applyFrom(boss,var1,BossEffects.effect(PotionEffectType.SLOWNESS, 75, 0));
                  }

                  return;
               case CAVE_SPIDER:
               case SPIDER:
                  var1.damage(10.0, this.boss);
                  BossEffects.applyFrom(boss,var1,BossEffects.effect(PotionEffectType.POISON, 120, 1));
                  CosmeticFX.emit(Particle.SPORE_BLOSSOM_AIR, var1.getLocation(), 50, 0.8, 0.7, 0.8, 0.06);
                  return;
               case BLAZE:
                  for (Player var18 : this.boss.getWorld().getPlayers()) {
            if (!CombatGuard.eligible(var18)) continue;
                     if (var18.getLocation().distanceSquared(var2) <= 36.0) {
                        var18.damage(13.0, this.boss);
                        var18.setFireTicks(Math.max(var18.getFireTicks(), 80));
                     }
                  }

                  CosmeticFX.emit(Particle.FLAME, var2, 90, 1.8, 1.0, 1.8, 0.1);
                  return;
               case SLIME:
                  for (Player var17 : this.boss.getWorld().getPlayers()) {
            if (!CombatGuard.eligible(var17)) continue;
                     if (var17.getLocation().distanceSquared(var2) <= 36.0) {
                        var17.damage(12.0, this.boss);
                        var17.setVelocity(var17.getLocation().toVector().subtract(var2.toVector()).normalize().multiply(0.8).setY(0.9));
                     }
                  }

                  CosmeticFX.emit(Particle.ITEM_SLIME, var2, 70, 1.6, 0.7, 1.6, 0.1);
                  return;
               case PHANTOM:
                  Vector var9 = var1.getLocation().toVector().subtract(var2.toVector()).normalize();
                  this.boss.setVelocity(var9.multiply(1.4));
                  var1.damage(12.0, this.boss);

                  CosmeticFX.emit(Particle.SOUL, var2, 60, 0.8, 0.5, 0.8, 0.1);
                  return;
               case VINDICATOR:
                  Vector var8 = var1.getLocation().toVector().subtract(var2.toVector()).setY(0);
                  if (var8.lengthSquared() > 0.01) {
                     this.boss.setVelocity(var8.normalize().multiply(1.15).setY(0.3));
                  }

                  if (var1.getLocation().distanceSquared(var2) <= 36.0) {
                     var1.damage(16.0, this.boss);
                  }

                  CosmeticFX.emit(Particle.SWEEP_ATTACK, var2, 18, 0.6, 0.6, 0.6, 0.1);
                  return;
               default:
                  for (Player var6 : this.boss.getWorld().getPlayers()) {
            if (!CombatGuard.eligible(var6)) continue;
                     if (var6.getLocation().distanceSquared(var2) <= 36.0) {
                        var6.damage(8.0, this.boss);
                        BossEffects.applyFrom(boss,var6,BossEffects.effect(PotionEffectType.POISON, 100, 1));

                     }
                  }

                  this.summonMinions(var1);
            }
         }
      }

      private long lastHorde;
      private void hordeWarning(){long now=System.currentTimeMillis();if(now-lastHorde<2000)return;lastHorde=now;for(Player player:boss.getWorld().getPlayers())if(CombatGuard.eligible(player)&&player.getLocation().distanceSquared(boss.getLocation())<=1024)BossWarnings.send(player,Component.text("⚠ "+HordeMessages.render(((CazaJefesPlugin)plugin).languages.text(player,"attack.horde","CUIDADO · {count} súbditos de {boss}"),((CazaJefesPlugin)plugin).languages.boss(player,definition,"name"),SupportHordeSettings.of(definition).count()),net.kyori.adventure.text.format.NamedTextColor.GOLD).decorate(TextDecoration.BOLD));}
      private void summonMinions(Player player){
         if(AquaticCombat.aquatic(definition.entityType())||definition.entityType()==EntityType.SLIME||definition.entityType()==EntityType.MAGMA_CUBE){horde(player,new EntityType[]{definition.entityType()},"generic");return;}
         if(SpellVisuals.mage(definition.entityType())){horde(player,new EntityType[]{EntityType.EVOKER},"healer");return;}
         if(AnimalMinions.animal(definition.entityType())){horde(player,new EntityType[]{definition.entityType()},"animal_guard");return;}
         if(definition.entityType()==EntityType.SPIDER||definition.entityType()==EntityType.CAVE_SPIDER){horde(player,new EntityType[]{EntityType.CAVE_SPIDER},"spider_guard");return;}
         EntityType[] types=switch(definition.tier()){case COMMON->new EntityType[]{EntityType.ZOMBIE,EntityType.HUSK,EntityType.SPIDER};case RARE->new EntityType[]{EntityType.SPIDER,EntityType.CAVE_SPIDER,EntityType.STRAY};case EPIC->new EntityType[]{EntityType.SKELETON,EntityType.VINDICATOR,EntityType.BREEZE};case LEGENDARY->new EntityType[]{EntityType.PILLAGER,EntityType.BLAZE,EntityType.WITCH};case MYTHIC->new EntityType[]{EntityType.PIGLIN_BRUTE,EntityType.BLAZE,EntityType.EVOKER};case ABYSSAL->new EntityType[]{EntityType.WITHER_SKELETON,EntityType.PIGLIN_BRUTE,EntityType.BLAZE};};horde(player,types,"generic");
      }
      private void summonCustom(EntityType type,Player player,int ignored,String flavor){horde(player,SpellVisuals.mage(definition.entityType())?new EntityType[]{EntityType.EVOKER}:new EntityType[]{type},SpellVisuals.mage(definition.entityType())?"healer":flavor);}
      private void horde(Player target,EntityType[] types,String flavor){
         var configured = CombatScripts.horde(definition.id());
         if(configured.isEmpty() && SupportHordeSettings.matches(boss,definition))
            configured=SupportHordeSettings.squad(SupportHordeSettings.of(definition).count());
         if (!configured.isEmpty()) {
            showHorde(target, configured.stream().map(CombatScripts.Minion::type).toArray(EntityType[]::new),
               "generic", configured.stream().map(CombatScripts.Minion::role).toList());
         } else {
            showHorde(target, types, flavor, List.of());
         }
      }

      private void showHorde(Player target,EntityType[] types,String flavor,List<CombatScripts.Role> roles){
         CazaJefesPlugin owner=(CazaJefesPlugin)plugin;String parent=boss.getPersistentDataContainer().get(new NamespacedKey(plugin,"encounter_id"),PersistentDataType.STRING);
         var settings=SupportHordeSettings.of(definition);if(!settings.enabled())return;
         int count=settings.count();
         if(!SupportHordeSettings.room(owner.safety.minionCount(parent),owner.safety.minionCount(null),count))return;
         var pendingHordes = owner.pendingHordes;
         if (pendingHordes.size() >= 32 || !pendingHordes.add(boss.getUniqueId())) return;
         List<Location> portals = new ArrayList<>();
         Location center = boss.getLocation();
         double radius = Math.max(3, boss.getWidth() / 2 + 1.5);
         for (int i = 0; i < count; i++) {
            double angle = i * Math.PI * 2 / count + attacks;
            var portal = center.clone().add(Math.cos(angle) * radius, .2, Math.sin(angle) * radius);
            if (!portal.isChunkLoaded() || !ArenaBoundary.allows(boss,portal)) {
               pendingHordes.remove(boss.getUniqueId());
               return;
            }
            portals.add(portal);
         }
         if(!owner.abilities.busy(boss))hordeWarning();
         boss.getWorld().playSound(center, Sound.ENTITY_EVOKER_PREPARE_SUMMON, .8f, .65f);
         for (int frame = 0; frame < 3; frame++) {
            int step = frame;
            plugin.getServer().getScheduler().runTaskLater(plugin, () -> {
               if (!boss.isValid() || boss.isDead() || boss.getWorld() != center.getWorld()) return;
               for (int i = 0; i < portals.size(); i++) {
                  Location portal = portals.get(i);
                  if (portal.isChunkLoaded()) CinematicFX.portal(portal, BossStyle.of(types[i % types.length]), step);
               }
            }, frame * 5L + 1);
         }
         plugin.getServer().getScheduler().runTaskLater(plugin, () -> {
            pendingHordes.remove(boss.getUniqueId());
            if (!boss.isValid() || boss.isDead() || boss.isInvulnerable() || !CombatGuard.eligible(target)
                || target.getWorld() != center.getWorld() || boss.getWorld() != center.getWorld()
                || boss.getLocation().distanceSquared(center) > 144 || target.getLocation().distanceSquared(center) > 1024
                || portals.stream().anyMatch(portal -> !portal.isChunkLoaded())
                || !SupportHordeSettings.room(owner.safety.minionCount(parent), owner.safety.minionCount(null),portals.size())) return;
            spawnHorde(owner, target, types, flavor, parent, portals, roles);
         }, 15L);
      }

      private void spawnHorde(CazaJefesPlugin owner, Player target, EntityType[] types, String flavor,
                              String parent, List<Location> portals, List<CombatScripts.Role> roles) {
         List<LivingEntity> batch=new ArrayList<>();try{for(int i=0;i<portals.size();i++){Location point=portals.get(i);Entity entity=point.getWorld().spawnEntity(point,types[i%types.length]);if(!(entity instanceof LivingEntity unit)||!entity.isValid()){entity.remove();throw new IllegalArgumentException("Aparición cancelada");}batch.add(unit);var data=unit.getPersistentDataContainer();data.set(minionKey,PersistentDataType.BYTE,(byte)1);data.set(new NamespacedKey(plugin,"minion_parent"),PersistentDataType.STRING,parent);data.set(new NamespacedKey(plugin,"minion_kind"),PersistentDataType.STRING,flavor);strengthenMinion(unit,flavor);if(!unit.isValid() || !ArenaBoundary.allows(boss,unit.getLocation()))throw new IllegalArgumentException("No hay espacio libre para la horda");ArenaBoundary.pin(unit,boss.getLocation());unit.setPersistent(false);unit.setRemoveWhenFarAway(true);if(unit instanceof Mob mob)mob.setTarget(target);if(unit instanceof Bee bee){bee.setAnger(24000);bee.setHasStung(false);}if(unit instanceof Piglin piglin)piglin.setImmuneToZombification(true);unit.customName(Component.text((flavor.equals("healer")?"Conjurador de Vida · ":"Custodio · ")+definition.name(),definition.tier().color));unit.setCustomNameVisible(true);}
         }catch(IllegalArgumentException blocked){for(var unit:batch)unit.remove();return;}
         for(int i=0;i<batch.size();i++){
            var unit=batch.get(i);
            if(!roles.isEmpty()){
               var role=roles.get(i%roles.size());
               owner.hordeSpecials.apply(unit,boss,role);
               unit.customName(Component.text(switch(role){
                  case TANK -> "Bastión";
                  case HEALER -> "Conjurador de Vida";
                  case ARCHER -> "Tirador";
                  case EXPLOSIVE -> "Demoledor";
                  case GUARD -> "Custodio";
               }+" · "+definition.name(),definition.tier().color));
            }else if(flavor.equals("healer"))owner.mages.healer(unit,boss);
            CinematicFX.portal(unit.getLocation(), BossStyle.of(unit.getType()), 3);
         }boss.getWorld().playSound(boss.getLocation(),Sound.ENTITY_ENDERMAN_TELEPORT,.75f,.7f);plugin.getServer().getScheduler().runTaskLater(plugin,()->{for(var unit:batch)if(unit.isValid())unit.remove();},SupportHordeSettings.of(definition).lifetimeTicks());
      }

      private void strengthenMinion(Entity var1, String var2) {
         if (var1 instanceof LivingEntity var3) {
            var3.removePotionEffect(PotionEffectType.STRENGTH);BossEffects.applyFrom(boss,var3,BossEffects.effect(PotionEffectType.STRENGTH,1200,0,true,false));
            if(var2.equals("spider_guard")){var size=var3.getAttribute(Attribute.SCALE);if(size!=null)size.setBaseValue(0.55);var damage=var3.getAttribute(Attribute.ATTACK_DAMAGE);if(damage!=null)damage.setBaseValue(6+definition.tier().ordinal()*1.5);}
            double var4 = var2.equals("abeja_enfurecida") ? 100.0 : (var2.equals("sniffer_young") ? 100.0 : (var2.equals("spider_guard") ? 120.0 : 70.0));
            AttributeInstance var6 = var3.getAttribute(Attribute.MAX_HEALTH);
            if (var6 != null) {
               var6.setBaseValue(var4);
               var3.setHealth(var4);
            }

            AttributeInstance var7 = var3.getAttribute(Attribute.ARMOR);
            if (var7 != null) {
               var7.setBaseValue(var2.equals("spider_guard")?8:0);
            }

            ((CazaJefesPlugin)plugin).safety.minion(var3);
            if(!var3.isValid())return;
            ((CazaJefesPlugin)plugin).animalMinions.track(var3,boss,definition.tier().ordinal());
            AttributeInstance var8 = var3.getAttribute(Attribute.KNOCKBACK_RESISTANCE);
            if (var8 != null) {
               var8.setBaseValue(0.1);
            }
         }
      }

      private void shockwave(Player var1) {
         BossWarnings.send(var1,Component.text("¡" + this.definition.name() + " desata una onda de choque!", this.definition.tier().color));
         Location var2 = this.boss.getLocation();
         double var3 = this.definition.tier().scale * (this.definition.mini() ? 2.6 : 3.3) + 3.0;

         Particle var5 = switch (this.definition.tier()) {
            case COMMON, RARE -> Particle.CRIT;
            case EPIC -> Particle.WITCH;
            case LEGENDARY -> Particle.FLAME;
            case MYTHIC -> Particle.SOUL_FIRE_FLAME;
            case ABYSSAL -> Particle.DRAGON_BREATH;
         };
         this.boss.getWorld().playSound(var2, Sound.ENTITY_IRON_GOLEM_ATTACK, 1.6F, 0.55F);
         ParticleData.spawn(this.boss.getWorld(), var5, var2, 95, var3 / 3.0, 0.5, var3 / 3.0, 0.08);

         for (Player var7 : this.boss.getWorld().getPlayers()) {
            if (!CombatGuard.eligible(var7)) continue;
            if (var7.getLocation().distanceSquared(var2) <= var3 * var3) {
               var7.damage(Math.max(4.0, this.definition.tier().damage * 0.18), this.boss);
               this.debuff(var7);
               Vector var8 = var7.getLocation()
                  .toVector()
                  .subtract(var2.toVector())
                  .normalize()
                  .multiply(1.0 + this.definition.tier().ordinal() * 0.12)
                  .setY(1.05 + this.definition.tier().ordinal() * 0.12);
               var7.setVelocity(var8);
            }
         }

      }

      private void huntLunge(Player var1) {
         BossWarnings.send(var1,Component.text("¡" + this.definition.name() + " se lanza hacia ti!", this.definition.tier().color));
         Location var2 = this.boss.getLocation();
         Vector var3 = var1.getLocation().toVector().subtract(var2.toVector()).setY(0).normalize();
         this.boss.getWorld().playSound(var2, Sound.ENTITY_RAVAGER_ROAR, 1.2F, 0.7F);
         CosmeticFX.emit(Particle.CLOUD, var2, 32, 0.7, 0.4, 0.7, 0.12);
         this.boss.setVelocity(var3.multiply(1.12).setY(0.34));
         if (var1.getLocation().distanceSquared(var2) <= 49.0) {
            var1.damage(Math.max(4.0, this.definition.tier().damage * 0.22), this.boss);
            this.debuff(var1);
            var1.setVelocity(var3.multiply(-0.75).setY(0.92 + this.definition.tier().ordinal() * 0.1));
         }

      }

      private void targetedBurst(Player var1) {
         BossWarnings.send(var1,Component.text("¡Ataque especial de " + this.definition.name() + "!", this.definition.tier().color));
         Location var2 = var1.getLocation();
         Vector var3 = var2.toVector().subtract(this.boss.getLocation().toVector()).normalize();
         Particle var4 = this.definition.tier() == BossCatalog.Tier.ABYSSAL
            ? Particle.DRAGON_BREATH
            : (
               this.definition.tier() == BossCatalog.Tier.MYTHIC
                  ? Particle.SOUL_FIRE_FLAME
                  : (this.definition.tier() == BossCatalog.Tier.LEGENDARY ? Particle.FLAME : Particle.WITCH)
            );
         this.boss.getWorld().playSound(this.boss.getLocation(), Sound.ENTITY_BLAZE_SHOOT, 1.4F, 0.65F);
         HashSet var5 = new HashSet();

         for (int var6 = 1; var6 <= 14; var6++) {
            Location var7 = this.boss.getLocation().clone().add(var3.clone().multiply(var6)).add(0.0, 0.8, 0.0);
            ParticleData.spawn(this.boss.getWorld(), var4, var7, 8, 0.25, 0.25, 0.25, 0.04);

            for (Entity var9 : this.boss.getWorld().getNearbyEntities(var7, 1.0, 1.1, 1.0)) {
               if (var9 instanceof Player var10 && var5.add(var10.getUniqueId())) {
                  var10.damage(Math.max(4.0, this.definition.tier().damage * 0.14), this.boss);
                  this.debuff(var10);
                  Vector var11 = var10.getLocation()
                     .toVector()
                     .subtract(this.boss.getLocation().toVector())
                     .normalize()
                     .multiply(0.65)
                     .setY(0.78 + this.definition.tier().ordinal() * 0.08);
                  var10.setVelocity(var11);
               }
            }
         }

      }

      private void debuff(Player var1) {
         switch (this.definition.tier()) {
            case COMMON:
               BossEffects.applyFrom(boss,var1,BossEffects.effect(PotionEffectType.SLOWNESS, 50, 0));
               break;
            case RARE:
               BossEffects.applyFrom(boss,var1,BossEffects.effect(PotionEffectType.POISON, 70, 0));
               break;
            case EPIC:
               BossEffects.applyFrom(boss,var1,BossEffects.effect(PotionEffectType.WEAKNESS, 70, 0));
               break;
            case LEGENDARY:
               BossEffects.applyFrom(boss,var1,BossEffects.effect(PotionEffectType.SLOWNESS, 75, 1));

               break;
            case MYTHIC:
               BossEffects.applyFrom(boss,var1,BossEffects.effect(PotionEffectType.WITHER, 90, 1));
               BossEffects.applyFrom(boss,var1,BossEffects.effect(PotionEffectType.SLOWNESS, 90, 1));
               break;
            case ABYSSAL:
               BossEffects.applyFrom(boss,var1,BossEffects.effect(PotionEffectType.WITHER, 120, 1));
               BossEffects.applyFrom(boss,var1,BossEffects.effect(PotionEffectType.SLOWNESS, 100, 2));
         }
      }
   }

   private static final class Encounter {
      private final UUID id;
      private final BossCatalog.Definition definition;
      private final Location location;
      private final LivingEntity boss;
      private final String awakenedBy;
      private final String supportData;

      private Encounter(UUID var1, BossCatalog.Definition var2, Location var3, LivingEntity var4, String var5) {
         this(var1, var2, var3, var4, var5, null);
      }

      private Encounter(UUID var1, BossCatalog.Definition var2, Location var3, LivingEntity var4, String var5, String var6) {
         this.id = var1;
         this.definition = var2;
         this.location = var3;
         this.boss = var4;
         this.awakenedBy = var5;
         this.supportData = var6;
      }
   }

   public record TrackedEncounter(
      UUID id, String idKey, String name, String tier, boolean mini, Location location, boolean egg, double health, double maxHealth, String awakenedBy
   ) {
   }
}


