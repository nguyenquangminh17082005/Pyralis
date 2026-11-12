package io.github.pyralis.audio;

import com.badlogic.gdx.utils.JsonReader;
import java.nio.file.*;
import java.nio.channels.FileChannel;
import java.io.IOException;

/** Settings are independent of campaign saves; preview never writes until the user presses Save. */
public final class SettingsRepository {
    public record Loaded(AudioSettings settings, String message) {}
    public record Saved(boolean success, String message) {}
    private final Path directory;
    private final AudioSettings defaults;
    public SettingsRepository(Path directory, AudioSettings defaults) { this.directory = directory; this.defaults = defaults; }
    private AudioSettings read(Path file) throws IOException {
        var root = new JsonReader().parse(Files.readString(file));
        if (root.getInt("schemaVersion") != 1) throw new FutureVersion();
        return new AudioSettings(root.getFloat("master"), root.getFloat("sfx"), root.getFloat("music"));
    }
    public Loaded load() {
        Path main = directory.resolve("settings.json"), backup = directory.resolve("settings.json.bak");
        if (!Files.exists(main) && !Files.exists(backup)) return new Loaded(defaults, "");
        try { return new Loaded(read(main), ""); }
        catch (FutureVersion error) { return new Loaded(defaults, "Thiết lập thuộc phiên bản khác; file được giữ nguyên."); }
        catch (Exception error) {
            try { return new Loaded(read(backup), "Đã đọc bản sao thiết lập."); }
            catch (Exception ignored) { return new Loaded(defaults, "Không đọc được thiết lập cũ. Đang dùng âm lượng mặc định."); }
        }
    }
    public Saved save(AudioSettings settings) {
        Path main = directory.resolve("settings.json"), temporary = directory.resolve("settings.json.tmp");
        try {
            if (Files.exists(main)) {
                try { read(main); } catch (FutureVersion future) { return new Saved(false, "Không ghi đè thiết lập của phiên bản khác."); } catch (Exception ignored) { }
            }
            Files.createDirectories(directory);
            String data = String.format(java.util.Locale.ROOT, "{\"schemaVersion\":1,\"master\":%.4f,\"sfx\":%.4f,\"music\":%.4f}\n", settings.master(), settings.sfx(), settings.music());
            Files.writeString(temporary, data);
            try (var channel = FileChannel.open(temporary, StandardOpenOption.WRITE)) { channel.force(true); }
            read(temporary);
            boolean valid = false;
            if (Files.exists(main)) { try { read(main); valid = true; } catch (Exception ignored) { } }
            if (valid) Files.copy(main, directory.resolve("settings.json.bak"), StandardCopyOption.REPLACE_EXISTING);
            Files.move(temporary, main, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            return new Saved(true, "Đã lưu thiết lập.");
        } catch (Exception error) { return new Saved(false, "Chưa lưu được thiết lập. File cũ được giữ nguyên; bạn có thể thử lại."); }
    }
    private static final class FutureVersion extends IllegalArgumentException {}
}
