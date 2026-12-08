/** Offline build of the title typeface, matching Skin and synthesized sound effects. */
public final class BuildTitleAudio {
    public static void main(String[] args)throws Exception {
        TitleFontBuilder.build();UiSkinDefinition.write();BuildSfx.main(args);
    }
}
