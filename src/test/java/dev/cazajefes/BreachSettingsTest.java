package dev.cazajefes;
import com.google.gson.*;import org.bukkit.Material;import org.junit.Test;import static org.junit.Assert.*;
public class BreachSettingsTest {
 @Test public void excavationDefaultsAreImmediateAndBounded(){var settings=BreachSettings.read(new JsonObject());assertEquals(96,settings.maximumBlocks());assertEquals(6,settings.lookAhead(),0);assertEquals(1.25,settings.speed(),0);assertTrue(settings.tnt());assertTrue(settings.cooldown()>settings.fuse());assertEquals(6,settings.damage(),0);}
 @Test public void administratorCanDisableTntAndAdjustItsDamage(){var settings=BreachSettings.read(JsonParser.parseString("{\"tntEnabled\":false,\"playerDamage\":9,\"lookAhead\":8,\"maximumBlocks\":128}").getAsJsonObject());assertFalse(settings.tnt());assertEquals(9,settings.damage(),0);assertEquals(8,settings.lookAhead(),0);assertEquals(128,settings.maximumBlocks());}
 @Test public void malformedValuesCannotMakeUnboundedExplosions(){var settings=BreachSettings.read(JsonParser.parseString("{\"blastRadius\":999,\"fuseTicks\":0,\"tntCooldownTicks\":1,\"maximumBlocks\":9999}").getAsJsonObject());assertEquals(5,settings.radius(),0);assertEquals(20,settings.fuse());assertTrue(settings.cooldown()>=settings.fuse()+20);assertEquals(192,settings.maximumBlocks());}
 @Test public void bedrockIsNeverAnExcavationCandidate(){assertFalse(CavePassages.breakable(Material.BEDROCK));assertFalse(CavePassages.breakable(Material.AIR));assertTrue(CavePassages.breakable(Material.OBSIDIAN));assertTrue(CavePassages.breakable(Material.STONE));}
}
