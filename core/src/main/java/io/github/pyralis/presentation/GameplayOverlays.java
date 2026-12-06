package io.github.pyralis.presentation;

import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.Dialog;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import io.github.pyralis.PyralisGame;
import io.github.pyralis.progression.RoomPlaySession;

/** Modals read D's portal state and delegate commands back to the scene. */
final class GameplayOverlays {
    private final PyralisGame game;
    private final Stage stage;
    private final RoomPlaySession session;
    private final GameplayFlow flow;
    private final Runnable clearInput, resume, retry, next, shop;
    private GameplayFlow.Overlay shown = GameplayFlow.Overlay.NONE;
    private Dialog dialog;
    private boolean settingsActive;
    boolean settingsOpen() { return settingsActive; }
    GameplayOverlays(PyralisGame game, Stage stage, RoomPlaySession session, GameplayFlow flow,
                     Runnable clearInput, Runnable resume, Runnable retry, Runnable next, Runnable shop) {
        this.game = game; this.stage = stage; this.session = session; this.flow = flow;
        this.clearInput = clearInput; this.resume = resume; this.retry = retry; this.next = next; this.shop = shop;
    }
    void refresh() { shown = null; }
    void sync() {
        var desired = flow.overlay();
        if (desired == GameplayFlow.Overlay.FAILURE && flow.grayscale() < 1f) return;
        if (shown == desired) return;
        if (dialog != null) { dialog.hide(null); dialog = null; }
        shown = desired;
        if (desired == GameplayFlow.Overlay.NONE || desired == GameplayFlow.Overlay.SHOP || desired == GameplayFlow.Overlay.STORY) return;
        String title = switch (desired) {
            case PAUSE -> "Tạm dừng"; case PORTAL -> "Cổng dịch chuyển";
            case FAILURE -> "Thất bại"; case VICTORY -> "Chiến thắng";
            case STORY -> "Ký ức đã mở"; default -> "";
        };
        dialog = new Dialog(title, game.skin()) {
            @Override protected void result(Object value) {
                clearInput.run();
                if ("resume".equals(value)) resume.run();
                if ("retry".equals(value)) retry.run();
                if ("next".equals(value)) next.run();
                if ("shop".equals(value)) shop.run();
                if ("journal".equals(value)) game.showJournal();
                if ("new".equals(value)) game.showCharacterSelect("");
                if ("menu".equals(value)) game.showMainMenu("");
                if ("settings".equals(value)) showSettings();
            }
            @Override public void hide() { super.hide(null); }
        };
        dialog.getContentTable().pad(28);
        dialog.padTop(38);
        dialog.getButtonTable().pad(14).defaults().minWidth(160).height(44).pad(5);
        switch (desired) {
            case PAUSE -> {
                dialog.text("Tiếp tục chơi khi sẵn sàng.\nVề menu sẽ bỏ tiến trình chưa lưu trong chương.");
                dialog.button("Chơi tiếp", "resume"); dialog.button("Âm lượng", "settings"); dialog.button("Về menu", "menu");
            }
            case PORTAL -> {
                var handle = session.portals().getActivePortalHandle();
                String targetChapter = handle.destinationChapterId() != null && !handle.destinationChapterId().isBlank()
                        ? handle.destinationChapterId()
                        : handle.sourceChapterId();
                dialog.text("Chương " + targetChapter.replace("chapter_", "")
                        + " · Phòng kế: " + handle.nextRoomId().substring(4));
                dialog.button("Đi tiếp", "next");
                TextButton shopButton = new TextButton(session.campaign().isShopUnlocked() ? "Cửa hàng" : "Shop · Sau phòng 2", game.skin(), "small");
                shopButton.setDisabled(!session.campaign().isShopUnlocked());
                dialog.button(shopButton, "shop");
                dialog.button("Hủy", "resume");
            }
            case FAILURE -> {
                dialog.text("Bạn đã gục ngã.\nThử lại sẽ trở về checkpoint đầu chương.\nVàng và Mảnh Hồn chưa lưu trong chương sẽ mất.");
                dialog.button("Thử lại chương", "retry"); dialog.button("Về menu", "menu");
            }
            case VICTORY -> {
                dialog.text("Pyralis đã được yên nghỉ.\nMảnh Hồn và các ký ức đã được lưu.");
                dialog.button("Chơi mới", "new"); dialog.button("Nhật ký", "journal"); dialog.button("Về menu", "menu");
            }
            default -> { }
        }
        dialog.show(stage, null);
        dialog.pack();
        dialog.setPosition((stage.getWidth() - dialog.getWidth()) / 2f,
                (stage.getHeight() - dialog.getHeight()) / 2f);
    }
    private void showSettings() {
        settingsActive = true;
        Dialog settings = new Dialog("Âm lượng · Trận đấu đang tạm dừng", game.skin()); settings.padTop(38);
        settings.getContentTable().add(new AudioSettingsPanel(game, () -> { settings.hide(null); settingsActive = false; refresh(); }));
        settings.show(stage, null); settings.pack();
        settings.setPosition((stage.getWidth() - settings.getWidth()) / 2, (stage.getHeight() - settings.getHeight()) / 2);
    }

}