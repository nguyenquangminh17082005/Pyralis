package io.github.pyralis.presentation;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.ui.*;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import io.github.pyralis.PyralisGame;
import io.github.pyralis.story.JournalService;
import io.github.pyralis.story.StoryCatalog;

/** Journal opens from the main menu and never constructs/changes a campaign. */
public final class JournalScreen extends UiScreen {
    private final JournalService service;
    public JournalScreen(PyralisGame game) {
        super(game); service = new JournalService(game.saves(), StoryCatalog.load());
        Table root = new Table(); root.setFillParent(true); root.pad(34); stage.addActor(root);
        root.add(new Label("Nhật ký Pyralis", game.skin(), "title")).padBottom(22).row();
        var snapshot = service.snapshot();
        for (var entry : snapshot.entries()) {
            Table row = new Table(game.skin()); row.setBackground(game.skin().getDrawable("slot")); row.pad(18);
            String chapter = entry.story().chapterId().replace("chapter_", "");
            row.add(new Label("Chương " + chapter, game.skin(), "gold")).width(140).left();
            row.add(new Label(entry.unlocked() ? entry.story().title() : "Ký ức chưa mở khóa", game.skin())).width(520).left();
            TextButton read = new TextButton(entry.unlocked() ? "Đọc lại" : "Chưa mở", game.skin(), "small");
            read.setName("journal-" + entry.story().id()); read.setDisabled(!entry.unlocked());
            read.addListener(action(() -> replay(entry.story().id())));
            row.add(read).width(160).height(44); root.add(row).width(930).height(100).pad(7).row();
        }
        Label message = new Label(snapshot.message().isEmpty() ? "Ký ức đã mở luôn được giữ. Đọc lại không nhận thưởng." : snapshot.message(), game.skin(), "small");
        message.setWrap(true); root.add(message).width(930).height(56).row();
        TextButton back = new TextButton("Quay lại menu", game.skin(), "small"); back.addListener(action(() -> game.showMainMenu("")));
        root.add(back).width(230).height(44).padTop(12);
    }
    private void replay(String id) {
        var story = service.replay(id);
        Dialog dialog = new Dialog(story.title(), game.skin()) { @Override public void hide() { super.hide(null); } };
        dialog.padTop(38); var reader = new StoryReader(game.skin(), story, true, 1000, 400);
        dialog.getContentTable().pad(18).add(reader);
        dialog.button("Đóng"); dialog.getButtonTable().pad(14); dialog.show(stage, null); dialog.pack();
        dialog.setPosition((stage.getWidth() - dialog.getWidth()) / 2, (stage.getHeight() - dialog.getHeight()) / 2);
        stage.setScrollFocus(reader.scrollPane());
    }
    private static ChangeListener action(Runnable callback) { return new ChangeListener() {
        @Override public void changed(ChangeEvent event, Actor actor) { callback.run(); }
    }; }
}
