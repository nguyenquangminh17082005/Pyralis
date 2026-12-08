import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/** Scene2D Skin styles using the matching atlas and the supplied Vietnamese BMFonts. */
final class UiSkinDefinition {
    static void write()throws Exception {
        String json="""
            {
              "com.badlogic.gdx.graphics.Color":{
                "text":{"r":1,"g":0.96,"b":0.85,"a":1},
                "muted":{"r":0.64,"g":0.68,"b":0.73,"a":1},
                "gold":{"r":0.98,"g":0.85,"b":0.36,"a":1},
                "disabled":{"r":0.44,"g":0.47,"b":0.51,"a":1}
              },
              "com.badlogic.gdx.graphics.g2d.BitmapFont":{
                "default-font":{"file":"fonts/ui20.fnt"},
                "small-font":{"file":"fonts/ui16.fnt"},
                "title-font":{"file":"fonts/title32.fnt"},
                "hero-font":{"file":"fonts/title48.fnt"}
              },
              "com.badlogic.gdx.scenes.scene2d.ui.Skin$TintedDrawable":{
                "modal-shade":{"name":"white","color":{"r":0,"g":0,"b":0,"a":0.65}}
              },
              "com.badlogic.gdx.scenes.scene2d.ui.Label$LabelStyle":{
                "default":{"font":"default-font","fontColor":"text"},
                "small":{"font":"small-font","fontColor":"muted"},
                "gold":{"font":"default-font","fontColor":"gold"},
                "title":{"font":"title-font","fontColor":"gold"},
                "hero":{"font":"hero-font","fontColor":"gold"}
              },
              "com.badlogic.gdx.scenes.scene2d.ui.Button$ButtonStyle":{
                "default":{"up":"button-up","over":"button-over","down":"button-down","disabled":"button-disabled"}
              },
              "com.badlogic.gdx.scenes.scene2d.ui.TextButton$TextButtonStyle":{
                "default":{"up":"button-up","over":"button-over","down":"button-down","disabled":"button-disabled","font":"default-font","fontColor":"text","overFontColor":"gold","disabledFontColor":"disabled"},
                "small":{"up":"button-up","over":"button-over","down":"button-down","disabled":"button-disabled","font":"small-font","fontColor":"text","overFontColor":"gold","disabledFontColor":"disabled"},
                "toggle":{"up":"button-up","over":"button-over","down":"button-down","checked":"button-over","disabled":"button-disabled","font":"small-font","fontColor":"text","checkedFontColor":"gold","disabledFontColor":"disabled"}
              },
              "com.badlogic.gdx.scenes.scene2d.ui.ProgressBar$ProgressBarStyle":{
                "hp":{"background":"bar-back","knobBefore":"fill-hp"},
                "mp":{"background":"bar-back","knobBefore":"fill-mp"},
                "stamina":{"background":"bar-back","knobBefore":"fill-stamina"},
                "boss":{"background":"bar-back","knobBefore":"fill-hp"}
              },
              "com.badlogic.gdx.scenes.scene2d.ui.Window$WindowStyle":{
                "default":{"titleFont":"default-font","titleFontColor":"gold","background":"panel","stageBackground":"modal-shade"}
              }
            }
            """;
        Files.writeString(Path.of("assets/ui/pyralis-ui.json"),json,StandardCharsets.UTF_8);
    }
}
