package dev.cazajefes;
import org.junit.Test;import static org.junit.Assert.*;
public class CaveRouteRulesTest {
 @Test public void heightNeverTriggersExcavationEvenUnderARoof(){assertFalse(CaveRouteRules.allowed(.06,.05,true,true,true));assertFalse(CaveRouteRules.allowed(1,.5,true,true,true));assertFalse(CaveRouteRules.allowed(4,.5,false,true,true));assertFalse(CaveRouteRules.allowed(Double.NaN,.5,true,true,true));}
 @Test public void playersEnteringOrLeavingACaveCanBeFollowed(){assertTrue(CaveRouteRules.allowed(0,.5,true,false,true));assertTrue(CaveRouteRules.allowed(-2,.5,true,true,false));assertFalse(CaveRouteRules.allowed(0,.5,true,false,false));}
}
