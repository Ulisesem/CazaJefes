package dev.cazajefes;
import java.util.*;
import org.bukkit.*;
import org.bukkit.entity.Player;
import org.bukkit.event.*;
import org.bukkit.event.inventory.*;
import org.bukkit.inventory.*;
import net.kyori.adventure.text.format.NamedTextColor;

final class CounterGuide implements Listener {
 private final CazaJefesPlugin plugin;private final RelicItems items;
 CounterGuide(CazaJefesPlugin plugin,RelicItems items){this.plugin=plugin;this.items=items;}
 private static final class Page implements InventoryHolder {
  Inventory inventory;final MenuActionGate gate=new MenuActionGate();final Map<Integer,Runnable> actions=new HashMap<>(),alternates=new HashMap<>();
  public Inventory getInventory(){return inventory;}
 }
 void open(Player player,String id,int page,Runnable back){
  Page view=new Page();view.inventory=Bukkit.createInventory(view,54,PremiumStyle.heading(id==null?"Guía de counters":"Uso y contrajuego",NamedTextColor.AQUA));RecipePresentation.frame(view.inventory,Material.BLUE_STAINED_GLASS_PANE);
  if(id==null){
   var ids=CounterCatalog.ids();int pages=RecipePresentation.pages(ids.size(),20);page=Math.clamp(page,0,pages-1);int selected=page;int start=page*20,count=Math.min(20,ids.size()-start);int[] slots=RareMenuStyle.slots(count);
   view.inventory.setItem(4,PremiumStyle.tile(Material.SPYGLASS,"Conoce a tu rival",NamedTextColor.AQUA,true,"Página "+(page+1)+" / "+pages,"Explora qué frena cada rare y cómo responder."));
   for(int i=0;i<count;i++){String rare=ids.get(start+i);view.inventory.setItem(slots[i],card(rare,"Clic para consultar sus counters."));view.actions.put(slots[i],()->open(player,rare,0,()->open(player,null,selected,back)));}
   if(page>0){view.inventory.setItem(45,PremiumStyle.tile(Material.ARROW,"Anterior",NamedTextColor.AQUA,false));view.actions.put(45,()->open(player,null,selected-1,back));}
   if(page+1<pages){view.inventory.setItem(53,PremiumStyle.tile(Material.ARROW,"Siguiente",NamedTextColor.AQUA,false));view.actions.put(53,()->open(player,null,selected+1,back));}
  }else{
   view.inventory.setItem(4,card(id,"Compatible: "+RareCompatibility.label(id)));
   var matches=CounterCatalog.involving(id);int[] slots=RareMenuStyle.slots(matches.size());
   for(int i=0;i<matches.size();i++){var match=matches.get(i);boolean attacks=match.attack().equals(id);String other=attacks?match.counter():match.attack();view.inventory.setItem(slots[i],PremiumStyle.tile(RareCompatibility.property(other).icon,(attacks?"Te frena: ":"Contrarrestas: ")+RareAppearance.title(other),attacks?NamedTextColor.GOLD:NamedTextColor.GREEN,true,"Compatible: "+RareCompatibility.label(other),match.explanation(),"Clic: abrir su receta.","Clic derecho: ver su contrajuego."));view.actions.put(slots[i],()->recipe(player,other,()->open(player,id,0,back)));view.alternates.put(slots[i],()->open(player,other,0,()->open(player,id,0,back)));}
   if(matches.isEmpty())view.inventory.setItem(22,PremiumStyle.tile(Material.BOOK,"Utilidad y compatibilidad",NamedTextColor.AQUA,false,"Esta rare no tiene un counter directo registrado.",RareCompatibility.label(id)));
   view.inventory.setItem(40,PremiumStyle.tile(Material.CRAFTING_TABLE,"Ver receta de esta rare",NamedTextColor.GREEN,true,"Consulta ingredientes y fabrica desde el recetario."));view.actions.put(40,()->recipe(player,id,()->open(player,id,0,back)));
  }
  view.inventory.setItem(49,PremiumStyle.tile(Material.NETHER_STAR,"Volver",NamedTextColor.AQUA,false));view.actions.put(49,back);player.openInventory(view.inventory);
 }
 private ItemStack card(String id,String hint){return PremiumStyle.tile(RareCompatibility.property(id).icon,RareAppearance.title(id),NamedTextColor.AQUA,true,RareCompatibility.label(id),java.util.Objects.toString(RareAppearance.description(id),"Consulta su compatibilidad y receta."),hint);}
 private void recipe(Player player,String id,Runnable back){var executor=plugin.getCommand("rares").getExecutor();if(executor instanceof RaresMenu menu&&!menu.showRecipe(player,id,back))player.sendMessage("§bCounters §8» §7Esta rare no tiene una receta disponible.");}
 @EventHandler public void click(InventoryClickEvent event){if(!(event.getView().getTopInventory().getHolder() instanceof Page page))return;event.setCancelled(true);if(!(event.getWhoClicked() instanceof Player player)||!MenuActions.isActivation(event.getClick(),event.getRawSlot(),54))return;var action=event.isRightClick()?page.alternates.getOrDefault(event.getRawSlot(),page.actions.get(event.getRawSlot())):page.actions.get(event.getRawSlot());if(action!=null)MenuActions.dispatch(plugin,player,page,page.gate,action);}
 @EventHandler public void drag(InventoryDragEvent event){if(event.getView().getTopInventory().getHolder() instanceof Page)event.setCancelled(true);}
}
