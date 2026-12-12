package dev.cazajefes;

import com.google.gson.JsonParser;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.*;
import org.bukkit.entity.EntityType;

/** Registry of authored assets. Unknown IDs never become missing client models. */
final class PackFigures {
    record Figure(String entity,String model,String label,String family){}
    private static final Map<String,Figure> BY_ENTITY=load();
    private static Map<String,Figure> load(){
        var map=new TreeMap<String,Figure>();
        try(var input=PackFigures.class.getResourceAsStream("/visual-pack-figures.json")){
            if(input==null)throw new IllegalStateException("Falta visual-pack-figures.json");
            var root=JsonParser.parseReader(new InputStreamReader(input,StandardCharsets.UTF_8)).getAsJsonObject();
            for(var entry:root.entrySet()){
                var figure=entry.getValue().getAsJsonObject();String id=figure.get("model").getAsString();
                if(!id.matches("[a-z0-9_]{1,48}"))throw new IllegalStateException("Figura inválida: "+id);
                map.put(entry.getKey(),new Figure(entry.getKey(),id,figure.get("label").getAsString(),figure.get("family").getAsString()));
            }
        }catch(java.io.IOException failure){throw new IllegalStateException("No se pudo cargar el catálogo de figuras",failure);}
        return Collections.unmodifiableMap(map);
    }
    static Collection<Figure> all(){return BY_ENTITY.values();}
    static boolean supported(String id){return id!=null && BY_ENTITY.values().stream().anyMatch(f->f.model().equals(id));}
    static String select(String configured,EntityType entity){
        if(supported(configured))return configured;
        if("family".equals(configured))return null;
        var figure=BY_ENTITY.get(entity.name());return figure==null?null:figure.model();
    }
}
