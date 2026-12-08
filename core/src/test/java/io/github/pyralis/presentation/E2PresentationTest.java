package io.github.pyralis.presentation;

import static org.junit.jupiter.api.Assertions.*;

import com.badlogic.gdx.Input;
import com.badlogic.gdx.InputMultiplexer;
import com.badlogic.gdx.utils.viewport.FitViewport;
import io.github.pyralis.combat.*;
import io.github.pyralis.input.LibGdxInputAdapter;
import io.github.pyralis.input.ViewportInputGate;
import io.github.pyralis.model.PlayableCharacterFactory;
import io.github.pyralis.persistence.SaveDtos.*;
import io.github.pyralis.progression.CampaignSession;
import io.github.pyralis.world.*;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;

class E2PresentationTest {
    @Test void pauseNeverAccumulatesTimeAndDeathFadeUsesPresentationTime() {
        FixedStepClock clock = new FixedStepClock(); AtomicInteger ticks = new AtomicInteger();
        clock.advance(FixedStepClock.STEP, false, ticks::incrementAndGet);
        clock.advance(10f, true, ticks::incrementAndGet);
        assertEquals(1, ticks.get());
        clock.advance(FixedStepClock.STEP, false, ticks::incrementAndGet); assertEquals(2, ticks.get());
        GameplayFlow flow = new GameplayFlow(); flow.show(GameplayFlow.Overlay.FAILURE);
        assertTrue(flow.blocksGameplay()); flow.advancePresentation(0.2f); assertEquals(0.5f, flow.grayscale(), 0.001f);
        flow.advancePresentation(0.2f); assertEquals(1f, flow.grayscale());
        flow.show(GameplayFlow.Overlay.NONE); assertTrue(flow.blocksGameplay());
    }
    @Test void stageGateBlocksModalKeysAndClicksOutsideLetterbox() {
        FitViewport viewport = new FitViewport(20, 11.25f); viewport.setScreenBounds(100, 50, 800, 450);
        AtomicBoolean modal = new AtomicBoolean(); LibGdxInputAdapter input = new LibGdxInputAdapter();
        var gate = new ViewportInputGate(viewport, modal::get, () -> 600);
        InputMultiplexer processors = new InputMultiplexer(gate, input);
        processors.touchDown(50, 300, 0, Input.Buttons.LEFT); assertTrue(input.captureFrame().primaryPresses().isEmpty());
        modal.set(true); processors.keyDown(Input.Keys.W); processors.touchDown(400, 300, 0, Input.Buttons.LEFT);
        assertEquals(0, input.captureFrame().moveY()); assertTrue(input.captureFrame().primaryPresses().isEmpty());
        modal.set(false); processors.touchDown(400, 300, 0, Input.Buttons.LEFT); assertEquals(1, input.captureFrame().primaryPresses().size());
        assertFalse(gate.contains(900, 300)); assertTrue(gate.contains(899, 300));
    }
    @Test void transitionClearsRemainderInsideTickWithoutCreatingTimeDebt() {
        FixedStepClock clock = new FixedStepClock(); AtomicInteger ticks = new AtomicInteger();
        clock.advance(FixedStepClock.STEP, false, () -> { ticks.incrementAndGet(); clock.clear(); });
        clock.advance(FixedStepClock.STEP, false, ticks::incrementAndGet);
        assertEquals(2, ticks.get());
    }
    @Test void previewUsesBRangeAndARaycastWithoutSpendingManaOrCasting() {
        CampaignSession campaign = new CampaignSession(new ProfileDto());
        campaign.startNewCampaign("mage", "chapter_1", "c1_r1", "staff_bronze", new VitalsDto(85, 100, 80));
        var mage = PlayableCharacterFactory.create(campaign, new WorldPoint(3.5f, 10.5f));
        boolean[][] walls = new boolean[32][20]; walls[6][10] = true;
        var preview = LegacySkillPreviewAdapter.read(new ProjectileSkill(mage), mage,
                new WorldPoint(15, 10.5f), 1f, new GridCollisionWorld(32, 20, walls));
        assertEquals(9f, preview.range()); assertEquals(0.18f, preview.radius());
        assertTrue(preview.blocked()); assertTrue(preview.end().x() < 6f);
        assertEquals(100, mage.getVitals().getMana());
        var cone = LegacySkillPreviewAdapter.read(new ConeSlashSkill(mage), mage,
                new WorldPoint(5, 12), 1f, new GridCollisionWorld(32, 20, walls));
        assertEquals(2.2f, cone.range()); assertEquals(90f, cone.coneDegrees());
    }
}
