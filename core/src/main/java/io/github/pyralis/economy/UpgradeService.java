package io.github.pyralis.economy;

import io.github.pyralis.persistence.SaveRepository;
import java.util.Objects;

/** Menu-only command: read latest profile and atomically persist wallet, rank and checkpoint vitals. */
public final class UpgradeService {
    private final SaveRepository repository;
    private final EconomyCatalog catalog;
    private final java.util.function.BooleanSupplier menuAllowed;
    public UpgradeService(SaveRepository repository, java.util.function.BooleanSupplier menuAllowed) {
        this.repository = repository; this.menuAllowed = Objects.requireNonNull(menuAllowed); catalog = EconomyData.catalog();
    }
    public SaveRepository.SaveResult purchase(String character, EconomyCatalog.Track track, int expectedRank) {
        EconomyCatalog.requireClass(character); Objects.requireNonNull(track);
        if (!menuAllowed.getAsBoolean()) return failure("MENU_ONLY", "Chỉ nâng cấp tại menu chính ngoài trận.");
        synchronized (repository) {
            var loaded = repository.load();
            if (loaded.data() == null) return new SaveRepository.SaveResult(false, "LOAD_FAILED", loaded.messageVi());
            var profile = loaded.data().profile.deepCopy();
            var ranks = profile.upgrades.get(character);
            int rank = ranks.rank(track);
            if (rank != expectedRank) return failure("STALE", "Bậc nâng đã thay đổi. Vui lòng xem lại.");
            if (rank >= 3) return failure("MAX_RANK", "Đã đạt bậc tối đa.");
            int price = catalog.price(track, rank);
            if (profile.soulBalance < price) return failure("NOT_ENOUGH_SOULS", "Không đủ Mảnh Hồn đã lưu.");
            profile.soulBalance -= price; ranks.increment(track);
            var checkpoint = loaded.data().checkpoint;
            if (checkpoint != null && character.equals(checkpoint.characterId)) {
                checkpoint = checkpoint.deepCopy();
                checkpoint.startVitals = MetaStats.fullVitals(character, profile);
            }
            return repository.saveCheckpoint(profile, checkpoint);
        }
    }
    private SaveRepository.SaveResult failure(String code, String message) { return new SaveRepository.SaveResult(false, code, message); }
}
