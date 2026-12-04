package io.github.pyralis.presentation;

import io.github.pyralis.controller.*;
import io.github.pyralis.combat.DamageType;
import io.github.pyralis.world.HazardZone;
import io.github.pyralis.assets.GameAssetDirectory;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class SpikeTrapAnimationTest {
    private HazardStateView view(HazardStateView.Phase phase, float duration, float elapsed) {
        return new HazardStateView("spike", new HazardZone("spike",15,10,4,4), phase,1,900001,
                duration-elapsed,duration,elapsed/duration,0,14,DamageType.MAGICAL);
    }
    @Test void damageStartsWithVisibleTipThenRaisesAndRetractsBeforeMovement() {
        assertEquals(0, SpikeTrapAnimation.frame(view(HazardStateView.Phase.WAITING,1.8f,.5f)));
        assertEquals(0, SpikeTrapAnimation.frame(view(HazardStateView.Phase.WARNING,.9f,.89f)));
        assertEquals(1, SpikeTrapAnimation.frame(view(HazardStateView.Phase.ACTIVE,.45f,0)));
        assertEquals(2, SpikeTrapAnimation.frame(view(HazardStateView.Phase.ACTIVE,.45f,.06f)));
        assertEquals(3, SpikeTrapAnimation.frame(view(HazardStateView.Phase.ACTIVE,.45f,.11f)));
        assertEquals(3, SpikeTrapAnimation.frame(view(HazardStateView.Phase.ACTIVE,.45f,.44f)));
        assertEquals(2, SpikeTrapAnimation.frame(view(HazardStateView.Phase.RECOVERING,1.15f,0)));
        assertEquals(1, SpikeTrapAnimation.frame(view(HazardStateView.Phase.RECOVERING,1.15f,.06f)));
        assertEquals(0, SpikeTrapAnimation.frame(view(HazardStateView.Phase.RECOVERING,1.15f,.11f)));
        assertEquals(0, SpikeTrapAnimation.frame(view(HazardStateView.Phase.RECOVERING,1.15f,.15f)));
    }
    @Test void pausedControllerKeepsIdenticalAnimationFrame() {
        var c = new HazardCycleController(java.util.List.of(new HazardZone("spike",15,10,4,4)),
                HazardCycleConfig.chapter2Default(),1);
        c.update(2.76f,HazardTriggerSink.NOOP);
        var before = c.views().getFirst();
        int frame = SpikeTrapAnimation.frame(before);
        assertEquals(2,frame);
        c.setPaused(true); c.update(10,HazardTriggerSink.NOOP);
        assertEquals(before,c.views().getFirst());
        assertEquals(frame,SpikeTrapAnimation.frame(c.views().getFirst()));
    }
    @Test void packagedSheetHasFourDistinctTransparentPaddedFramesAndVisibleTip() throws Exception {
        var image = ImageIO.read(GameAssetDirectory.locate().resolve("sprites/hazards/spike-trap.png").toFile());
        assertEquals(128,image.getWidth()); assertEquals(32,image.getHeight());
        assertTrue(image.getColorModel().hasAlpha());
        for(int f=0;f<4;f++) {
            for(int p=0;p<32;p++) {
                assertEquals(0,image.getRGB(f*32+p,0)>>>24);
                assertEquals(0,image.getRGB(f*32+p,31)>>>24);
                assertEquals(0,image.getRGB(f*32, p)>>>24);
                assertEquals(0,image.getRGB(f*32+31,p)>>>24);
            }
            if(f>0) {
                int differences=0;
                for(int y=0;y<32;y++)for(int x=0;x<32;x++)
                    if(image.getRGB(f*32+x,y)!=image.getRGB((f-1)*32+x,y))differences++;
                assertTrue(differences>5);
            }
        }
    }
}
