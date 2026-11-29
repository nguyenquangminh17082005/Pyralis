package io.github.pyralis.persistence;

import io.github.pyralis.economy.EconomyCatalog.Track;
import io.github.pyralis.persistence.SaveDtos.ProfileDto;
import io.github.pyralis.persistence.SaveDtos.RanksDto;
import io.github.pyralis.persistence.SaveRepository.SaveResult;

import java.nio.file.Path;
import java.util.Objects;

/**
 * D3.2: Chuan bi ho so thu nghiem doc lap (rank 0 vs da nang cap) cho playtest Phase 3,
 * chan ghi de len thu muc save mac dinh cua nhom.
 */
public final class ProfileSandboxFactory {
    private ProfileSandboxFactory() {}

    public static SaveRepository createRankZeroSandbox(Path isolatedDir, int initialSouls) {
        SaveRepository repo = new SaveRepository(requireIsolatedDir(isolatedDir));
        ProfileDto profile = new ProfileDto();
        profile.soulBalance = Math.max(0, initialSouls);
        SaveResult result = repo.saveCheckpoint(profile, null);
        if (!result.success()) {
            throw new IllegalStateException("Cannot create rank-0 sandbox: " + result.messageVi());
        }
        return repo;
    }

    public static SaveRepository createUpgradedSandbox(
        Path isolatedDir,
        int remainingSouls,
        String upgradedCharacterId,
        int hpRank,
        int powerRank,
        int manaRank,
        int skillDamageRank
    ) {
        SaveRepository repo = new SaveRepository(requireIsolatedDir(isolatedDir));
        ProfileDto profile = new ProfileDto();
        profile.soulBalance = Math.max(0, remainingSouls);

        RanksDto targetRanks = profile.upgrades.get(Objects.requireNonNull(upgradedCharacterId));
        if (targetRanks == null) {
            throw new IllegalArgumentException("Unknown characterId: " + upgradedCharacterId);
        }
        applyRank(targetRanks, Track.HP, hpRank);
        applyRank(targetRanks, Track.POWER, powerRank);
        applyRank(targetRanks, Track.MANA, manaRank);
        applyRank(targetRanks, Track.SKILL_DAMAGE, skillDamageRank);

        SaveResult result = repo.saveCheckpoint(profile, null);
        if (!result.success()) {
            throw new IllegalStateException("Cannot create upgraded sandbox: " + result.messageVi());
        }
        return repo;
    }

    private static void applyRank(RanksDto ranks, Track track, int targetRank) {
        int clamped = Math.max(0, Math.min(3, targetRank));
        for (int i = 0; i < clamped; i++) {
            ranks.increment(track);
        }
    }

    private static Path requireIsolatedDir(Path isolatedDir) {
        Path normalized = Objects.requireNonNull(isolatedDir, "isolatedDir cannot be null")
            .toAbsolutePath().normalize();
        Path defaultSaveDir = SaveRepository.resolveDefaultSaveDir().toAbsolutePath().normalize();
        if (normalized.equals(defaultSaveDir)) {
            throw new IllegalArgumentException("Sandbox directory must be separate from default save directory.");
        }
        return normalized;
    }
}
