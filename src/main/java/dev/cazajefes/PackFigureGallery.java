package dev.cazajefes;

import java.util.*;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.*;
import org.bukkit.event.inventory.*;
import org.bukkit.inventory.*;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;

/** Actual model previews in Minecraft, rather than screenshots of a different renderer. */
final class PackFigureGallery implements Listener {
    private final CazaJefesPlugin plugin;
    private final VisualPack pack;
    private static final class Page implements InventoryHolder {
        Inventory inventory;final int number;Page(int number){this.number=number;}
        public Inventory getInventory(){return inventory;}
    }
    PackFigureGallery(CazaJefesPlugin plugin,VisualPack pack){this.plugin=plugin;this.pack=pack;Bukkit.getPluginManager().registerEvents(this,plugin);}
    void open(Player player,int requested){
        var figures=new ArrayList<>(PackFigures.all());int pages=(figures.size()+27)/28;
        int page=Math.clamp(requested,0,Math.max(0,pages-1));var holder=new Page(page);
        holder.inventory=Bukkit.createInventory(holder,54,PremiumStyle.heading(player,"Figuras · "+(page+1)+"/"+pages,NamedTextColor.AQUA));
        PremiumStyle.frame(holder.inventory,Material.BLUE_STAINED_GLASS_PANE);
        for(int n=0;n<28&&page*28+n<figures.size();n++){
            var figure=figures.get(page*28+n);var item=VisualPackItems.figure(figure.model());var meta=item.getItemMeta();
            meta.displayName(Component.text(figure.label(),NamedTextColor.AQUA).decorate(TextDecoration.BOLD).decoration(TextDecoration.ITALIC,false));
            meta.lore(List.of(Component.text(figure.entity(),NamedTextColor.GRAY),Component.text("Modelo: "+figure.model(),NamedTextColor.DARK_AQUA),Component.text("Se adapta al cuerpo y sigue al boss",NamedTextColor.GOLD)));item.setItemMeta(meta);
            holder.inventory.setItem(PremiumStyle.GRID[n],item);
        }
        if(page>0)holder.inventory.setItem(45,PremiumStyle.tile(Material.ARROW,"Anterior",NamedTextColor.AQUA,false));
        holder.inventory.setItem(49,PremiumStyle.tile(Material.BARRIER,"Cerrar",NamedTextColor.RED,false));
        if(page+1<pages)holder.inventory.setItem(53,PremiumStyle.tile(Material.ARROW,"Siguiente",NamedTextColor.AQUA,false));
        player.openInventory(holder.inventory);
    }
    @EventHandler public void click(InventoryClickEvent event){
        if(!(event.getView().getTopInventory().getHolder() instanceof Page page))return;
        event.setCancelled(true);if(!(event.getWhoClicked() instanceof Player player))return;
        if(!pack.ready(player)){player.closeInventory();return;}
        if(event.getRawSlot()==45&&page.number>0)open(player,page.number-1);
        else if(event.getRawSlot()==53)open(player,page.number+1);
        else if(event.getRawSlot()==49)player.closeInventory();
    }
    @EventHandler public void drag(InventoryDragEvent event){if(event.getView().getTopInventory().getHolder() instanceof Page)event.setCancelled(true);}
}
