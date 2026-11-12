package io.github.pyralis.economy;

import io.github.pyralis.model.Stats;
import io.github.pyralis.model.PlayableCharacterFactory;
import io.github.pyralis.persistence.SaveDtos.ProfileDto;
import io.github.pyralis.persistence.SaveDtos.VitalsDto;
import static io.github.pyralis.economy.EconomyCatalog.Track.*;

/** Applies permanent bonuses once to fresh base stats, before Equipment. */
public final class MetaStats {
    private MetaStats() {}
    public static Stats stats(String character, ProfileDto profile) {
        Stats stats = PlayableCharacterFactory.baseStats(character);
        var ranks = profile.upgrades.get(character); var catalog = EconomyData.catalog();
        stats.setMaxHp(stats.getMaxHp() + Math.round(catalog.bonus(HP) * ranks.hp));
        stats.setMaxMana(stats.getMaxMana() + Math.round(catalog.bonus(MANA) * ranks.mana));
        stats.setBaseAttack(stats.getBaseAttack() + Math.round(catalog.bonus(POWER) * ranks.power));
        return stats;
    }
    public static VitalsDto fullVitals(String character, ProfileDto profile) {
        Stats stats = stats(character, profile);
        return new VitalsDto(stats.getMaxHp(), stats.getMaxMana(), stats.getMaxSta());
    }
    public static float skillMultiplier(String character, ProfileDto profile) {
        return 1f + EconomyData.catalog().bonus(SKILL_DAMAGE) * profile.upgrades.get(character).skillDamage;
    }
}
