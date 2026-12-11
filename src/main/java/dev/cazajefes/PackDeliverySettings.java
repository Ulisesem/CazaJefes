package dev.cazajefes;

import org.bukkit.configuration.file.YamlConfiguration;

/** Versioned public asset; unrelated server packs remain stacked, never removed. */
final class PackDeliverySettings {
    static final String URL="https://github.com/Ulisesem/CazaJefes/releases/download/visual-pack-1.62.1/CazaJefes-Visual.zip";
    static final String SHA1="010ea6ffd0cc132d084a95d8a79e1cc82e1ac983";
    static boolean migrate(YamlConfiguration config){
        boolean changed=false;
        if(config.getString("audio-pack.url","").isBlank()){
            config.set("audio-pack.url",URL);config.set("audio-pack.sha1",SHA1);changed=true;
        }
        if(!config.contains("audio-pack.required")){config.set("audio-pack.required",true);changed=true;}
        if(!config.contains("audio-pack.timeout-seconds")){config.set("audio-pack.timeout-seconds",120);changed=true;}
        return changed;
    }
}
