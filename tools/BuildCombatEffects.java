import java.nio.file.Files;
import java.nio.file.Path;

/** Entry point; compile/run with tools/build-combat-effects.ps1 (Java 21+). */
public final class BuildCombatEffects {
    public static void main(String[] args) throws Exception {
        if (args.length > 1 || (args.length == 1 && !args[0].equals("--check"))) {
            throw new IllegalArgumentException("Only --check is supported");
        }
        boolean checkOnly = args.length == 1;
        var sheets = CombatEffectAssets.build(checkOnly);
        if (!checkOnly) CombatEffectsPreview.write(sheets);
        if (!Files.isRegularFile(CombatEffectAssets.METADATA)) throw new IllegalStateException("Missing metadata");
        System.out.println("Combat effects ready; runtime integration belongs to B/E.");
    }
}
