import java.nio.file.Files;
import java.nio.file.Path;

/** Run with tools/build-enemy-sprites.ps1; requires Java 21+. */
public final class BuildEnemySprites {
    public static void main(String[] args)throws Exception {
        if(args.length>1||(args.length==1&&!args[0].equals("--check")))throw new IllegalArgumentException("Only --check is supported");
        boolean checkOnly=args.length==1;
        var sheets=EnemySpriteAssets.build(checkOnly);
        for(var s:sheets)if(!Files.isRegularFile(Path.of("assets/data/animations/enemies/"+s.enemy().id()+".json")))throw new IllegalStateException("Missing metadata");
        if(!checkOnly)EnemySpritePreview.write(sheets);
        System.out.println("Three enemy sprite sheets ready; C/E integrate them with the existing MobController.");
    }
}
