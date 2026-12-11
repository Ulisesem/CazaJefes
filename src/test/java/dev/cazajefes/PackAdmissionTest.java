package dev.cazajefes;

import java.util.*;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.event.player.PlayerResourcePackStatusEvent.Status;
import org.junit.Test;
import static org.junit.Assert.*;

public class PackAdmissionTest {
 @Test public void acceptanceAndDownloadDoNotMeanThePackWasApplied(){
  var tracker=new PackLoadTracker(120000);var id=UUID.randomUUID();assertTrue(tracker.begin(id,0));
  assertEquals(PackLoadTracker.Result.WAITING,tracker.status(id,Status.ACCEPTED));assertFalse(tracker.loaded(id));
  assertEquals(PackLoadTracker.Result.WAITING,tracker.status(id,Status.DOWNLOADED));assertFalse(tracker.loaded(id));
  assertEquals(PackLoadTracker.Result.READY,tracker.status(id,Status.SUCCESSFULLY_LOADED));assertTrue(tracker.loaded(id));
  assertTrue(tracker.expired(1_000_000).isEmpty());
 }
 @Test public void everyTerminalFailureRevokesLoadedState(){
  for(Status status:List.of(Status.DECLINED,Status.FAILED_DOWNLOAD,Status.FAILED_RELOAD,Status.INVALID_URL,Status.DISCARDED)){
   var tracker=new PackLoadTracker(120000);var id=UUID.randomUUID();tracker.begin(id,0);tracker.status(id,Status.SUCCESSFULLY_LOADED);
   assertEquals(status.name(),PackLoadTracker.Result.FAILED,tracker.status(id,status));assertFalse(tracker.loaded(id));
   assertEquals(PackLoadTracker.Result.IGNORED,tracker.status(id,Status.SUCCESSFULLY_LOADED));
  }
 }
 @Test public void incompleteRequestsExpireAtTheConfiguredDeadline(){
  var tracker=new PackLoadTracker(120000);var id=UUID.randomUUID();tracker.begin(id,500);
  assertTrue(tracker.expired(120499).isEmpty());assertEquals(List.of(id),tracker.expired(120500));
  assertTrue(tracker.expired(120501).isEmpty());assertFalse(tracker.loaded(id));
 }
 @Test public void spammingOfferDoesNotExtendTheDeadlineOrResendLoadedPacks(){
  var tracker=new PackLoadTracker(30000);var id=UUID.randomUUID();assertTrue(tracker.begin(id,0));assertFalse(tracker.begin(id,29000));
  assertEquals(List.of(id),tracker.expired(30000));assertTrue(tracker.begin(id,31000));tracker.status(id,Status.SUCCESSFULLY_LOADED);assertFalse(tracker.begin(id,32000));
 }
 @Test public void reconnectAndShutdownRemovePreviousAdmission(){
  var tracker=new PackLoadTracker(120000);var id=UUID.randomUUID();tracker.begin(id,0);tracker.status(id,Status.SUCCESSFULLY_LOADED);
  tracker.remove(id);assertFalse(tracker.loaded(id));assertEquals(PackLoadTracker.Result.IGNORED,tracker.status(id,Status.SUCCESSFULLY_LOADED));
  assertTrue(tracker.begin(id,100));tracker.clear();assertTrue(tracker.expired(200000).isEmpty());assertTrue(tracker.begin(id,200001));
 }
 @Test public void waitingAndLoadedPlayersAreIndependent(){
  var tracker=new PackLoadTracker(30000);var ready=UUID.randomUUID();var waiting=UUID.randomUUID();tracker.begin(ready,0);tracker.begin(waiting,0);
  tracker.status(ready,Status.SUCCESSFULLY_LOADED);assertEquals(List.of(waiting),tracker.expired(30000));assertTrue(tracker.loaded(ready));
 }
 @Test public void oldEmptyConfigurationGetsAWorkingHostedRequiredPack(){
  var config=new YamlConfiguration();config.set("audio-pack.url","");config.set("audio-pack.sha1","");config.set("models.gorath.id","custom_gorath");
  assertTrue(PackDeliverySettings.migrate(config));assertTrue(config.getBoolean("audio-pack.required"));assertEquals(120,config.getInt("audio-pack.timeout-seconds"));
  assertTrue(CinematicCues.validPack(config.getString("audio-pack.url"),config.getString("audio-pack.sha1")));
  assertEquals("custom_gorath",config.getString("models.gorath.id"));assertFalse(PackDeliverySettings.migrate(config));
 }
 @Test public void existingCustomHostingIsPreservedAndMadeRequiredByDefault(){
  var config=new YamlConfiguration();config.set("audio-pack.url","https://example.com/custom.zip");config.set("audio-pack.sha1","0123456789abcdef0123456789abcdef01234567");
  PackDeliverySettings.migrate(config);assertTrue(config.getBoolean("audio-pack.required"));assertEquals("https://example.com/custom.zip",config.getString("audio-pack.url"));
  assertEquals("0123456789abcdef0123456789abcdef01234567",config.getString("audio-pack.sha1"));
 }
 @Test public void bundledArchiveExactlyMatchesThePublishedDigestAndConfig()throws Exception{
  try(var stream=getClass().getResourceAsStream("/visual-pack/CazaJefes-Visual.zip")){
   assertNotNull(stream);String sha=HexFormat.of().formatHex(java.security.MessageDigest.getInstance("SHA-1").digest(stream.readAllBytes()));assertEquals(PackDeliverySettings.SHA1,sha);
  }
  var config=new YamlConfiguration();config.load(new java.io.InputStreamReader(getClass().getResourceAsStream("/cinematics.yml"),java.nio.charset.StandardCharsets.UTF_8));
  assertTrue(config.getBoolean("audio-pack.required"));assertEquals(PackDeliverySettings.URL,config.getString("audio-pack.url"));assertEquals(PackDeliverySettings.SHA1,config.getString("audio-pack.sha1"));
 }
}
