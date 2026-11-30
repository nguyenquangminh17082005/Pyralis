package io.github.pyralis.persistence;

import com.badlogic.gdx.utils.Json;
import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import com.badlogic.gdx.utils.JsonWriter;
import io.github.pyralis.persistence.SaveDtos.CheckpointDto;
import io.github.pyralis.persistence.SaveDtos.ProfileDto;
import io.github.pyralis.persistence.SaveDtos.RanksDto;
import io.github.pyralis.persistence.SaveDtos.SaveFileDto;
import io.github.pyralis.persistence.SaveDtos.SeenStoriesDto;

import java.io.IOException;
import java.nio.channels.FileChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class SaveRepository {
    private static final String MAIN_FILE = "save.json";
    private static final String TEMP_FILE = "save.json.tmp";
    private static final String BACKUP_FILE = "save.json.bak";

    private final Path saveDir;
    private final Json json;

    public SaveRepository() {
        this(resolveDefaultSaveDir());
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    public SaveRepository(Path customSaveDir) {
        this.saveDir = customSaveDir;
        this.json = new Json() {
            @Override
            protected Object newInstance(Class type) {
                if (type == Map.class) {
                    return new LinkedHashMap<>();
                }
                if (type == Set.class) {
                    return new LinkedHashSet<>();
                }
                return super.newInstance(type);
            }
        };
        this.json.setOutputType(JsonWriter.OutputType.json);
        this.json.setUsePrototypes(false);
        this.json.setElementType(ProfileDto.class, "upgrades", RanksDto.class);
        this.json.setElementType(ProfileDto.class, "unlockedStoryIds", String.class);
        this.json.setElementType(SeenStoriesDto.class, "fighter", String.class);
        this.json.setElementType(SeenStoriesDto.class, "mage", String.class);
        this.json.setElementType(CheckpointDto.class, "clearedNormalRoomIds", String.class);
        this.json.setElementType(CheckpointDto.class, "shopStock", Integer.class);
        this.json.setSerializer(Set.class, new Json.Serializer<Set>() {
            @Override
            public void write(Json json, Set object, Class knownType) {
                json.writeArrayStart();
                if (object != null) {
                    for (Object item : object) {
                        json.writeValue(item);
                    }
                }
                json.writeArrayEnd();
            }

            @Override
            public Set read(Json json, JsonValue jsonData, Class type) {
                if (jsonData == null || jsonData.isNull()) {
                    return null;
                }
                Set<Object> result = new LinkedHashSet<>();
                JsonValue items = (jsonData.isObject() && jsonData.has("items")) ? jsonData.get("items") : jsonData;
                if (items != null) {
                    for (JsonValue child = items.child; child != null; child = child.next) {
                        result.add(json.readValue(String.class, child));
                    }
                }
                return result;
            }
        });
    }

    public static Path resolveDefaultSaveDir() {
        String localAppData = System.getenv("LOCALAPPDATA");
        if (localAppData != null && !localAppData.isBlank()) {
            return Paths.get(localAppData, "Pyralis");
        }
        return Paths.get(System.getProperty("user.home"), ".pyralis");
    }

    public synchronized SaveResult saveCheckpoint(ProfileDto profile, CheckpointDto checkpoint) {
        SaveFileDto payload = new SaveFileDto(profile, checkpoint);
        return writeSaveAtomic(payload);
    }

    public synchronized SaveResult saveProfileOnly(ProfileDto updatedProfile) {
        LoadResult current = load();
        if (current.data() == null) {
            return new SaveResult(false, "LOAD_FAILED", current.messageVi());
        }
        CheckpointDto existingCheckpoint = current.data().checkpoint;
        SaveFileDto payload = new SaveFileDto(updatedProfile, existingCheckpoint);
        return writeSaveAtomic(payload);
    }

    private SaveResult writeSaveAtomic(SaveFileDto payload) {
        Path tempPath = saveDir.resolve(TEMP_FILE);
        try {
            validateDto(payload);
            Files.createDirectories(saveDir);

            Path mainPath = saveDir.resolve(MAIN_FILE);
            Path backupPath = saveDir.resolve(BACKUP_FILE);

            String serialized = json.prettyPrint(payload);
            Files.writeString(tempPath, serialized, StandardCharsets.UTF_8);
            try (FileChannel channel = FileChannel.open(tempPath, StandardOpenOption.WRITE)) {
                channel.force(true);
            }

            SaveFileDto verified = readAndValidateFile(tempPath);
            if (verified == null) {
                if (Files.isRegularFile(tempPath)) {
                    Files.deleteIfExists(tempPath);
                }
                return new SaveResult(false, "VERIFY_FAILED", "Không thể xác thực file lưu tạm.");
            }

            if (Files.exists(mainPath)) {
                boolean mainValid;
                try {
                    readAndValidateFile(mainPath);
                    mainValid = true;
                } catch (Exception ignored) {
                    mainValid = false;
                }
                if (mainValid) {
                    Files.copy(mainPath, backupPath, StandardCopyOption.REPLACE_EXISTING);
                }
            }

            try {
                Files.move(tempPath, mainPath, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException unsupported) {
                if (Files.isRegularFile(tempPath)) {
                    Files.deleteIfExists(tempPath);
                }
                return new SaveResult(
                    false,
                    "ATOMIC_UNSUPPORTED",
                    "Ổ lưu không hỗ trợ thay file nguyên tử. File cũ được giữ nguyên."
                );
            }

            return new SaveResult(true, "OK", "Đã lưu tiến trình thành công.");
        } catch (Exception e) {
            try {
                if (Files.isRegularFile(tempPath)) {
                    Files.deleteIfExists(tempPath);
                }
            } catch (IOException ignored) {
            }
            return new SaveResult(
                false,
                "IO_ERROR",
                "Không thể lưu. Dữ liệu cũ được giữ nguyên. Vui lòng thử lại."
            );
        }
    }

    public synchronized LoadResult load() {
        Path mainPath = saveDir.resolve(MAIN_FILE);
        Path backupPath = saveDir.resolve(BACKUP_FILE);

        if (!Files.exists(mainPath) && !Files.exists(backupPath)) {
            return new LoadResult(
                LoadStatus.NEW_PROFILE_CREATED,
                new SaveFileDto(new ProfileDto(), null),
                "Tạo hồ sơ mới."
            );
        }

        try {
            SaveFileDto data = readAndValidateFile(mainPath);
            return new LoadResult(LoadStatus.LOADED_MAIN, data, "Tải dữ liệu thành công.");
        } catch (UnsupportedVersionException versionError) {
            return new LoadResult(
                LoadStatus.CORRUPTED_UNRECOVERABLE,
                null,
                "File lưu từ phiên bản game khác. Dữ liệu được giữ nguyên."
            );
        } catch (Exception mainError) {
            if (Files.exists(backupPath)) {
                try {
                    SaveFileDto backupData = readAndValidateFile(backupPath);
                    return new LoadResult(
                        LoadStatus.RECOVERED_FROM_BACKUP,
                        backupData,
                        "File lưu chính gặp sự cố, đã khôi phục từ bản sao lưu (.bak)."
                    );
                } catch (Exception backupError) {
                    return new LoadResult(
                        LoadStatus.CORRUPTED_UNRECOVERABLE,
                        null,
                        "Cả file lưu chính và bản sao lưu đều bị hỏng hoặc khác phiên bản."
                    );
                }
            }
            return new LoadResult(
                LoadStatus.CORRUPTED_UNRECOVERABLE,
                null,
                "File lưu bị hỏng hoặc không tương thích: " + mainError.getMessage()
            );
        }
    }

    private SaveFileDto readAndValidateFile(Path path) throws IOException {
        String content = Files.readString(path, StandardCharsets.UTF_8);
        if (content == null || content.isBlank()) {
            throw new IllegalArgumentException("Empty save file.");
        }

        JsonValue root = new JsonReader().parse(content);
        int rawVersion = root.getInt("schemaVersion", 1);
        if (rawVersion < 1 || rawVersion > SaveDtos.CURRENT_SCHEMA_VERSION) {
            throw new UnsupportedVersionException();
        }

        if (rawVersion >= 2) {
            JsonValue profileNode = root.get("profile");
            if (profileNode == null || !profileNode.has("soulBalance") || !profileNode.has("upgrades")) {
                throw new IllegalArgumentException("Incomplete schema 2 profile");
            }
            JsonValue upgradesNode = profileNode.get("upgrades");
            for (String cls : List.of("fighter", "mage")) {
                JsonValue rankNode = upgradesNode.get(cls);
                if (rankNode == null || !rankNode.has("hp") || !rankNode.has("power")
                    || !rankNode.has("mana") || !rankNode.has("skillDamage")) {
                    throw new IllegalArgumentException("Incomplete schema 2 ranks");
                }
            }
            if (rawVersion >= 3) {
                JsonValue seenNode = profileNode.get("seenStoriesByClass");
                if (seenNode == null || !seenNode.has("fighter") || !seenNode.has("mage")) {
                    throw new IllegalArgumentException("Incomplete schema 3 seenStoriesByClass");
                }
            }
        }

        SaveFileDto dto = json.fromJson(SaveFileDto.class, content);
        dto.schemaVersion = rawVersion;
        SaveValidation.migrate(dto);
        validateDto(dto);
        return dto;
    }

    private void validateDto(SaveFileDto dto) {
        SaveValidation.validate(dto);
    }

    private static final class UnsupportedVersionException extends RuntimeException {}

    public enum LoadStatus {
        LOADED_MAIN,
        NEW_PROFILE_CREATED,
        RECOVERED_FROM_BACKUP,
        CORRUPTED_UNRECOVERABLE
    }

    public record SaveResult(boolean success, String code, String messageVi) {}
    public record LoadResult(LoadStatus status, SaveFileDto data, String messageVi) {}
}
