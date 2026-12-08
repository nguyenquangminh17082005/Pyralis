package io.github.pyralis.story;

import com.badlogic.gdx.utils.JsonReader;
import io.github.pyralis.assets.GameAssetDirectory;
import java.nio.file.Files;
import java.io.IOException;
import java.util.*;

/** Authored prose is data. IDs match the existing campaign/profile contract. */
public final class StoryCatalog {
    public record Story(String id, String chapterId, String bossId, String title, String text) {}
    private final Map<String, Story> stories = new LinkedHashMap<>();
    public StoryCatalog(String source) {
        var root = new JsonReader().parse(source);
        if (root.getInt("schemaVersion") != 1) throw new IllegalArgumentException("Unknown story schema");
        int index = 0;
        for (var row : root.get("stories")) {
            index++;
            List<String> paragraphs = new ArrayList<>();
            for (var paragraph : row.get("paragraphs")) {
                if (paragraph.asString().isBlank()) throw new IllegalArgumentException("Empty paragraph");
                paragraphs.add(paragraph.asString());
            }
            var story = new Story(row.getString("id"), row.getString("chapterId"), row.getString("bossId"),
                    row.getString("title"), String.join("\n\n", paragraphs));
            String boss = switch (index) { case 1 -> "warden"; case 2 -> "priest"; case 3 -> "old_king"; default -> ""; };
            if (!story.id().equals("memory_0" + index) || !story.chapterId().equals("chapter_" + index)
                    || !story.bossId().equals(boss) || story.title().isBlank() || story.text().isBlank())
                throw new IllegalArgumentException("Invalid story mapping: " + story.id());
            if (stories.putIfAbsent(story.id(), story) != null) throw new IllegalArgumentException("Duplicate story");
        }
        if (stories.size() != 3) throw new IllegalArgumentException("Exactly three campaign memories required");
    }
    public Story story(String id) {
        Story result = stories.get(id);
        if (result == null) throw new IllegalArgumentException("Unknown story: " + id);
        return result;
    }
    public List<Story> all() { return List.copyOf(stories.values()); }
    public static StoryCatalog load() {
        try { return new StoryCatalog(Files.readString(GameAssetDirectory.locate().resolve("data/stories.json"))); }
        catch (IOException error) { throw new IllegalStateException("Cannot load stories", error); }
    }
}
