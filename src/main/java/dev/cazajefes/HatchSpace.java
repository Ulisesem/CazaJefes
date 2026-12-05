package dev.cazajefes;

import java.util.*;
import com.google.gson.JsonObject;
import org.bukkit.*;
import org.bukkit.block.Block;
import org.bukkit.block.data.BlockData;
import org.bukkit.entity.LivingEntity;
import org.bukkit.event.entity.EntityChangeBlockEvent;
import org.bukkit.util.BoundingBox;

/** Plan a complete chamber before mutating terrain; blocked sites can use nearby supported space. */
final class HatchSpace {
 interface Access {
  default void rejected(String reason){}
  boolean allowed(Location at);
  default boolean supported(Location at){return HatchSpace.supported(at);}
  boolean terrain(Block block);
  boolean change(Block block);
  boolean remember(Collection<Block> blocks);
  default void opened(LivingEntity boss){}
 }
 private record Plan(Location at,Map<Block,BlockData> blocks){}
 static boolean clear(LivingEntity boss,double width,double height,TerrainRestoration terrain,JsonObject config){
  return clear(boss,width,height,terrain,config,new LinkedHashSet<>());
 }
 static boolean clear(LivingEntity boss,double width,double height,TerrainRestoration terrain,JsonObject config,Set<String> reasons){
  return clear(boss,width,height,HatchSettings.read(config),new Access(){
   public void rejected(String reason){reasons.add(reason);}
   public boolean allowed(Location at){return ArenaBoundary.allows(boss,at)&&PvpRelations.allowsAt(at);}
   public boolean terrain(Block block){return ArenaBoundary.allowsTerrain(boss,block.getLocation());}
   public boolean change(Block block){return new EntityChangeBlockEvent(boss,block,Material.CAVE_AIR.createBlockData()).callEvent();}
   public boolean remember(Collection<Block> blocks){return terrain.remember(boss,blocks);}
   public void opened(LivingEntity body){
    CosmeticFX.emit(Particle.EXPLOSION_EMITTER,body.getLocation().add(0,.8,0),1,0,0,0,0);
    body.getWorld().playSound(body.getLocation(),Sound.ENTITY_GENERIC_EXPLODE,1.5f,.65f);
   }
  });
 }
 static boolean clear(LivingEntity boss,double width,double height,HatchSettings settings,Access access){
  Location origin=boss.getLocation();
  Plan original=inspect(origin,width,height,settings.allowClearing(),access);
  if(original!=null&&apply(boss,original,access))return true;
  List<Location> candidates=candidates(origin,settings);
  // Prefer existing air to digging another chamber, especially inside protected arenas.
  for(Location at:candidates){if(!access.supported(at))continue;Plan plan=inspect(at,width,height,false,access);if(plan!=null&&apply(boss,plan,access))return true;}
  if(settings.allowClearing())for(Location at:candidates){if(!access.supported(at))continue;Plan plan=inspect(at,width,height,true,access);if(plan!=null&&apply(boss,plan,access))return true;}
  return false;
 }
 static List<Location> candidates(Location origin,HatchSettings settings){
  List<Location> locations=new ArrayList<>();
  for(int dy:new int[]{1,2,3,4,-1})locations.add(origin.clone().add(0,dy,0));
  outer:for(int dy:new int[]{0,1,-1,2})for(int ring=1;ring<=settings.searchRadius();ring++)for(int side=0;side<8;side++){
   double angle=side*Math.PI/4;locations.add(origin.clone().add(Math.round(Math.cos(angle)*ring),dy,Math.round(Math.sin(angle)*ring)));
   if(locations.size()>=settings.maxCandidates())break outer;
  }
  return locations;
 }
 private static boolean supported(Location at){
  var w=at.getWorld();if(at.getY()<=w.getMinHeight()||at.getY()>=w.getMaxHeight()||!at.isChunkLoaded())return false;
  Material floor=w.getBlockAt(at.getBlockX(),(int)Math.floor(at.getY()-.05),at.getBlockZ()).getType();
  return floor.isSolid()&&floor!=Material.MAGMA_BLOCK&&floor!=Material.CACTUS||floor==Material.WATER||floor==Material.BUBBLE_COLUMN;
 }
 private static Plan inspect(Location at,double width,double height,boolean clearing,Access access){
  if(!Double.isFinite(width)||!Double.isFinite(height)||width<=0||height<=0){access.rejected("dimensiones inválidas");return null;}
  var world=at.getWorld();var box=new BoundingBox(at.getX()-width/2-.15,at.getY(),at.getZ()-width/2-.15,at.getX()+width/2+.15,at.getY()+height+.05,at.getZ()+width/2+.15);
  if(box.getMinY()<world.getMinHeight()||box.getMaxY()>=world.getMaxHeight()){access.rejected("altura fuera del mundo");return null;}
  if(!world.getWorldBorder().isInside(at)){access.rejected("borde del mundo");return null;}
  if(!access.allowed(at)){access.rejected("arena o PvP no permitido");return null;}
  int minX=(int)Math.floor(box.getMinX()),maxX=(int)Math.floor(box.getMaxX()),minY=(int)Math.floor(box.getMinY()),maxY=(int)Math.floor(box.getMaxY()),minZ=(int)Math.floor(box.getMinZ()),maxZ=(int)Math.floor(box.getMaxZ());
  if((long)(maxX-minX+1)*(maxY-minY+1)*(maxZ-minZ+1)>4096){access.rejected("volumen del boss demasiado grande");return null;}
  Map<Block,BlockData> blocks=new LinkedHashMap<>();
  for(int x=minX;x<=maxX;x++)for(int z=minZ;z<=maxZ;z++){
   if(!world.isChunkLoaded(x>>4,z>>4)){access.rejected("chunk no cargado");return null;}
   for(int y=minY;y<=maxY;y++){
    Block block=world.getBlockAt(x,y,z);if(!access.allowed(block.getLocation())){access.rejected("arena o PvP no permitido");return null;}
    if(block.isPassable()||block.isLiquid())continue;
    if(block.getType()==Material.BEDROCK){access.rejected("bedrock");return null;}
    if(!clearing){access.rejected("espacio ocupado");return null;}
    if(!access.terrain(block)){access.rejected("terreno protegido");return null;}
    blocks.put(block,block.getBlockData());
   }
  }
  return new Plan(at,blocks);
 }
 private static boolean apply(LivingEntity boss,Plan plan,Access access){
  for(var entry:plan.blocks().entrySet())if(!access.change(entry.getKey())||!entry.getKey().getBlockData().equals(entry.getValue())){access.rejected("cambio de bloque cancelado por otro plugin");return false;}
  Location before=boss.getLocation();boolean moved=before.distanceSquared(plan.at())>.0001;
  if(moved&&!boss.teleport(plan.at())){access.rejected("teletransporte cancelado");return false;}
  if(!plan.blocks().isEmpty()&&!access.remember(plan.blocks().keySet())){if(moved)boss.teleport(before);access.rejected("no se pudo guardar la restauración");return false;}
  for(var entry:plan.blocks().entrySet()){
   Block block=entry.getKey();block.setType(Material.CAVE_AIR,false);
   CosmeticFX.emit(Particle.BLOCK,block.getLocation().add(.5,.5,.5),2,.2,.2,.2,0,entry.getValue());
  }
  if(!plan.blocks().isEmpty())access.opened(boss);
  return true;
 }
}
