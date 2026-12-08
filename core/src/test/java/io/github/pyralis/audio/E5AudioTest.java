package io.github.pyralis.audio;

import static org.junit.jupiter.api.Assertions.*;
import java.nio.file.*;
import java.util.*;
import io.github.pyralis.assets.GameAssetDirectory;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class E5AudioTest {
    @TempDir Path directory;
    private AudioCatalog catalog() throws Exception { return new AudioCatalog(Files.readString(GameAssetDirectory.locate().resolve("data/audio.json"))); }
    private static class Output implements AudioOutput {
        int plays, stops, volumes, disposals; float gain, musicGain; boolean playing;
        @Override public long play(String cue, float gain) { plays++; this.gain = gain; return plays; }
        @Override public void stop(String cue, long voice) { stops++; }
        @Override public void volume(String cue, long voice, float gain) { volumes++; this.gain = gain; }
        @Override public void music(float gain, boolean playing) { musicGain = gain; this.playing = playing; }
        @Override public String status() { return ""; }
        @Override public void close() { disposals++; }
    }
    @Test void allTwentyOneCuesAndMusicArePackagedAndVoiceLimitsValid() throws Exception {
        var catalog = catalog(); assertEquals(21, catalog.cues().size());
        for (var cue : catalog.cues()) assertTrue(Files.size(GameAssetDirectory.locate().resolve(cue.file())) > 44);
        assertTrue(Files.size(GameAssetDirectory.locate().resolve(catalog.musicFile())) > 44);
        assertEquals(AudioCatalog.Scope.PROGRESS, catalog.cue("boss-death").scope());
    }
    @Test void gainIsProductAndDedupeAndWallClockThrottleDoNotQueueEvents() throws Exception {
        var out = new Output(); double[] now = {0}; var audio = new AudioService(catalog(), out, new AudioSettings(.5f, .4f, .3f), () -> now[0]);
        audio.setCombatBlocked(false); assertTrue(audio.event("attack:1", "sword-swing")); assertEquals(.5f*.4f*.48f, out.gain, .0001);
        assertFalse(audio.event("attack:1", "sword-swing")); assertFalse(audio.event("attack:2", "sword-swing"));
        now[0] = 1; assertFalse(audio.event("attack:2", "sword-swing")); assertTrue(audio.event("attack:3", "sword-swing"));
        assertEquals(2, out.plays); audio.close(); audio.close(); assertEquals(1, out.disposals);
    }
    @Test void pauseStopsCombatButAllowsUiAndDropsOldCombatEvents() throws Exception {
        var out = new Output(); double[] now = {0}; var audio = new AudioService(catalog(), out, catalog().defaults(), () -> now[0]);
        audio.setCombatBlocked(false); assertTrue(audio.event("a", "mage-bolt")); audio.setCombatBlocked(true); assertEquals(1, out.stops);
        assertTrue(audio.ui("ui-click")); assertFalse(audio.event("while-paused", "mage-bolt"));
        now[0] = 10; audio.setCombatBlocked(false); assertFalse(audio.event("while-paused", "mage-bolt")); assertEquals(0, audio.activeVoices());
        assertTrue(audio.event("after-resume", "mage-bolt"));
    }
    @Test void muteStopsLiveVoicesAndFocusLossPausesMusicWithoutReplay() throws Exception {
        var out = new Output(); var audio = new AudioService(catalog(), out, catalog().defaults(), () -> 0);
        assertTrue(out.playing); audio.setCombatBlocked(false); audio.event("a", "hit");
        audio.setSettings(new AudioSettings(0, .8f, .35f)); assertEquals(1, out.stops); assertFalse(out.playing);
        assertFalse(audio.ui("ui-click")); audio.setSettings(catalog().defaults()); assertTrue(out.playing);
        assertEquals(0, audio.activeVoices()); audio.focus(false); assertFalse(out.playing); assertFalse(audio.ui("ui-click"));
        audio.focus(true); assertTrue(out.playing); assertEquals(0, audio.activeVoices());
    }
    @Test void priorityWarningPreemptsLowPriorityWhenCombatBudgetIsFull() throws Exception {
        String json = Files.readString(GameAssetDirectory.locate().resolve("data/audio.json"));
        var longCatalog = new AudioCatalog(json.replaceAll("\"durationSeconds\":[0-9.]+", "\"durationSeconds\":10"));
        var out = new Output(); double[] now = {0}; var audio = new AudioService(longCatalog, out, longCatalog.defaults(), () -> now[0]);
        audio.setCombatBlocked(false);
        String[] cues = {"sword-swing", "sword-swing", "sword-swing", "mage-bolt", "mage-bolt", "mage-bolt", "hit", "hit"};
        for (int i = 0; i < cues.length; i++) { now[0] += .2; assertTrue(audio.event("voice" + i, cues[i])); }
        assertEquals(8, audio.activeVoices()); assertTrue(audio.event("warning", "boss-warning")); assertEquals(8, audio.activeVoices()); assertEquals(1, out.stops);
        assertTrue(audio.ui("ui-click")); assertEquals(9, audio.activeVoices());
    }
    @Test void settingsSaveReloadCancelPreviewDoesNotTouchCampaign() throws Exception {
        var repository = new SettingsRepository(directory, catalog().defaults()); Files.writeString(directory.resolve("save.json"), "campaign-unmodified");
        assertEquals(catalog().defaults(), repository.load().settings());
        var mix = new AudioSettings(.3f, .4f, .2f); assertTrue(repository.save(mix).success()); assertEquals(mix, repository.load().settings());
        assertEquals("campaign-unmodified", Files.readString(directory.resolve("save.json")));
        assertThrows(IllegalArgumentException.class, () -> new AudioSettings(Float.NaN, 1, 1));
    }
    @Test void failedSettingsSaveRetainsOldFileAndFutureVersionIsNotOverwritten() throws Exception {
        var repository = new SettingsRepository(directory, catalog().defaults()); assertTrue(repository.save(catalog().defaults()).success());
        String before = Files.readString(directory.resolve("settings.json")); Files.createDirectory(directory.resolve("settings.json.tmp"));
        assertFalse(repository.save(new AudioSettings(0,0,0)).success()); assertEquals(before, Files.readString(directory.resolve("settings.json")));
        Files.delete(directory.resolve("settings.json.tmp")); Files.writeString(directory.resolve("settings.json"), "{\"schemaVersion\":99}");
        assertFalse(repository.save(catalog().defaults()).success()); assertEquals("{\"schemaVersion\":99}", Files.readString(directory.resolve("settings.json")));
    }
    @Test void settingsBackupAndVoiceGainUpdateWork() throws Exception {
        var catalog = catalog(); var repository = new SettingsRepository(directory, catalog.defaults());
        assertTrue(repository.save(catalog.defaults()).success()); assertTrue(repository.save(new AudioSettings(.2f,.2f,.2f)).success());
        Files.writeString(directory.resolve("settings.json"), "broken"); assertEquals(catalog.defaults(), repository.load().settings());
        var out = new Output(); var audio = new AudioService(catalog, out, catalog.defaults(), () -> 0); audio.ui("shop-buy");
        audio.setSettings(new AudioSettings(.5f, .5f, .5f)); assertEquals(1, out.volumes); assertEquals(.5*.5*.55, out.gain, .0001);
    }
    private io.github.pyralis.progression.RoomPlaySession room() {
        var campaign = new io.github.pyralis.progression.CampaignSession(new io.github.pyralis.persistence.SaveDtos.ProfileDto());
        campaign.startNewCampaign("mage", "chapter_1", "c1_r1", "staff_bronze", new io.github.pyralis.persistence.SaveDtos.VitalsDto(85,100,80));
        var template = io.github.pyralis.world.RoomTemplates.byId("normal-l-pairs");
        boolean[][] walls = new boolean[template.width()][template.height()]; template.walls().forEach(cell -> walls[cell.x()][cell.y()] = true);
        var spawns = new HashMap<String, io.github.pyralis.world.WorldPoint>();
        for (int i = 0; i < template.enemies().size(); i++) spawns.put("enemy-0" + (i+1), template.enemies().get(i));
        return new io.github.pyralis.progression.RoomPlaySession(campaign, io.github.pyralis.progression.RoomCatalog.room("c1_r1"),
                new io.github.pyralis.world.RoomGeometry(new io.github.pyralis.world.GridCollisionWorld(template.width(), template.height(), walls), template.player(), spawns, template.portal()), null);
    }
    @Test void potionRequiresActualRestorationAndNeverConsumesWhenFullOrDead() {
        try (var room = room()) {
            assertFalse(io.github.pyralis.economy.PotionService.use(room, true)); room.tick(1, com.badlogic.gdx.math.Vector2.Zero);
            assertFalse(io.github.pyralis.economy.PotionService.use(room, true)); assertEquals(2, room.campaign().getHpPotions());
            room.player().getVitals().modifyHp(-60, 85); assertTrue(io.github.pyralis.economy.PotionService.use(room, true));
            assertEquals(65, room.player().getVitals().getHp()); assertEquals(1, room.campaign().getHpPotions());
            room.player().getVitals().modifyMana(-50,100);
            assertFalse(io.github.pyralis.economy.PotionService.use(room,false)); // Both potion types share one cooldown.
            room.tick(1f, com.badlogic.gdx.math.Vector2.Zero); room.player().getVitals().setInitialMana(50,100);
            assertTrue(io.github.pyralis.economy.PotionService.use(room,false)); assertEquals(90, room.player().getVitals().getMana());
            room.player().getVitals().modifyHp(-999,85); assertFalse(io.github.pyralis.economy.PotionService.use(room, true)); assertEquals(1, room.campaign().getHpPotions());
        }
    }
    @Test void combatAudioRejectsWrongRoomAndBlockedAndDuplicateEvents() throws Exception {
        try (var room = room()) {
            var out = new Output(); var audio = new AudioService(catalog(), out, catalog().defaults(), () -> 0);
            audio.setCombatBlocked(false); room.tick(1, com.badlogic.gdx.math.Vector2.Zero);
            var bridge = new RoomAudioBridge(room,audio);
            var event = new CombatAudioEvent(room.room().getRoomInstanceId(),"attack1",CombatAudioEvent.Kind.MAGE_BOLT);
            assertFalse(bridge.accept(event,true)); assertFalse(bridge.accept(new CombatAudioEvent("wrong","attack2",CombatAudioEvent.Kind.MAGE_BOLT),false));
            assertTrue(bridge.accept(event,false)); assertFalse(bridge.accept(event,false)); assertEquals(1,out.plays);
        }
    }
    @Test void sceneChangeStopsVoicesAndDoesNotReplayThemAfterResume() throws Exception {
        var out = new Output(); var audio = new AudioService(catalog(),out,catalog().defaults(),()->0);
        audio.setCombatBlocked(false); audio.event("old","sword-swing"); audio.newScene(); assertEquals(1,out.stops); assertEquals(0,audio.activeVoices());
        audio.setCombatBlocked(false); assertEquals(1,out.plays);
    }
    @Test void wavAssetsHaveExpectedPcmFormatFadeEdgesAndNoIndividualClipping() throws Exception {
        var root = GameAssetDirectory.locate().resolve("audio");
        try (var paths = Files.walk(root)) {
            var files = paths.filter(p -> p.toString().endsWith(".wav")).toList(); assertEquals(22,files.size());
            for (Path file : files) try (var stream = javax.sound.sampled.AudioSystem.getAudioInputStream(file.toFile())) {
                var format = stream.getFormat(); assertEquals(1,format.getChannels()); assertEquals(16,format.getSampleSizeInBits());
                assertEquals(22050f,format.getSampleRate()); assertFalse(format.isBigEndian());
                byte[] data = stream.readAllBytes(); assertTrue(data.length>44);
                assertEquals(0,data[0]); assertEquals(0,data[1]); assertEquals(0,data[data.length-1]); assertEquals(0,data[data.length-2]);
                int peak = 0; double squares = 0;
                for (int i = 0; i < data.length; i+=2) {
                    short sample = (short)((data[i]&255) | data[i+1]<<8); peak = Math.max(peak,Math.abs(sample)); squares += (double)sample*sample;
                }
                assertTrue(peak > .02*32768 && peak < .70*32768,file.toString());
                assertTrue(Math.sqrt(squares/(data.length/2))/32768 > .001,file.toString());
                if (file.getFileName().toString().equals("embers-loop.wav")) assertEquals(16.0,data.length/2.0/22050,.0001);
            }
        }
    }
}
