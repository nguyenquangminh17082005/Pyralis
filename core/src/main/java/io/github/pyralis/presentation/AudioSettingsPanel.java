package io.github.pyralis.presentation;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.ui.*;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import io.github.pyralis.PyralisGame;
import io.github.pyralis.audio.AudioSettings;

/** Live preview; Save commits only settings, Cancel restores the opening mix. */
final class AudioSettingsPanel extends Table {
    private final PyralisGame game;
    private final AudioSettings original;
    private final Slider[] sliders = new Slider[3];
    private final Label message;
    AudioSettingsPanel(PyralisGame game, Runnable close) {
        this.game = game; original = game.audio().settings();
        defaults().pad(10); pad(18);
        String[] names = {"Âm lượng tổng", "Hiệu ứng", "Nhạc nền"};
        float[] levels = {original.master(), original.sfx(), original.music()};
        for (int index = 0; index < 3; index++) {
            final int i = index;
            add(new Label(names[i], game.skin())).width(190).left();
            // Reuse the authored progress-bar skin for a small, readable slider.
            var bar = game.skin().get( i == 0 ? "hp" : i == 1 ? "mp" : "stamina", ProgressBar.ProgressBarStyle.class);
            Slider.SliderStyle style = new Slider.SliderStyle(bar.background, game.skin().newDrawable("white", com.badlogic.gdx.graphics.Color.LIGHT_GRAY));
            style.knob.setMinWidth(14); style.knob.setMinHeight(24); style.knobBefore = bar.knobBefore;
            sliders[i] = new Slider(0, 1, .01f, false, style); sliders[i].setName("volume-" + i); sliders[i].setValue(levels[i]);
            Label percent = new Label(Math.round(levels[i] * 100) + "%", game.skin(), "gold");
            sliders[i].addListener(action(() -> { percent.setText(Math.round(sliders[i].getValue() * 100) + "%"); game.audio().setSettings(current()); }));
            add(sliders[i]).width(380).height(36); add(percent).width(65).row();
        }
        message = new Label(game.audio().status(), game.skin(), "small"); message.setWrap(true);
        add(message).colspan(3).width(720).height(55).left().row();
        Table buttons = new Table(); buttons.defaults().width(160).height(42).pad(5);
        TextButton preview = new TextButton("Thử hiệu ứng", game.skin(), "small"); preview.setName("audio-preview");
        preview.addListener(action(() -> game.audio().ui("shop-buy")));
        TextButton save = new TextButton("Lưu âm lượng", game.skin(), "small"); save.setName("audio-save");
        save.addListener(action(() -> {
            var result = game.settings().save(current());
            message.setText(result.message());
            if (result.success()) { game.audio().ui("ui-click"); close.run(); }
            else game.audio().ui("ui-denied");
        }));
        TextButton cancel = new TextButton("Hủy thay đổi", game.skin(), "small");
        cancel.addListener(action(() -> { game.audio().setSettings(original); close.run(); }));
        buttons.add(preview); buttons.add(save); buttons.add(cancel); add(buttons).colspan(3);
    }
    private AudioSettings current() { return new AudioSettings(sliders[0].getValue(), sliders[1].getValue(), sliders[2].getValue()); }
    private static ChangeListener action(Runnable callback) { return new ChangeListener() {
        @Override public void changed(ChangeEvent event, Actor actor) { callback.run(); }
    }; }
}
