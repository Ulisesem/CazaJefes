package dev.cazajefes;

import com.google.gson.JsonObject;
import java.util.Locale;
import java.util.Set;

/** One configuration per boss; dimensions are expressed in body proportions. */
record PackModelSettings(boolean enabled, String family, double scale, double height, double rotationSpeed) {
    private static final Set<String> FAMILIES = Set.of("executioner", "archer", "arcane", "tide", "ember", "void", "sky", "wild", "venom", "bastion");
    static PackModelSettings read(JsonObject json, String fallback) {
        String family = fallback;
        try { if (json.has("family")) family = json.get("family").getAsString().toLowerCase(Locale.ROOT); } catch (RuntimeException ignored) {}
        if (!FAMILIES.contains(family)) family = fallback;
        return new PackModelSettings(BossTuning.flag(json,"enabled",true), family,
            BossTuning.number(json,"scale",1,.25,3), BossTuning.number(json,"height",.55,0,2),
            BossTuning.number(json,"rotationSpeed",1.5,-6,6));
    }
    static JsonObject defaults(String family) {
        var json = new JsonObject();
        json.addProperty("enabled",true);json.addProperty("family",family);
        json.addProperty("scale",1);json.addProperty("height",.55);json.addProperty("rotationSpeed",1.5);
        return json;
    }
}
