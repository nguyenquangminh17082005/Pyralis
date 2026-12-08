package io.github.pyralis.economy;

import io.github.pyralis.assets.GameAssetDirectory;
import java.nio.file.Files;
import java.io.IOException;

/** Loads immutable game balance once; no UI or native context is required. */
public final class EconomyData {
    private EconomyData() {}
    private static final class Holder {
        private static final EconomyCatalog CATALOG = load();
        private static EconomyCatalog load() {
            try { return new EconomyCatalog(Files.readString(GameAssetDirectory.locate().resolve("data/items.json"))); }
            catch (IOException error) { throw new IllegalStateException("Cannot load economy catalog", error); }
        }
    }
    public static EconomyCatalog catalog() { return Holder.CATALOG; }
}
