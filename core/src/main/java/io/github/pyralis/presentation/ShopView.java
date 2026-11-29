package io.github.pyralis.presentation;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.*;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import io.github.pyralis.PyralisGame;
import io.github.pyralis.economy.*;
import io.github.pyralis.progression.CampaignSession;

/** Eight cards in one viewport; this view has no wallet mutation logic. */
final class ShopView {
    private final PyralisGame game;
    private final Stage stage;
    private final CampaignSession campaign;
    private final ShopService service;
    private final Runnable changed, next, back;
    private Dialog dialog, confirmation;
    private String message = "";
    ShopView(PyralisGame game, Stage stage, CampaignSession campaign, ShopService service,
             Runnable changed, Runnable next, Runnable back) {
        this.game = game; this.stage = stage; this.campaign = campaign; this.service = service;
        this.changed = changed; this.next = next; this.back = back;
    }
    void show() {
        if (!service.isOpen()) return;
        if (confirmation != null) { confirmation.hide(null); confirmation = null; }
        if (dialog != null) dialog.hide(null);
        dialog = new Dialog("Cửa hàng · Chương " + service.context().sourceChapterId().replace("chapter_", ""), game.skin());
        dialog.setName("shop-view"); dialog.padTop(38); Table content = dialog.getContentTable(); content.pad(14);
        content.add(new Label("Vàng: " + campaign.getGold() + "    HP ×" + campaign.getHpPotions()
                + "    MP ×" + campaign.getManaPotions() + "    ·    Tối đa 3 bình mỗi loại", game.skin(), "gold")).colspan(4).left().padBottom(10).row();
        int index = 0;
        for (var item : EconomyData.catalog().shopItems(campaign.getCharacterId())) {
            content.add(card(item)).width(267).height(224).pad(5);
            if (++index % 4 == 0) content.row();
        }
        Label status = new Label(message.isEmpty() ? "Trang bị mới thay món cũ. Tồn kho giữ nguyên trong chương; Thử lại chương phục hồi đồ lúc bắt đầu." : message, game.skin(), "small");
        status.setWrap(true); content.add(status).colspan(4).width(1070).height(42).left().row();
        TextButton leave = new TextButton("Về cổng", game.skin(), "small"); leave.addListener(action(() -> { hide(); back.run(); }));
        TextButton proceed = new TextButton("Đi tiếp", game.skin(), "small"); proceed.addListener(action(next));
        dialog.getButtonTable().defaults().width(190).height(42).pad(6);
        dialog.getButtonTable().add(leave); dialog.getButtonTable().add(proceed);
        dialog.show(stage, null); dialog.pack(); dialog.setPosition((stage.getWidth() - dialog.getWidth()) / 2, (stage.getHeight() - dialog.getHeight()) / 2);
    }
    private Table card(EconomyCatalog.Item item) {
        Table card = new Table(game.skin());
        String style = item.potion() ? "slot" : "slot-" + new String[]{"", "bronze", "silver", "gold", "diamond"}[item.tier()];
        card.setBackground(game.skin().getDrawable(style)); card.pad(9);
        card.add(new Label(item.name(), game.skin(), "gold")).row();
        card.add(new Image(game.skin().getDrawable(item.icon()))).size(48).pad(3).row();
        Label stats = new Label(stats(item), game.skin(), "small"); stats.setWrap(true);
        card.add(stats).width(243).height(43).row();
        card.add(new Label(item.price() + " vàng · Còn " + campaign.getShopStock().get(item.id()), game.skin(), "small")).height(28).row();
        String reason = service.reason(item.id());
        TextButton buy = new TextButton("Mua", game.skin(), "small"); buy.setName("buy-" + item.id()); buy.setDisabled(reason != null);
        long quote = service.revision();
        buy.addListener(action(() -> { buy.setDisabled(true); confirm(item, quote); }));
        card.add(buy).width(220).height(33).row();
        Label hint = new Label(reason == null ? "Sẵn sàng" : reason, game.skin(), "small"); hint.setWrap(true);
        card.add(hint).width(243).height(35);
        return card;
    }
    private String stats(EconomyCatalog.Item item) {
        if (item.potion()) return "Hồi " + EconomyData.catalog().potionRestore(item.id().equals("hp_potion")) + (item.id().equals("hp_potion") ? " HP" : " MP");
        var old = EconomyData.catalog().item(item.weapon() ? campaign.getWeaponId() : campaign.getArmorId());
        return item.weapon() ? "Tấn công +" + old.attack() + " -> +" + item.attack()
                : "Giáp +" + old.armor() + " -> +" + item.armor() + "\nKháng phép +" + old.resist() + " -> +" + item.resist();
    }
    private void confirm(EconomyCatalog.Item item, long quote) {
        if (!service.isOpen()) return;
        if (item.potion()) { purchase(item, quote); return; }
        var old = EconomyData.catalog().item(item.weapon() ? campaign.getWeaponId() : campaign.getArmorId());
        confirmation = new Dialog("Xác nhận thay trang bị", game.skin()) {
            @Override protected void result(Object value) {
                if (Boolean.TRUE.equals(value)) purchase(item, quote);
                else Gdx.app.postRunnable(ShopView.this::show);
            }
            @Override public void hide() { super.hide(null); }
        };
        confirmation.padTop(38); confirmation.text(old.name() + " -> " + item.name() + "\n" + stats(item) + "\nGiá: " + item.price() + " vàng");
        confirmation.getContentTable().pad(24); confirmation.getButtonTable().pad(14);
        confirmation.button("Đồng ý", true); confirmation.button("Hủy", false);
        confirmation.getButtonTable().getCells().get(0).getActor().setName("audio-transaction"); confirmation.show(stage, null);
        confirmation.pack(); confirmation.setPosition((stage.getWidth() - confirmation.getWidth()) / 2, (stage.getHeight() - confirmation.getHeight()) / 2);
    }
    private void purchase(EconomyCatalog.Item item, long quote) {
        if (!service.isOpen()) return;
        var result = service.purchase(item.id(), quote); message = result.message();
        game.audio().ui(result.success() ? "shop-buy" : "ui-denied");
        if (result.success()) changed.run();
        Gdx.app.postRunnable(this::show);
    }
    void escape() {
        if (confirmation != null && confirmation.hasParent()) {
            confirmation.hide(null); confirmation = null; Gdx.app.postRunnable(this::show); return;
        }
        hide(); back.run();
    }
    void hide() {
        service.close();
        if (confirmation != null) { confirmation.hide(null); confirmation = null; }
        if (dialog != null) { dialog.hide(null); dialog = null; }
    }
    private static ChangeListener action(Runnable callback) { return new ChangeListener() {
        @Override public void changed(ChangeEvent event, Actor actor) { callback.run(); }
    }; }
}
