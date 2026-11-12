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

    public SaveResult saveCheckpoint(ProfileDto profile, CheckpointDto checkpoint) {
        SaveFileDto payload = new SaveFileDto(profile, checkpoint);
        return writeSaveAtomic(payload);
    }

    public SaveResult saveProfileOnly(ProfileDto updatedProfile) {
        LoadResult current = load();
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

            SaveFileDto verified = readAndValidateFile(tempPath);
            if (verified == null) {
                Files.deleteIfExists(tempPath);
                return new SaveResult(false, "VERIFY_FAILED", "Không thể xác thực file lưu tạm.");
            }

            if (Files.exists(mainPath)) {
                try {
                    readAndValidateFile(mainPath);
                    Files.copy(mainPath, backupPath, StandardCopyOption.REPLACE_EXISTING);
                } catch (Exception ignored) {
                }
            }

            try {
                Files.move(tempPath, mainPath, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (IOException atomicUnsupported) {
                Files.move(tempPath, mainPath, StandardCopyOption.REPLACE_EXISTING);
            }

            return new SaveResult(true, "OK", "Đã lưu tiến trình thành công.");
        } catch (Exception e) {
            return new SaveResult(false, "IO_ERROR", "Lỗi lưu game: " + e.getMessage());
        }
    }

    public LoadResult load() {
        Path mainPath = saveDir.resolve(MAIN_FILE);
        Path backupPath = saveDir.resolve(BACKUP_FILE);

        if (!Files.exists(mainPath)) {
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
        SaveFileDto dto = json.fromJson(SaveFileDto.class, content);
        validateDto(dto);
        return dto;
    }

    private void validateDto(SaveFileDto dto) {
        if (dto == null) {
            throw new IllegalArgumentException("Save data is null.");
        }
        if (dto.schemaVersion != SaveDtos.CURRENT_SCHEMA_VERSION) {
            throw new IllegalArgumentException("Unsupported schemaVersion: " + dto.schemaVersion);
        }
        if (dto.profile == null) {
            throw new IllegalArgumentException("Missing profile section.");
        }
        if (dto.checkpoint != null) {
            CheckpointDto cp = dto.checkpoint;
            if (cp.campaignId == null || cp.characterId == null || cp.chapterId == null || cp.entryRoomId == null) {
                throw new IllegalArgumentException("Checkpoint is missing required identifiers.");
            }
            if (cp.gold < 0 || cp.hpPotions < 0 || cp.manaPotions < 0) {
                throw new IllegalArgumentException("Negative resource values in checkpoint.");
            }
        }
    }

    public enum LoadStatus {
        LOADED_MAIN,
        NEW_PROFILE_CREATED,
        RECOVERED_FROM_BACKUP,
        CORRUPTED_UNRECOVERABLE
    }

    public record SaveResult(boolean success, String code, String messageVi) {}
    public record LoadResult(LoadStatus status, SaveFileDto data, String messageVi) {}
}
