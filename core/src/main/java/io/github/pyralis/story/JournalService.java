package io.github.pyralis.story;

import io.github.pyralis.persistence.SaveRepository;
import java.util.*;

/** Read-only: browsing/replaying memories has no reward or save command. */
public final class JournalService {
    public record Entry(StoryCatalog.Story story, boolean unlocked) {}
    public record Snapshot(List<Entry> entries, String message) {}
    private final SaveRepository repository;
    private final StoryCatalog catalog;
    public JournalService(SaveRepository repository, StoryCatalog catalog) { this.repository = repository; this.catalog = catalog; }
    public Snapshot snapshot() {
        var loaded = repository.load();
        Set<String> unlocked = loaded.data() == null ? Set.of() : loaded.data().profile.unlockedStoryIds;
        var entries = catalog.all().stream().map(story -> new Entry(story, unlocked.contains(story.id()))).toList();
        return new Snapshot(entries, loaded.data() == null ? loaded.messageVi() : "");
    }
    public StoryCatalog.Story replay(String id) {
        return snapshot().entries().stream().filter(entry -> entry.story().id().equals(id) && entry.unlocked())
                .map(Entry::story).findFirst().orElseThrow(() -> new IllegalStateException("Ký ức chưa mở khóa."));
    }
}
