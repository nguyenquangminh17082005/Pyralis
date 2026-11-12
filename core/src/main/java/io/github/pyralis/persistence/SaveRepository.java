package io.github.pyralis.persistence;

import com.badlogic.gdx.utils.Json;
import com.badlogic.gdx.utils.JsonWriter;
import io.github.pyralis.persistence.SaveDtos.CheckpointDto;
import io.github.pyralis.persistence.SaveDtos.ProfileDto;
import io.github.pyralis.persistence.SaveDtos.SaveFileDto;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;

public class SaveRepository {
    private static final String MAIN_FILE = "save.json";
    private static final String TEMP_FILE = "save.json.tmp";
    private static final String BACKUP_FILE = "save.json.bak";

    private final Path saveDir;
    private final Json json;

    public SaveRepository() {
        this(resolveDefaultSaveDir());
    }

    public SaveRepository(Path customSaveDir) {
        this.saveDir = customSaveDir;
        this.json = new Json();
        this.json.setOutputType(JsonWriter.OutputType.json);
        this.json.setUsePrototypes(false);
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
        if (current.data() == null) return new SaveResult(false, "LOAD_FAILED", current.messageVi());
        CheckpointDto existingCheckpoint = (current.data() != null) ? current.data().checkpoint : null;
        SaveFileDto payload = new SaveFileDto(updatedProfile, existingCheckpoint);
        return writeSaveAtomic(payload);
    }

    private SaveResult writeSaveAtomic(SaveFileDto payload) {
        try {
            validateDto(payload);
            Files.createDirectories(saveDir);

            Path mainPath = saveDir.resolve(MAIN_FILE);
            Path tempPath = saveDir.resolve(TEMP_FILE);
            Path backupPath = saveDir.resolve(BACKUP_FILE);

            String serialized = json.prettyPrint(payload);
            Files.writeString(tempPath, serialized, StandardCharsets.UTF_8);
            try (var channel = java.nio.channels.FileChannel.open(tempPath, java.nio.file.StandardOpenOption.WRITE)) { channel.force(true); }

            SaveFileDto verified = readAndValidateFile(tempPath);
            if (verified == null) {
                Files.deleteIfExists(tempPath);
                return new SaveResult(false, "VERIFY_FAILED", "Không thể xác thực file lưu tạm.");
            }

            if (Files.exists(mainPath)) {
                boolean validMain;
                try { readAndValidateFile(mainPath); validMain = true; }
                catch (Exception invalidMain) { validMain = false; }
                if (validMain) Files.copy(mainPath, backupPath, StandardCopyOption.REPLACE_EXISTING);
            }

            try {
                Files.move(tempPath, mainPath, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (java.nio.file.AtomicMoveNotSupportedException atomicUnsupported) {
                return new SaveResult(false, "ATOMIC_UNSUPPORTED", "Ổ lưu không hỗ trợ thay file nguyên tử. File cũ được giữ nguyên.");
            }

            return new SaveResult(true, "OK", "Đã lưu tiến trình thành công.");
        } catch (Exception e) {
            return new SaveResult(false, "IO_ERROR", "Không thể lưu. Dữ liệu cũ được giữ nguyên. Vui lòng thử lại.");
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
        } catch (Exception mainError) {
            if (mainError instanceof UnsupportedVersionException) return new LoadResult(LoadStatus.CORRUPTED_UNRECOVERABLE, null, "File lưu từ phiên bản game khác. Dữ liệu được giữ nguyên.");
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
        var tree = new com.badlogic.gdx.utils.JsonReader().parse(content);
        int version = tree.getInt("schemaVersion", 1);
        if (version < 1 || version > SaveDtos.CURRENT_SCHEMA_VERSION) throw new UnsupportedVersionException();
        if (version == 2) {
            var profileTree = tree.get("profile");
            if (profileTree == null || !profileTree.has("soulBalance") || !profileTree.has("upgrades"))
                throw new IllegalArgumentException("Incomplete schema 2 profile");
            for (String character : java.util.List.of("fighter", "mage")) {
                var ranksTree = profileTree.get("upgrades").get(character);
                if (ranksTree == null || !ranksTree.has("hp") || !ranksTree.has("power")
                        || !ranksTree.has("mana") || !ranksTree.has("skillDamage"))
                    throw new IllegalArgumentException("Incomplete schema 2 ranks");
            }
        }
        SaveFileDto dto = json.fromJson(SaveFileDto.class, content);
        dto.schemaVersion = version;
        SaveValidation.migrate(dto);
        validateDto(dto);
        return dto;
    }

    private void validateDto(SaveFileDto dto) {
        SaveValidation.validate(dto);
    }

    private static final class UnsupportedVersionException extends IllegalArgumentException {}

    public enum LoadStatus {
        LOADED_MAIN,
        NEW_PROFILE_CREATED,
        RECOVERED_FROM_BACKUP,
        CORRUPTED_UNRECOVERABLE
    }

    public record SaveResult(boolean success, String code, String messageVi) {}
    public record LoadResult(LoadStatus status, SaveFileDto data, String messageVi) {}
}
