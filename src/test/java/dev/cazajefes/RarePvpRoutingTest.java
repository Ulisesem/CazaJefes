package dev.cazajefes;
import java.lang.reflect.*;import java.nio.file.*;import java.util.*;import java.util.function.*;import org.bukkit.*;import org.bukkit.entity.*;import org.bukkit.scoreboard.*;import org.junit.*;import static org.junit.Assert.*;
public class RarePvpRoutingTest {
 @Rule public org.junit.rules.TemporaryFolder temp=new org.junit.rules.TemporaryFolder();
 static final class Fighter {
  UUID id=UUID.randomUUID();boolean online=true,dead,valid=true,pvp=true,ally;GameMode mode=GameMode.SURVIVAL;final World world;final Player player;final List<String> messages=new ArrayList<>();
  Fighter(){this(null);}Fighter(World shared){world=shared==null?proxy(World.class,(m,a)->m.equals("getPVP")?pvp:null):shared;
   var team=proxy(Team.class,(m,a)->switch(m){case "hasEntry"->ally;case "allowFriendlyFire"->false;default->null;});
   var board=proxy(Scoreboard.class,(m,a)->m.equals("getEntryTeam")?team:null);
   player=proxy(Player.class,(m,a)->switch(m){case "getUniqueId"->id;case "isOnline"->online;case "isDead"->dead;case "isValid"->valid;case "getGameMode"->mode;case "getWorld"->world;case "getName"->id.toString().substring(0,8);case "getScoreboard"->board;case "sendMessage"->{messages.add((String)a[0]);yield null;}default->null;});
  }
 }
 static <T>T proxy(Class<T> type,BiFunction<String,Object[],Object> fn){return type.cast(Proxy.newProxyInstance(type.getClassLoader(),new Class[]{type},(o,m,a)->{if(m.getName().equals("equals"))return o==a[0];if(m.getName().equals("hashCode"))return System.identityHashCode(o);return fn.apply(m.getName(),a);}));}
 void configure(String json)throws Exception{Path file=temp.getRoot().toPath().resolve("balance.json");Files.writeString(file,json);assertTrue(RareBalance.load(file,java.util.logging.Logger.getAnonymousLogger()));}
 @After public void reset()throws Exception{configure("{}");}
 @Test public void enemyPlayersAreRecipientsAndSpectatorsAreNot(){var a=new Fighter();var b=new Fighter(a.world);assertTrue(RareTargets.allowed(a.player,b.player));b.mode=GameMode.SPECTATOR;assertFalse(RareTargets.allowed(a.player,b.player));b.mode=GameMode.CREATIVE;assertFalse(RareTargets.allowed(a.player,b.player));b.mode=GameMode.ADVENTURE;assertTrue(RareTargets.allowed(a.player,b.player));b.online=false;assertFalse(RareTargets.allowed(a.player,b.player));}
 @Test public void alliedTeamsAndWorldPvpAreRespected(){var a=new Fighter();var b=new Fighter(a.world);a.ally=true;assertFalse(RareTargets.allowed(a.player,b.player));a.ally=false;a.pvp=false;assertFalse(RareTargets.allowed(a.player,b.player));}
 @Test public void selfBuffsRemainSelfBuffsEvenWithAnotherPlayerObject(){var a=new Fighter();var b=new Fighter(a.world);b.id=a.id;assertFalse(PvpRelations.enemy(a.player,b.player));assertTrue(RareTargets.allowed(a.player,a.player));}
 @Test public void mobsAndBossesRemainSupportedWhileDeadOrRemoteTargetsAreRejected(){var a=new Fighter();var mob=proxy(LivingEntity.class,(m,v)->switch(m){case "getUniqueId"->UUID.randomUUID();case "isValid"->true;case "isDead"->false;case "getWorld"->a.world;default->null;});assertTrue(RareTargets.allowed(a.player,mob));a.dead=true;assertFalse(RareTargets.allowed(a.player,mob));}
 @Test public void armorRetaliationResolvesTheShooterInsteadOfTheArrow(){var a=new Fighter();var arrow=proxy(Arrow.class,(m,v)->m.equals("getShooter")?a.player:null);assertSame(a.player,RareTargets.attacker(arrow));assertSame(a.player,RareTargets.attacker(a.player));assertNull(RareTargets.attacker(proxy(Entity.class,(m,v)->null)));}
 @Test public void legacyCombatDoesNotRequireModernChargedHits()throws Exception{configure("{}");assertTrue(RareTargets.charged(.05f));configure("{\"playerEffects\":{\"legacyCombat\":false}}");assertFalse(RareTargets.charged(.05f));assertTrue(RareTargets.charged(1));}
 @Test public void disablingPlayerRaresDoesNotDisableSelfEffectsOrMobRares()throws Exception{configure("{\"playerEffects\":{\"enabled\":false}}");var a=new Fighter();var b=new Fighter(a.world);assertFalse(RareTargets.allowed(a.player,b.player));assertTrue(RareTargets.allowed(a.player,a.player));}
 @Test public void reloadAddsPlayerSettingsAndPreservesAdministratorChoices()throws Exception{configure("{\"playerEffects\":{\"activationMessages\":false,\"legacyCombat\":false}}");var json=com.google.gson.JsonParser.parseString(Files.readString(temp.getRoot().toPath().resolve("balance.json"))).getAsJsonObject().getAsJsonObject("playerEffects");assertTrue(json.get("enabled").getAsBoolean());assertFalse(json.get("activationMessages").getAsBoolean());assertFalse(json.get("legacyCombat").getAsBoolean());assertTrue(json.get("respectScoreboardTeams").getAsBoolean());}
}
