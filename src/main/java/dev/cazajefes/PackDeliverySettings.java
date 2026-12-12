package dev.cazajefes;

import org.bukkit.configuration.file.YamlConfiguration;

/** Versioned public asset; unrelated server packs remain stacked, never removed. */
final class PackDeliverySettings {
    static final String URL="https://github.com/Ulisesem/CazaJefes/releases/download/visual-pack-1.63.0/CazaJefes-Visual.zip";
    static final String SHA1="0d45f4b9a9c54607b626d6d82b31d9455be3950c";
    static boolean migrate(YamlConfiguration config){
        boolean changed=false;
        String previousUrl=config.getString("audio-pack.url","");
        boolean oldOfficial=previousUrl.equals("https://github.com/Ulisesem/CazaJefes/releases/download/visual-pack-1.62.1/CazaJefes-Visual.zip")
            &&config.getString("audio-pack.sha1","").equalsIgnoreCase("010ea6ffd0cc132d084a95d8a79e1cc82e1ac983");
        if(previousUrl.isBlank()||oldOfficial){
            config.set("audio-pack.url",URL);config.set("audio-pack.sha1",SHA1);changed=true;
        }
        if(!config.contains("audio-pack.required")){config.set("audio-pack.required",true);changed=true;}
        if(!config.contains("audio-pack.timeout-seconds")){config.set("audio-pack.timeout-seconds",120);changed=true;}
        return changed;
    }
}
