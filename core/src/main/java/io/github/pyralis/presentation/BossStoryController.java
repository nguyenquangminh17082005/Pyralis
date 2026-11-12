package io.github.pyralis.presentation;

import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.*;
import io.github.pyralis.PyralisGame;
import io.github.pyralis.progression.RoomPlaySession;
import io.github.pyralis.story.*;

/** One modal lifecycle per room, including explicit save retry rather than per-frame IO. */
final class BossStoryController {
    private final PyralisGame game;
    private final Stage stage;
    private final BossStoryService service;
    private final Runnable completed;
    private boolean attempted;
    private Dialog gate;
    private StoryView view;
    BossStoryController(PyralisGame game, Stage stage, RoomPlaySession session, Runnable completed) {
        this.game = game; this.stage = stage; this.completed = completed;
        service = new BossStoryService(session.campaign(), session.room(), game.saves(), StoryCatalog.load());
    }
    void sync() { if (!attempted) { attempted = true; prepare(); } }
    private void prepare() {
        var saved = service.prepare();
        if (!saved.success()) { showGate(saved.messageVi()); return; }
        if (gate != null) { gate.hide(null); gate = null; }
        view = new StoryView(game, stage, service.story(), () -> {
            var result = service.finish();
            if (!result.success()) return result.messageVi();
            completed.run(); return null;
        });
    }
    private void showGate(String message) {
        if (gate != null) gate.hide(null);
        gate = new Dialog("Chưa lưu được ký ức", game.skin()); gate.setName("story-save-gate"); gate.padTop(38);
        Label label = new Label(message + "\nKý ức sẽ mở sau khi lưu thành công.", game.skin()); label.setWrap(true);
        gate.getContentTable().pad(24).add(label).width(700);
        TextButton retry = new TextButton("Thử lưu lại", game.skin(), "small");
        retry.addListener(new com.badlogic.gdx.scenes.scene2d.utils.ChangeListener() {
            @Override public void changed(ChangeEvent event, com.badlogic.gdx.scenes.scene2d.Actor actor) { prepare(); }
        });
        TextButton menu = new TextButton("Về menu", game.skin(), "small");
        menu.addListener(new com.badlogic.gdx.scenes.scene2d.utils.ChangeListener() {
            @Override public void changed(ChangeEvent event, com.badlogic.gdx.scenes.scene2d.Actor actor) { game.showMainMenu("Ký ức chưa lưu; bạn có thể thử lại chương."); }
        });
        gate.getButtonTable().defaults().width(190).height(42).pad(10); gate.getButtonTable().add(retry); gate.getButtonTable().add(menu);
        gate.show(stage, null); gate.pack(); gate.setPosition((stage.getWidth() - gate.getWidth()) / 2, (stage.getHeight() - gate.getHeight()) / 2);
    }
    StoryReader reader() { return view == null ? null : view.reader(); }
    void pause() { if (view != null) view.reader().pauseReading(); }
    void close() { if (view != null) view.hide(); if (gate != null) gate.hide(null); }
}
