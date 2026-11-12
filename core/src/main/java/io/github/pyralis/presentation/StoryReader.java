package io.github.pyralis.presentation;

import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.ui.*;
import com.badlogic.gdx.utils.Align;
import io.github.pyralis.story.StoryCatalog;
import io.github.pyralis.story.StoryPlayback;

/** Reusable clipped reader: measured static text, credits roll, or manual journal replay. */
public final class StoryReader extends Table {
    private final Label body, status;
    private final Table document = new Table();
    private final ScrollPane pane;
    private final StoryPlayback playback;
    private final TextButton pause;
    public StoryReader(Skin skin, StoryCatalog.Story story, boolean replay, float width, float height) {
        playback = new StoryPlayback(replay);
        setName("story-reader");
        body = new Label(story.text(), skin); body.setWrap(true); body.setAlignment(Align.topLeft);
        var font = body.getStyle().font;
        GlyphLayout measured = new GlyphLayout(font, story.text(), body.getColor(), width - 24, Align.left, true);
        playback.configure(measured.height + 8, height);
        boolean credits = playback.scrolling() && !replay;
        document.top().left(); document.pad(credits ? height : 0, 12, credits ? height : 0, 12);
        document.add(body).width(width - 24).minHeight(measured.height + 8).top().left();
        pane = new ScrollPane(document, new ScrollPane.ScrollPaneStyle());
        pane.setName("story-scroll"); pane.setScrollingDisabled(true, false); pane.setSmoothScrolling(false);
        pane.setFadeScrollBars(false); pane.setFlickScroll(replay); pane.setOverscroll(false, false);
        if (!replay) pane.setTouchable(Touchable.disabled);
        add(pane).width(width).height(height).row();
        Table controls = new Table();
        status = new Label("", skin, "small"); controls.add(status).width(width - 180).left();
        pause = new TextButton("Tạm dừng chữ", skin, "small"); pause.setName("story-pause");
        pause.addListener(new com.badlogic.gdx.scenes.scene2d.utils.ChangeListener() {
            @Override public void changed(ChangeEvent event, com.badlogic.gdx.scenes.scene2d.Actor actor) { playback.togglePause(); }
        });
        controls.add(pause).width(170).height(36);
        pause.setVisible(credits); add(controls).padTop(10).row();
    }
    @Override public void act(float delta) {
        super.act(delta);
        if (playback.replay()) playback.seek(pane.getScrollY());
        else {
            playback.advance(Math.min(Math.max(delta, 0), .05f));
            pane.setScrollY(playback.offset()); pane.updateVisualScroll();
        }
        pause.setText(playback.paused() ? "Chạy tiếp chữ" : "Tạm dừng chữ");
        status.setText(!playback.scrolling() ? "Đã hiển thị toàn bộ ký ức."
                : playback.replay() ? "Cuộn chuột hoặc kéo để đọc lại."
                : playback.finished() ? "Hết ký ức. Chọn Tiếp tục khi sẵn sàng."
                : playback.paused() ? "Chữ đang tạm dừng." : "Ký ức đang cuộn · Có thể bỏ qua bất cứ lúc nào.");
    }
    public ScrollPane scrollPane() { return pane; }
    public StoryPlayback playback() { return playback; }
    public void pauseReading() { if (playback.scrolling() && !playback.replay()) playback.pause(); }
}
