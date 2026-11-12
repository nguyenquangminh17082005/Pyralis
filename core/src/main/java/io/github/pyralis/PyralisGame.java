package io.github.pyralis;

import com.badlogic.gdx.Game;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Screen;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.scenes.scene2d.ui.Skin;
import io.github.pyralis.assets.GameAssetDirectory;
import io.github.pyralis.model.PlayableCharacterFactory;
import io.github.pyralis.persistence.SaveDtos.CheckpointDto;
import io.github.pyralis.persistence.SaveDtos.ProfileDto;
import io.github.pyralis.persistence.SaveDtos.SaveFileDto;
import io.github.pyralis.persistence.SaveDtos.VitalsDto;
import io.github.pyralis.persistence.SaveRepository;
import io.github.pyralis.presentation.CharacterSelectScreen;
import io.github.pyralis.presentation.ClassStatsScreen;
import io.github.pyralis.presentation.GameScreen;
import io.github.pyralis.presentation.MainMenuScreen;
import io.github.pyralis.progression.CampaignSession;
import java.nio.file.Path;

/** Owns app-wide UI resources and coordinates menu-to-campaign transitions. */
public final class PyralisGame extends Game {
    private static final String FIRST_CHAPTER_ID = "chapter_1";
    private static final String FIRST_ROOM_ID = "c1_r1";

    private io.github.pyralis.audio.AudioService audio;
    private io.github.pyralis.audio.SettingsRepository settings;
    private Skin skin;
    private SaveRepository saveRepository;
    private Path assetsDirectory;

    @Override
    public void create() {
        assetsDirectory = GameAssetDirectory.locate();
        skin = new Skin(asset("ui/pyralis-ui.json"));
        Texture soul = new Texture(asset("ui/icons/soul.png"));
        soul.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
        skin.add("soul-texture", soul);
        skin.add("icon-soul", new TextureRegion(soul));
        String saveDirectory = System.getProperty("pyralis.saveDir");
        saveRepository = saveDirectory == null ? new SaveRepository()
                : new SaveRepository(Path.of(saveDirectory));
        var catalog = new io.github.pyralis.audio.AudioCatalog(asset("data/audio.json").readString("UTF-8"));
        Path settingsDirectory = saveDirectory == null ? SaveRepository.resolveDefaultSaveDir() : Path.of(saveDirectory);
        settings = new io.github.pyralis.audio.SettingsRepository(settingsDirectory, catalog.defaults());
        var loadedSettings = settings.load();
        audio = new io.github.pyralis.audio.AudioService(catalog,
                new io.github.pyralis.audio.LibGdxAudioOutput(assetsDirectory, catalog), loadedSettings.settings(), () -> System.nanoTime() / 1_000_000_000.0);
        showMainMenu(loadedSettings.message());
    }

    public io.github.pyralis.audio.AudioService audio() { return audio; }
    public io.github.pyralis.audio.SettingsRepository settings() { return settings; }
    public void showSettings() { navigate(new io.github.pyralis.presentation.SettingsScreen(this)); }
    public void showCredits() { navigate(new io.github.pyralis.presentation.CreditsScreen(this)); }
    @Override public void render() { if (audio != null) audio.update(); super.render(); }
    @Override public void pause() { if (audio != null) audio.focus(false); super.pause(); }
    @Override public void resume() { super.resume(); if (audio != null) audio.focus(true); }

    public SaveRepository saves() { return saveRepository; }

    public Skin skin() {
        return skin;
    }

    public FileHandle asset(String relativePath) {
        Path resolved = assetsDirectory.resolve(relativePath).normalize();
        if (!resolved.startsWith(assetsDirectory)) {
            throw new IllegalArgumentException("Asset path must stay inside assets.");
        }
        return Gdx.files.absolute(resolved.toString());
    }

    public void showMainMenu(String message) {
        navigate(new MainMenuScreen(this, message));
    }

    public void showCharacterSelect(String message) {
        navigate(new CharacterSelectScreen(this, message));
    }

    public void showJournal() { navigate(new io.github.pyralis.presentation.JournalScreen(this)); }

    public void showClassStats(String characterId) {
        navigate(new ClassStatsScreen(this, characterId));
    }

    public boolean canContinue() {
        SaveFileDto save = loadSaveData();
        return save != null && save.checkpoint != null;
    }

    public String continueLabel() {
        SaveFileDto save = loadSaveData();
        if (save == null || save.checkpoint == null || save.checkpoint.chapterId == null) {
            return "Tiếp tục";
        }
        return "Tiếp tục từ đầu chương " + save.checkpoint.chapterId.replace("chapter_", "");
    }

    public SaveFileDto loadSaveData() {
        SaveRepository.LoadResult result = saveRepository.load();
        return result.data();
    }

    public void startNewCampaign(String characterId) {
        SaveRepository.LoadResult loaded = saveRepository.load();
        if (loaded.data() == null) {
            showCharacterSelect(loaded.messageVi());
            return;
        }

        ProfileDto profile = loaded.data().profile != null ? loaded.data().profile : new ProfileDto();
        CampaignSession campaign = new CampaignSession(profile);
        var baseStats = io.github.pyralis.economy.MetaStats.stats(characterId, profile);
        CheckpointDto checkpoint = campaign.startNewCampaign(
                characterId,
                FIRST_CHAPTER_ID,
                FIRST_ROOM_ID,
                "mage".equalsIgnoreCase(characterId) ? "staff_bronze" : "sword_bronze",
                new VitalsDto(baseStats.getMaxHp(), baseStats.getMaxMana(), baseStats.getMaxSta()));
        GameScreen nextScreen;
        try {
            nextScreen = new GameScreen(this, campaign);
        } catch (RuntimeException error) {
            Gdx.app.error("Campaign", "Cannot prepare the new campaign room", error);
            showCharacterSelect("Không thể mở phòng. Tiến trình đã lưu được giữ lại.");
            return;
        }
        SaveRepository.SaveResult saved = saveRepository.saveCheckpoint(
                campaign.getProfileSnapshot(), checkpoint);
        if (!saved.success()) {
            nextScreen.dispose();
            showCharacterSelect(saved.messageVi());
            return;
        }
        navigate(nextScreen);
    }

    public void continueCampaign() {
        SaveRepository.LoadResult loaded = saveRepository.load();
        if (loaded.data() == null || loaded.data().checkpoint == null) {
            showMainMenu(loaded.messageVi());
            return;
        }

        try {
            CampaignSession campaign = new CampaignSession(loaded.data().profile);
            campaign.restoreFromCheckpoint(loaded.data().checkpoint);
            navigate(new GameScreen(this, campaign));
        } catch (RuntimeException error) {
            Gdx.app.error("Campaign", "Cannot continue the saved campaign", error);
            showMainMenu("Không thể mở chiến dịch đã lưu. Vui lòng kiểm tra dữ liệu game.");
        }
    }

    public void openRoom(CampaignSession campaign, VitalsDto entryVitals) { openRoom(campaign, entryVitals, null); }
    public void openRoom(CampaignSession campaign, VitalsDto entryVitals, io.github.pyralis.combat.CombatCarryover entryCombat) {
        try { navigate(new GameScreen(this, campaign, entryVitals, entryCombat)); }
        catch (RuntimeException error) {
            Gdx.app.error("Campaign", "Cannot open the destination room", error);
            showMainMenu("Không thể mở phòng kế. Bạn có thể tiếp tục từ checkpoint.");
        }
    }

    public void retryChapter(CampaignSession campaign) {
        campaign.retryChapter();
        openRoom(campaign, null);
    }

    public void navigate(Screen nextScreen) {
        // Finish the current Stage event/draw before disposing its resources.
        Gdx.app.postRunnable(() -> {
            Screen previous = getScreen();
            audio.newScene();
            setScreen(nextScreen);
            if (previous != null) previous.dispose();
        });
    }

    @Override
    public void dispose() {
        Screen previous = getScreen();
        setScreen(null);
        if (previous != null) previous.dispose();
        if (audio != null) audio.close();
        if (skin != null) {
            skin.dispose();
            skin = null;
        }
    }
}
