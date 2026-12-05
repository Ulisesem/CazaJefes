package dev.cazajefes;
import java.util.*;
import org.bukkit.*;
import org.bukkit.block.Block;
import org.bukkit.entity.*;
import org.bukkit.event.entity.*;
import org.bukkit.inventory.ItemStack;
import dev.cazajefes.ai.visual.BossVisuals;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;

/** Instant local excavation and telegraphed packet-only TNT; restoration is journaled first. */
final class CavePassages {
 private record Charge(UUID boss,UUID target,Location center,int due,BreachSettings settings,BossVisuals.View view){}
 private final CazaJefesPlugin plugin;
 private final Map<UUID,Integer> fastUntil=new HashMap<>(),ready=new HashMap<>();
 private final Map<UUID,Charge> charges=new HashMap<>();
 private final Map<UUID,Integer> tickBudget=new HashMap<>(),budgetTick=new HashMap<>();
 private int globalTick,globalUsed;
 private final org.bukkit.scheduler.BukkitTask timer;
 CavePassages(CazaJefesPlugin plugin){this.plugin=plugin;timer=Bukkit.getScheduler().runTaskTimer(plugin,this::tick,5,5);}
 private BreachSettings settings(LivingEntity boss){var id=boss.getPersistentDataContainer().get(new NamespacedKey("cazajefes","boss_type"),org.bukkit.persistence.PersistentDataType.STRING);var definition=BossCatalog.get(id);return BreachSettings.read(definition==null?new com.google.gson.JsonObject():BossTuning.section(definition,"excavation"));}
 double speed(LivingEntity boss){return Bukkit.getCurrentTick()<fastUntil.getOrDefault(boss.getUniqueId(),0)?settings(boss).speed():1;}
 static boolean breakable(Material type){return type!=Material.BEDROCK&&type!=Material.AIR&&type!=Material.CAVE_AIR&&type!=Material.VOID_AIR;}
 private boolean allowed(LivingEntity boss,Block block){return breakable(block.getType())&&block.getWorld().isChunkLoaded(block.getX()>>4,block.getZ()>>4)&&ArenaBoundary.allowsTerrain(boss,block.getLocation());}
 boolean open(LivingEntity boss,Player target,Location attempted){
  if(target==null||!attempted.isChunkLoaded()||target.getWorld()!=boss.getWorld()||attempted.getWorld()!=boss.getWorld()||boss.isDead())return false;
  if(plugin.getConfig().getBoolean("combat.respect-mob-griefing",false)&&!Boolean.TRUE.equals(boss.getWorld().getGameRuleValue(GameRule.MOB_GRIEFING)))return false;
  if(!routeAllows(boss,target))return false;
  BreachSettings settings=settings(boss);Set<Block> batch=new LinkedHashSet<>();
  collect(boss,attempted,batch,settings.maximumBlocks());
  var delta=target.getLocation().toVector().subtract(boss.getLocation().toVector());double distance=delta.length();
  if(distance>.01){delta.normalize();double reach=Math.min(settings.lookAhead(),distance);for(double step=.5;step<=reach&&batch.size()<settings.maximumBlocks();step+=.5)collect(boss,boss.getLocation().clone().add(delta.clone().multiply(step)),batch,settings.maximumBlocks());}
  if(batch.isEmpty())return false;Location chargeAt=batch.iterator().next().getLocation().add(.5,.1,.5);boolean changed=excavate(boss,batch,settings.maximumBlocks(),true);
  if(changed){fastUntil.put(boss.getUniqueId(),Bukkit.getCurrentTick()+40);boss.getWorld().playSound(attempted,Sound.BLOCK_STONE_BREAK,.7f,1.35f);arm(boss,target,chargeAt,settings);}
  return changed;
 }
 private boolean routeAllows(LivingEntity boss,Player target){var definition=BossCatalog.get(boss.getPersistentDataContainer().get(new NamespacedKey("cazajefes","boss_type"),org.bukkit.persistence.PersistentDataType.STRING));var options=definition==null?new com.google.gson.JsonObject():BossTuning.section(definition,"excavation");double tolerance=BossTuning.number(options,"maxTargetHeightDifference",.05,0,1);int scan=(int)BossTuning.number(options,"roofScan",12,3,24);return CaveRouteRules.allowed(target.getY()-boss.getY(),tolerance,BossTuning.flag(options,"onlyInCaves",true),covered(boss.getLocation().add(0,boss.getHeight(),0),scan),covered(target.getEyeLocation(),scan));}
 private double maximumRise(LivingEntity boss){var definition=BossCatalog.get(boss.getPersistentDataContainer().get(new NamespacedKey("cazajefes","boss_type"),org.bukkit.persistence.PersistentDataType.STRING));return definition==null?.05:BossTuning.number(BossTuning.section(definition,"excavation"),"maxTargetHeightDifference",.05,0,1);}
 private boolean covered(Location head,int range){for(int y=head.getBlockY()+1;y<=head.getBlockY()+range&&y<head.getWorld().getMaxHeight();y++){Block block=head.getWorld().getBlockAt(head.getBlockX(),y,head.getBlockZ());if(!block.isPassable()&&!block.getType().name().endsWith("_LEAVES"))return true;}return false;}
 private void collect(LivingEntity boss,Location at,Set<Block> batch,int limit){var bounds=boss.getBoundingBox().shift(at.toVector().subtract(boss.getLocation().toVector())).expand(.05,-.001,.05);World world=at.getWorld();
  for(int x=(int)Math.floor(bounds.getMinX());x<=Math.floor(bounds.getMaxX())&&batch.size()<limit;x++)for(int y=(int)Math.floor(bounds.getMinY());y<=Math.floor(bounds.getMaxY())&&batch.size()<limit;y++)for(int z=(int)Math.floor(bounds.getMinZ());z<=Math.floor(bounds.getMaxZ())&&batch.size()<limit;z++){
   if(y<world.getMinHeight()||y>=world.getMaxHeight()||!world.isChunkLoaded(x>>4,z>>4))continue;Block block=world.getBlockAt(x,y,z);if(!block.isPassable()&&allowed(boss,block))batch.add(block);
  }
 }
 private boolean excavate(LivingEntity boss,Collection<Block> candidates,int maximum,boolean useBudget){
  int tick=Bukkit.getCurrentTick();if(globalTick!=tick){globalTick=tick;globalUsed=0;}if(budgetTick.getOrDefault(boss.getUniqueId(),-1)!=tick){budgetTick.put(boss.getUniqueId(),tick);tickBudget.put(boss.getUniqueId(),0);}
  int remaining=useBudget?Math.min(maximum-tickBudget.getOrDefault(boss.getUniqueId(),0),768-globalUsed):maximum;if(remaining<=0)return false;
  List<Block> accepted=new ArrayList<>();for(Block block:candidates){if(accepted.size()>=remaining)break;if(!allowed(boss,block)||block.isPassable())continue;var data=block.getBlockData();if(new EntityChangeBlockEvent(boss,block,Material.CAVE_AIR.createBlockData()).callEvent()&&data.equals(block.getBlockData()))accepted.add(block);}
  if(accepted.isEmpty()||!plugin.terrain.remember(boss,accepted))return false;
  int shown=0;for(Block block:accepted){var data=block.getBlockData();block.setType(Material.CAVE_AIR,false);if(shown++<8)CosmeticFX.emit(Particle.BLOCK,block.getLocation().add(.5,.5,.5),3,.2,.2,.2,0,data);}
  globalUsed+=accepted.size();tickBudget.merge(boss.getUniqueId(),accepted.size(),Integer::sum);return true;
 }
 private void arm(LivingEntity boss,Player target,Location center,BreachSettings settings){int tick=Bukkit.getCurrentTick();if(!settings.tnt()||charges.size()>=32||charges.containsKey(boss.getUniqueId())||tick<ready.getOrDefault(boss.getUniqueId(),0)||!ArenaBoundary.allowsTerrain(boss,center)||plugin.customEncounter.attacking(boss)||plugin.abilities.occupied(boss))return;
  BossVisuals.View view=plugin.customEncounter.visuals().meteor(center.clone().add(0,.4,0),new ItemStack(Material.TNT));charges.put(boss.getUniqueId(),new Charge(boss.getUniqueId(),target.getUniqueId(),center.clone(),tick+settings.fuse(),settings,view));ready.put(boss.getUniqueId(),tick+settings.cooldown());plugin.customEncounter.reserveBreach(boss,settings.fuse()+10);
  center.getWorld().playSound(center,Sound.ENTITY_TNT_PRIMED,1,1);for(Player player:center.getWorld().getNearbyPlayers(center,24))if(CombatGuard.eligible(player)&&ArenaBoundary.allows(boss,player.getLocation()))BossWarnings.send(player,Component.text("CARGA DE RUPTURA · TNT · "+String.format(Locale.ROOT,"%.1f",settings.fuse()/20.0)+" s · ¡Aléjate!",NamedTextColor.RED));
 }
 private void tick(){int tick=Bukkit.getCurrentTick();for(var charge:List.copyOf(charges.values())){Entity entity=Bukkit.getEntity(charge.boss());if(!(entity instanceof LivingEntity boss)||boss.isDead()||!boss.isValid()||!charge.center().isChunkLoaded()){close(charge);continue;}Player target=Bukkit.getPlayer(charge.target());if(target==null||!target.getWorld().equals(boss.getWorld())||target.getY()-boss.getY()>maximumRise(boss)){close(charge);continue;}charge.view().move(charge.center().clone().add(0,.4,0));
   if(tick>=charge.due()){close(charge);detonate(boss,charge);continue;}
   if(tick%10==0){var at=charge.center();for(int i=0;i<12;i++){double angle=i*Math.PI/6;CosmeticFX.emit(Particle.DUST,at.clone().add(Math.cos(angle)*charge.settings().radius(),.12,Math.sin(angle)*charge.settings().radius()),1,0,0,0,0,new Particle.DustOptions(Color.fromRGB(255,75,60),.6f));}}
  }
  ready.entrySet().removeIf(e->e.getValue()<tick&&!charges.containsKey(e.getKey()));fastUntil.values().removeIf(end->end<tick);budgetTick.keySet().removeIf(id->!fastUntil.containsKey(id)&&!charges.containsKey(id));tickBudget.keySet().retainAll(budgetTick.keySet());
 }
 private void detonate(LivingEntity boss,Charge charge){Location center=charge.center();double radius=charge.settings().radius();List<Block> blocks=new ArrayList<>();World world=center.getWorld();int extent=(int)Math.ceil(radius);
  for(int x=-extent;x<=extent;x++)for(int y=-extent;y<=extent;y++)for(int z=-extent;z<=extent;z++)if(x*x+y*y+z*z<=radius*radius){int bx=center.getBlockX()+x,by=center.getBlockY()+y,bz=center.getBlockZ()+z;if(by<world.getMinHeight()||by>=world.getMaxHeight()||!world.isChunkLoaded(bx>>4,bz>>4))continue;Block block=world.getBlockAt(bx,by,bz);if(allowed(boss,block)&&!block.isPassable())blocks.add(block);}
  var explosion=new EntityExplodeEvent(boss,center,blocks,0,ExplosionResult.DESTROY);if(!explosion.callEvent())return;excavate(boss,explosion.blockList(),charge.settings().maximumBlocks(),true);
  CosmeticFX.emit(Particle.EXPLOSION,center,1);CosmeticFX.emit(Particle.ELECTRIC_SPARK,center,16,.7,.6,.7,.08);world.playSound(center,Sound.ENTITY_GENERIC_EXPLODE,1,.85f);
  for(Player player:world.getNearbyPlayers(center,radius)){if(player.getLocation().distanceSquared(center)>radius*radius||!PvpRelations.allowsAt(player.getLocation())||!ArenaBoundary.allows(boss,player.getLocation()))continue;var direction=player.getEyeLocation().toVector().subtract(center.toVector());double distance=direction.length();if(distance>.2&&world.rayTraceBlocks(center.clone().add(0,.2,0),direction.normalize(),Math.max(0,distance-.2),FluidCollisionMode.NEVER,true)!=null)continue;SpecialDamage.hit(boss,player,charge.settings().damage());}
 }
 private void close(Charge charge){if(charges.remove(charge.boss(),charge))charge.view().close();}
 void release(UUID id){Charge charge=charges.get(id);if(charge!=null)close(charge);fastUntil.remove(id);ready.remove(id);tickBudget.remove(id);budgetTick.remove(id);}
 void stop(){timer.cancel();for(Charge charge:List.copyOf(charges.values()))close(charge);fastUntil.clear();ready.clear();tickBudget.clear();budgetTick.clear();}
}
