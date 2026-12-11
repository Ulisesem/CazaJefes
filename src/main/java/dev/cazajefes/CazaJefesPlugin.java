package dev.cazajefes;

import dev.cazajefes.integration.NbtItems;

import dev.cazajefes.integration.PacketBridge;

import org.bukkit.NamespacedKey;
import org.bukkit.plugin.java.JavaPlugin;

public final class CazaJefesPlugin extends JavaPlugin {
   BestiaryMenu bestiary;
   TrophyMenu trophies;
   MarketMenu market;
   RecipeSettings recipeSettings;
   CombatGuard guard;
   ShulkerCombat shulkers;
   PillagerCombat pillagers;
   BossAbilities abilities;
   BossCrystals crystals;
   CinematicCues cinematics;
   VisualPack visualPack;
   HordeSpecials hordeSpecials;
   final java.util.Set<java.util.UUID> pendingHordes = new java.util.HashSet<>();
   BossAuras auras;
   AnimalMinions animalMinions;
   BurstLaunch burstLaunch;
   BossSpawnpoints spawnpoints;
   BossRebirth rebirth;
   BossDeathVisuals deathVisuals;
   DamageDiagnostics damageDiagnostics;
   BossParticipation participation;BossStatistics statistics;EncounterSafety safety;DuelRelics duel;BossHitReaction hitReaction;CombatLab combatLab;CounterGuide counterGuide;BossOpportunities opportunities;RareBossEffects rareBossEffects;RareCombat rareCombat;RangedRares rangedRares;JailRares jailRares;BossSpecies species;SkeletonCombat archers;MageCombat mages;RareDiagnostics rareDiagnostics;BossBoons bossBoons;SpecialDamage specialDamage;
   public BossStatistics statistics(){return statistics;}
   private NamespacedKey itemKey;
   private BossManager bossManager;
   private RelicItems relicItems;
   private HuntTracker tracker;
   private ConfiguredText text;
   TerrainRestoration terrain;
   Languages languages;
   CustomEncounter customEncounter;
   ConfiguredText text() { return text; }

   public void onEnable() {
      this.saveDefaultConfig();FeatureSettings.install(this);ArenaBoundary.load(this);PvpRelations.load(this);PrivateWarnings.load(this);PacketBridge.load(this);NbtItems.load(this);BossWarnings.start(this);VisualProviders.load(this);
      ConfigMigration.run(this);terrain=new TerrainRestoration(this);
      getServer().getPluginManager().registerEvents(new BedrockProtection(),this);
      languages = new Languages(this);
      text = new ConfiguredText(this);
      var languageMenu = new LanguageMenu(this,languages);
      getCommand("settings").setExecutor(languageMenu);
      getServer().getPluginManager().registerEvents(languageMenu,this);
      BossCatalog.installCustom(JsonBosses.load(this));
      CombatScripts.load(this);
      this.recipeSettings = new RecipeSettings(this);
      statistics=new BossStatistics(this);getServer().getServicesManager().register(BossStatistics.class,statistics,this,org.bukkit.plugin.ServicePriority.Normal);
      this.guard = new CombatGuard(this);
      getServer().getPluginManager().registerEvents(guard, this);
      this.participation=new BossParticipation(this);getServer().getPluginManager().registerEvents(participation,this);
      this.itemKey = new NamespacedKey(this, "relic_id");
      this.relicItems = new RelicItems(this, this.itemKey);
      RareBalance.load(this);
      getServer().getPluginManager().registerEvents(new AquaticCombat(),this);
      getServer().getPluginManager().registerEvents(new BossIntegrity(),this);
      burstLaunch=new BurstLaunch(this);getServer().getPluginManager().registerEvents(burstLaunch,this);
      animalMinions=new AnimalMinions(this);getServer().getPluginManager().registerEvents(animalMinions,this);
      species=new BossSpecies();getServer().getPluginManager().registerEvents(species,this);
      this.cinematics = new CinematicCues(this);
      this.visualPack = new VisualPack(this);
      getServer().getPluginManager().registerEvents(cinematics, this);
      this.crystals = new BossCrystals(this);
      getServer().getPluginManager().registerEvents(crystals, this);
      this.abilities=new BossAbilities(this);getServer().getPluginManager().registerEvents(abilities,this);
      pillagers=new PillagerCombat(this);getServer().getPluginManager().registerEvents(pillagers,this);
      archers=new SkeletonCombat(this);getServer().getPluginManager().registerEvents(archers,this);
      this.shulkers=new ShulkerCombat(this);getServer().getPluginManager().registerEvents(shulkers,this);
      this.deathVisuals=new BossDeathVisuals(this);getServer().getPluginManager().registerEvents(deathVisuals,this);
      this.rebirth=new BossRebirth(this);getServer().getPluginManager().registerEvents(rebirth,this);
      this.auras=new BossAuras(this);getServer().getPluginManager().registerEvents(auras,this);
      mages=new MageCombat(this);getServer().getPluginManager().registerEvents(mages,this);
      hordeSpecials=new HordeSpecials(this);getServer().getPluginManager().registerEvents(hordeSpecials,this);
      safety=new EncounterSafety(this);getServer().getPluginManager().registerEvents(safety,this);
      customEncounter = new CustomEncounter(this);
      this.bossManager = new BossManager(this, this.itemKey, this.relicItems);
      this.getServer().getPluginManager().registerEvents(this.bossManager, this);
      this.getServer().getPluginManager().registerEvents(this.relicItems, this);
      getServer().getPluginManager().registerEvents(new MinionLoot(stack->relicItems.customId(stack)!=null),this);
      this.tracker = new HuntTracker(this, this.bossManager, this.relicItems);
      this.getServer().getPluginManager().registerEvents(this.tracker, this);
      spawnpoints=new BossSpawnpoints(this);getServer().getPluginManager().registerEvents(spawnpoints,this);
      CazaJefesCommand var1 = new CazaJefesCommand(this, this.bossManager, this.relicItems);
      this.market=new MarketMenu(this,relicItems,var1);
      this.getServer().getPluginManager().registerEvents(market,this);
      this.getCommand("mercado").setExecutor(market);
      EquipmentCommand equipmentCommand=new EquipmentCommand(relicItems);
      this.getCommand("riequipo").setExecutor(equipmentCommand);this.getCommand("riequipo").setTabCompleter(equipmentCommand);
      this.getCommand("ri").setExecutor(var1);
      this.getCommand("ri").setTabCompleter(var1);
      this.getServer().getPluginManager().registerEvents(var1, this);
      getServer().getPluginManager().registerEvents(new RarePvpFeedback(),this);rareBossEffects=new RareBossEffects(this);duel=new DuelRelics(this,relicItems);getServer().getPluginManager().registerEvents(duel,this);
      getServer().getPluginManager().registerEvents(new RareTools(this,relicItems),this);rareCombat=new RareCombat(this,relicItems);getServer().getPluginManager().registerEvents(rareCombat,this);rangedRares=new RangedRares(this,relicItems);getServer().getPluginManager().registerEvents(rangedRares,this);jailRares=new JailRares(this,relicItems);getServer().getPluginManager().registerEvents(jailRares,this);rareDiagnostics=new RareDiagnostics(this,relicItems);bossBoons=new BossBoons(this);getServer().getPluginManager().registerEvents(bossBoons,this);specialDamage=new SpecialDamage();getServer().getPluginManager().registerEvents(specialDamage,this);getServer().getPluginManager().registerEvents(new RegionProtection(),this);
      this.relicItems.registerRecipes();
      this.bestiary=new BestiaryMenu(this,bossManager,relicItems);
      this.getCommand("bestiario").setExecutor(bestiary);
      this.getServer().getPluginManager().registerEvents(bestiary,this);
      this.getServer().getPluginManager().registerEvents(new CombatPhases(this),this);
      getServer().getPluginManager().registerEvents(new BossDamageProgress(this),this);
      damageDiagnostics=new DamageDiagnostics(this);getServer().getPluginManager().registerEvents(damageDiagnostics,this);
      this.getServer().getPluginManager().registerEvents(new LightningRetaliation(this),this);
      this.getServer().getPluginManager().registerEvents(new WorldMobLoot(this,relicItems),this);
      this.getServer().getPluginManager().registerEvents(new CurrencyMigration(this,relicItems),this);
      this.trophies=new TrophyMenu(this,relicItems);
      this.getServer().getPluginManager().registerEvents(trophies,this);
      counterGuide=new CounterGuide(this,relicItems);getServer().getPluginManager().registerEvents(counterGuide,this);
      combatLab=new CombatLab(this);getServer().getPluginManager().registerEvents(combatLab,this);
      hitReaction=new BossHitReaction(this);getServer().getPluginManager().registerEvents(hitReaction,this);
      opportunities=new BossOpportunities(this);getServer().getPluginManager().registerEvents(opportunities,this);
      RaresMenu raresMenu = new RaresMenu(this, this.relicItems);
      this.getCommand("rares").setExecutor(raresMenu);
      this.getServer().getPluginManager().registerEvents(raresMenu, this);
      getServer().getServicesManager().register(dev.cazajefes.api.CazaJefesApi.class,new PluginApi(this),this,org.bukkit.plugin.ServicePriority.Normal);
      this.getLogger().info("CazaJefes está listo.");
   }

   RelicItems items(){return relicItems;}

   BossManager bosses() { return bossManager; }

   public void onDisable() {
      if(terrain!=null)terrain.stop();
      if(customEncounter!=null)customEncounter.stop();
      if(hitReaction!=null)hitReaction.stop();if(combatLab!=null)combatLab.stop();if(opportunities!=null)opportunities.stop();if(rareBossEffects!=null)rareBossEffects.stop();if(jailRares!=null)jailRares.stop();if(rangedRares!=null)rangedRares.stop();if(rareCombat!=null)rareCombat.stop();BossEffects.clear();BossWarnings.clear();SpecialDamage.clear();if(relicItems!=null)relicItems.stopArmorRares();if(mages!=null)mages.stop();if(archers!=null)archers.stop();if(species!=null)species.stop();if(duel!=null)duel.stop();if(safety!=null)safety.stop();if(statistics!=null)statistics.stop();if(pillagers!=null)pillagers.stop();
      if(burstLaunch!=null)burstLaunch.stop();
      if(animalMinions!=null)animalMinions.stop();
      if(spawnpoints!=null)spawnpoints.stop();
      if(deathVisuals!=null)deathVisuals.stop();
      if(relicItems!=null)relicItems.stopLootAnimations();
      CosmeticFX.clear();VisualProviders.stop();if(auras!=null)auras.stop();
      if(abilities!=null)abilities.stop();
      if(crystals!=null)crystals.stop();
      if(visualPack!=null)visualPack.stop();
      if(cinematics!=null)cinematics.stop();
      if(hordeSpecials!=null)hordeSpecials.stop();
      pendingHordes.clear();
      if (shulkers!=null)shulkers.stop();
      if (guard != null) guard.cleanup();
      if (this.bossManager != null) {
         this.bossManager.stopAllAttacks();
      }

      if (this.tracker != null) {
         this.tracker.stop();
      }
   }
}
