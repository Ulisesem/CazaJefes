package dev.cazajefes;
import java.util.*;
/** Directed relationships describe the implemented interaction, not blanket immunity. */
final class CounterCatalog {
 record Match(String attack,String counter,String explanation){}
 static final List<Match> ALL=List.of(
  new Match("poison","antidoto_carmesi","Puede rechazar el Veneno entrante; no elimina el que ya tienes."),
  new Match("bleed","antidoto_carmesi","Puede rechazar el Wither del sangrado."),
  new Match("veto_vital","sangre_serena","Purifica Hex y protege brevemente contra su reaplicación."),
  new Match("sello_ruina","sangre_serena","Purifica Ruin y su bloqueo de curación."),
  new Match("weaken","sangre_serena","Elimina Debilidad y abre una ventana de protección."),
  new Match("slow","sangre_serena","Elimina Lentitud y abre una ventana de protección."),
  new Match("confuse","clarity","Reduce la duración de Náuseas; no reduce el daño físico."),
  new Match("blinding","clarity","Reduce la duración de Ceguera."),
  new Match("backstab","turtle","Puede anular el bonus por atacar por la espalda."),
  new Match("vampiricregeneration","garlic","Puede impedir el robo de vida del atacante."),
  new Match("cosecha_hierro","garlic","Puede impedir la curación de Leech."),
  new Match("pulso_retorno","garlic","Puede impedir la activación del drenaje de vida."),
  new Match("cadena_gravitoria","ancla_firme","Reduce el siguiente impulso si Anchor está activo."),
  new Match("martillo_carcelero","ancla_firme","Reduce el componente vertical del lanzamiento."),
  new Match("cerrojo_vacio","ancla_firme","Amortigua la atracción durante su ventana de activación."),
  new Match("combo_ruptura","piel_adamantina","Amortigua el bonus del combo cuando Guard activa."),
  new Match("filo_persecucion","piel_adamantina","Amortigua el daño condicionado de Pursuit."),
  new Match("colmillo_ponzona","piel_adamantina","Amortigua el daño condicionado de VenomStrike."),
  new Match("combo_ruptura","ruptura_combo","El contraataque Breaker borra el combo acumulado del rival contra ti."),
  new Match("voto_cazador","ruptura_combo","El contraataque Breaker consume el Focus pendiente del rival."),
  new Match("velo_niebla","vigia_fuga","Track revela con Brillo al objetivo invisible."),
  new Match("velo_niebla","cazador_espectral","RevealStrike añade daño contra objetivos invisibles o con Brillo."),
  new Match("regeneration","veto_vital","Hex reduce la curación recibida; Cleanse puede eliminarlo."),
  new Match("ultimo_aliento","veto_vital","Reduce la cura de LastStand cuando sobrevives al golpe."));
 static List<Match> involving(String id){return ALL.stream().filter(m->m.attack().equals(id)||m.counter().equals(id)).toList();}
 static List<String> ids(){var result=new LinkedHashSet<String>();for(var match:ALL){result.add(match.attack());result.add(match.counter());}return List.copyOf(result);}
 static String recipeRare(String key){for(String prefix:List.of("crear_esencia_rare_","crear_libro_"))if(key.startsWith(prefix)){String id=RareAliases.canonical(key.substring(prefix.length()));return RareCollections.ids().contains(id)?id:null;}return null;}
}
