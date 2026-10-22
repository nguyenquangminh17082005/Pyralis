package io.github.pyralis.assets;

import java.net.URISyntaxException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/** Finds the copied assets directory for Gradle runs and the installed desktop distribution. */
public final class GameAssetDirectory {
    private GameAssetDirectory() {
    }

    public static Path locate() {
        List<Path> starts = new ArrayList<>();
        String configuredPath = System.getProperty("pyralis.assets");
        if (configuredPath != null && !configuredPath.isBlank()) {
            starts.add(Path.of(configuredPath));
        }
        String environmentPath = System.getenv("PYRALIS_ASSETS");
        if (environmentPath != null && !environmentPath.isBlank()) {
            starts.add(Path.of(environmentPath));
        }
        starts.add(Path.of("").toAbsolutePath());
        addCodeLocation(starts);

        for (Path start : starts) {
            Path candidate = findAssetsAncestor(start.toAbsolutePath().normalize());
            if (candidate != null) {
                return candidate;
            }
        }
        throw new IllegalStateException(
                "Could not find the assets directory. Set -Dpyralis.assets=<path> to override.");
    }

    private static void addCodeLocation(List<Path> starts) {
        try {
            Path location = Path.of(GameAssetDirectory.class.getProtectionDomain()
                    .getCodeSource().getLocation().toURI());
            starts.add(Files.isDirectory(location) ? location : location.getParent());
        } catch (URISyntaxException | NullPointerException exception) {
            // The working-directory candidates remain available for unusual launchers.
        }
    }

    private static Path findAssetsAncestor(Path start) {
        Path candidate = start;
        while (candidate != null) {
            Path assets = candidate.resolve("assets");
            if (Files.isDirectory(assets)) {
                return assets;
            }
            candidate = candidate.getParent();
        }
        return null;
    }
}
