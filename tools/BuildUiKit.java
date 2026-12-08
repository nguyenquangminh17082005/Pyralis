/** Builds source-derived UI assets and data; no desktop window or game simulation. */
public final class BuildUiKit {
    public static void main(String[] args)throws Exception {
        UiAtlasBuilder.build();UiFontBuilder.build();TitleFontBuilder.build();UiSkinDefinition.write();UiItemCatalog.write();
        System.out.println("UI/icon assets, Scene2D Skin, fonts and proposed item catalog ready.");
    }
}
