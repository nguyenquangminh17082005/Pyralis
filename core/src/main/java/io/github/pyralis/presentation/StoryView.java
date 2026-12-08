package io.github.pyralis.presentation;

import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.*;
import io.github.pyralis.PyralisGame;
import io.github.pyralis.story.StoryCatalog;
import java.util.function.Supplier;

/** Boss-story modal retains focus until persistence/continuation succeeds. */
final class StoryView {
    private final Dialog dialog;
    private final StoryReader reader;
    private final Label message;
    private final TextButton next, skip;
    StoryView(PyralisGame game, Stage stage, StoryCatalog.Story story, Supplier<String> finish) {
        dialog = new Dialog("Ký ức · " + story.title(), game.skin());
        dialog.setName("boss-story"); dialog.padTop(38);
        reader = new StoryReader(game.skin(), story, false, 1000, 400);
        dialog.getContentTable().pad(18).add(reader).row();
        message = new Label("", game.skin(), "small"); message.setWrap(true);
        dialog.getContentTable().add(message).width(1000).height(36).left();
        next = new TextButton("Tiếp tục", game.skin(), "small");
        skip = new TextButton("Bỏ qua", game.skin(), "small");
        Runnable complete = () -> {
            next.setDisabled(true); skip.setDisabled(true);
            String error = finish.get();
            if (error == null) hide();
            else { message.setText(error); next.setDisabled(false); skip.setDisabled(false); }
        };
        next.addListener(action(complete)); skip.addListener(action(complete));
        dialog.getButtonTable().defaults().width(190).height(42).pad(6);
        dialog.getButtonTable().add(skip); dialog.getButtonTable().add(next);
        dialog.show(stage, null); dialog.pack();
        dialog.setPosition((stage.getWidth() - dialog.getWidth()) / 2, (stage.getHeight() - dialog.getHeight()) / 2);
        stage.setKeyboardFocus(dialog);
    }
    StoryReader reader() { return reader; }
    void hide() { dialog.hide(null); }
    private static com.badlogic.gdx.scenes.scene2d.utils.ChangeListener action(Runnable callback) {
        return new com.badlogic.gdx.scenes.scene2d.utils.ChangeListener() {
            @Override public void changed(ChangeEvent event, com.badlogic.gdx.scenes.scene2d.Actor actor) { callback.run(); }
        };
    }
}
