package io.github.pyralis.economy;

import io.github.pyralis.progression.*;

/** Consumes one potion only if the living player can actually restore that resource. */
public final class PotionService {
    private PotionService() {}
    public static boolean use(RoomPlaySession session, boolean hp) {
        var state = session.room().getState();
        if (state != RoomState.ACTIVE || !session.combat().canUsePotion()) return false;
        var player = session.player(); var vitals = player.getVitals(); var stats = player.getBaseStats();
        if (vitals.isDead() || (hp ? vitals.getHp() >= stats.getMaxHp() : vitals.getMana() >= stats.getMaxMana())) return false;
        if (!session.campaign().tryConsumePotion(hp)) return false;
        int restore = EconomyData.catalog().potionRestore(hp);
        if (hp) vitals.modifyHp(restore, stats.getMaxHp()); else vitals.modifyMana(restore, stats.getMaxMana());
        session.combat().potionUsed();
        return true;
    }
}
