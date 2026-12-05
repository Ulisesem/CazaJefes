package dev.cazajefes;
import com.google.gson.*;import org.junit.Test;import static org.junit.Assert.*;
public class RecoilSettingsTest {
 @Test public void acceptedHitsHaveABoundedReactionAndEnchantmentsMatter(){var rules=RecoilSettings.read(new JsonObject());assertTrue(rules.force(5,0,false)>0);assertTrue(rules.force(5,2,false)>rules.force(5,0,false));assertTrue(rules.force(999999,100,true)<=rules.maximum());assertEquals(6,rules.recovery());}
 @Test public void disabledAndCustomizedProfilesRemainConfigurable(){var rules=RecoilSettings.read(JsonParser.parseString("{\"enabled\":false,\"horizontal\":0.5,\"recoveryTicks\":4}").getAsJsonObject());assertFalse(rules.enabled());assertEquals(.5,rules.horizontal(),0);assertEquals(4,rules.recovery());}
}
