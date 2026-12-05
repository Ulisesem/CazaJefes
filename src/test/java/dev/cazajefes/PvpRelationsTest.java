package dev.cazajefes;
import org.junit.Test;import static org.junit.Assert.*;
public class PvpRelationsTest {
 @Test public void cosmeticTeamsWithFriendlyFireRemainEnemies(){assertFalse(PvpRelations.ally(true,true));assertFalse(PvpRelations.ally(false,false));assertFalse(PvpRelations.ally(false,true));assertTrue(PvpRelations.ally(true,false));}
}
