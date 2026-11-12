import java.nio.file.Files;
import java.nio.file.Path;

/** Run with tools/build-boss-sprites.ps1; Java 21+. */
public final class BuildBossSprites {
    public static void main(String[] args)throws Exception {
        if(args.length>1||(args.length==1&&!args[0].equals("--check")))throw new IllegalArgumentException("Only --check is supported");
        boolean checkOnly=args.length==1;var sheets=BossSpriteAssets.build(checkOnly);
        for(var s:sheets)if(!Files.isRegularFile(Path.of("assets/data/animations/bosses/"+s.boss().id()+".json")))throw new IllegalStateException("Missing metadata");
        if(!checkOnly)BossSpritePreview.write(sheets);
        System.out.println("Three boss sprite sheets ready for BossController/renderer integration.");
    }
}
