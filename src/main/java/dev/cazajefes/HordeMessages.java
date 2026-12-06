package dev.cazajefes;
final class HordeMessages {
 static String render(String template,String boss,int count){return template.replace("{boss}",boss).replace("{count}",Integer.toString(count)).replace("6 súbditos",count+" súbditos").replace("6 minions",count+" minions").replace("6 lacaios",count+" lacaios");}
}
