package io.github.pyralis.presentation;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.ui.Dialog;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.badlogic.gdx.scenes.scene2d.ui.Value;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.badlogic.gdx.utils.Align;
import io.github.pyralis.PyralisGame;

/** Main menu entry point for new/continued campaigns and the class upgrade view. */
public final class MainMenuScreen extends UiScreen {
    private static final String INTRO_TAGLINE =
            "Pyralis đã hóa tro, nhưng Ngọn Lửa vẫn giữ các linh hồn ở lại. "
                    + "Hãy bước qua Cổng Tro và khép lại vòng lặp.";

    public MainMenuScreen(PyralisGame game, String message) {
        super(game);
        build(message);
    }

    private void build(String message) {
        var loaded = game.saves().load();
        if ((message == null || message.isBlank()) && (loaded.status() == io.github.pyralis.persistence.SaveRepository.LoadStatus.RECOVERED_FROM_BACKUP
                || loaded.data() == null)) message = loaded.messageVi();
        Table root = new Table();
        root.setFillParent(true);
        stage.addActor(root);

        Table panel = new Table(game.skin());
        panel.setBackground(game.skin().getDrawable("panel"));
        panel.pad(28f, 54f, 26f, 54f);
        panel.defaults().width(390f).height(48f).pad(5f);

        panel.add(new Label("PYRALIS", game.skin(), "hero")).height(64f).padBottom(2f).row();
        panel.add(new Label("Kẻ Thắp Lửa Vô Danh", game.skin(), "gold")).height(30f).padBottom(4f).row();

        Label tagline = new Label(INTRO_TAGLINE, game.skin(), "small");
        tagline.setAlignment(Align.center);
        tagline.setWrap(true);
        tagline.setColor(0.86f, 0.80f, 0.72f, 0.92f);
        panel.add(tagline).width(440f).height(Value.prefHeight).padTop(2f).padBottom(14f).row();

        TextButton newCampaign = new TextButton("Chơi mới", game.skin());
        newCampaign.addListener(action(this::confirmNewCampaign));
        panel.add(newCampaign).row();

        TextButton continueCampaign = new TextButton(game.continueLabel(), game.skin(), "small");
        continueCampaign.setDisabled(!game.canContinue());
        continueCampaign.addListener(action(game::continueCampaign));
        panel.add(continueCampaign).row();

        TextButton stats = new TextButton("Chỉ số & Kỹ năng", game.skin());
        stats.addListener(action(() -> game.showClassStats("fighter")));
        panel.add(stats).padTop(10f).row();

        TextButton journal = new TextButton("Nhật ký", game.skin());
        journal.addListener(action(game::showJournal));
        panel.add(journal).row();

        TextButton settings = new TextButton("Thiết lập", game.skin());
        settings.addListener(action(game::showSettings));
        panel.add(settings).row();

        TextButton exit = new TextButton("Thoát", game.skin());
        exit.addListener(action(Gdx.app::exit));
        panel.add(exit).padTop(6f).row();
        TextButton credits = new TextButton("Credits & nguồn", game.skin(), "small");
        credits.addListener(action(game::showCredits));
        panel.add(credits).height(34f).row();

        if (message != null && !message.isBlank()) {
            Label status = new Label(message, game.skin(), "small");
            status.setWrap(true);
            panel.add(status).width(390f).height(40f).padTop(8f).row();
        }

        root.add(panel).width(560f).minHeight(580f);
    }

    private void confirmNewCampaign() {
        if (!game.canContinue()) {
            game.showCharacterSelect("");
            return;
        }
        Dialog dialog = new Dialog("Bắt đầu chiến dịch mới", game.skin()) {
            @Override
            protected void result(Object result) {
                if (Boolean.TRUE.equals(result)) {
                    game.showCharacterSelect("");
                }
            }
        };
        dialog.text("Chiến dịch đang lưu sẽ bị thay. Mảnh Hồn đã lưu, nâng cấp và nhật ký vẫn được giữ.");
        dialog.button("Tiếp tục", true);
        dialog.button("Hủy", false);
        dialog.show(stage);
    }

    private static ChangeListener action(Runnable callback) {
        return new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                callback.run();
            }
        };
    }
}