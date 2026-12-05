package dev.cazajefes;
import com.google.gson.*;import org.junit.Test;import static org.junit.Assert.*;
public class ArmadilloShellSettingsTest {
 @Test public void shellReducesDamageWithoutImmunityAndHealsOnlyABoundedAmount(){var settings=ArmadilloShellSettings.read(new JsonObject());assertEquals(5000,settings.duration());assertEquals(15000,settings.cooldown());assertEquals(.65,settings.incoming(),0);assertEquals(.005,settings.healing(),0);assertEquals(8,settings.maximumHeal(),0);assertTrue(settings.incoming()>0);}
 @Test public void aShellCannotCoverTheBossForever(){var settings=ArmadilloShellSettings.read(JsonParser.parseString("{\"durationMillis\":999999,\"cooldownMillis\":1,\"incomingMultiplier\":0}").getAsJsonObject());assertEquals(5000,settings.duration());assertTrue(settings.cooldown()>settings.duration());assertEquals(.2,settings.incoming(),0);}
}
