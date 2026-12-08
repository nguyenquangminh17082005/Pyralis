package io.github.pyralis.presentation;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import io.github.pyralis.PyralisGame;
import io.github.pyralis.model.PlayableCharacterFactory;
import io.github.pyralis.model.Stats;
import java.util.Locale;

/** Menu-only permanent upgrades; all prices, ranks and commits come from economy services. */
public final class ClassStatsScreen extends UiScreen {
    private String characterId;
    private String message = "";

    public ClassStatsScreen(PyralisGame game, String characterId) {
        super(game);
        this.characterId = "mage".equalsIgnoreCase(characterId) ? "mage" : "fighter";
        rebuild();
    }

    private void rebuild() {
        stage.clear();
        Table root = new Table();
        root.setFillParent(true);
        root.pad(22f);
        stage.addActor(root);

        root.add(new Label("Chỉ số & Kỹ năng", game.skin(), "title"))
                .colspan(2).padBottom(12f).row();

        TextButton fighterTab = new TextButton("Đấu sĩ", game.skin(), "toggle");
        fighterTab.setChecked("fighter".equals(characterId));
        fighterTab.addListener(action(() -> select("fighter")));
        TextButton mageTab = new TextButton("Pháp sư", game.skin(), "toggle");
        mageTab.setChecked("mage".equals(characterId));
        mageTab.addListener(action(() -> select("mage")));
        root.add(fighterTab).width(220f).height(44f).pad(4f);
        root.add(mageTab).width(220f).height(44f).pad(4f).row();

        var loaded = game.saves().load();
        var profile = loaded.data() == null ? null : loaded.data().profile;
        Stats stats = profile == null ? PlayableCharacterFactory.baseStats(characterId)
                : io.github.pyralis.economy.MetaStats.stats(characterId, profile);
        Table statPanel = new Table(game.skin());
        statPanel.setBackground(game.skin().getDrawable("slot"));
        statPanel.pad(18f);
        statPanel.top().left();
        statPanel.add(new Label(PlayableCharacterFactory.displayName(characterId) + " · Chỉ số + nâng vĩnh viễn", game.skin(), "gold"))
                .colspan(2).left().padBottom(8f).row();
        statPanel.add(new Label(PlayableCharacterFactory.attackStyle(characterId), game.skin(), "small"))
                .colspan(2).left().padBottom(10f).row();
        addStat(statPanel, "HP tối đa", Integer.toString(stats.getMaxHp()));
        addStat(statPanel, "Mana tối đa", Integer.toString(stats.getMaxMana()));
        addStat(statPanel, "Stamina tối đa", Integer.toString(stats.getMaxSta()));
        addStat(statPanel, "Sức tấn công", Integer.toString(stats.getBaseAttack()));
        addStat(statPanel, "Tốc chạy", formatDecimal(stats.getRunSpeed()) + " tile/giây");
        addStat(statPanel, "Tốc đánh", formatDecimal(stats.getAttackSpeed()) + " lần/giây");
        addStat(statPanel, "Tầm đánh", formatDecimal(stats.getAttackRange()) + " tile");
        addStat(statPanel, "Giáp / kháng phép",
                stats.getDefenseDamage() + " / " + stats.getDefenseMagic());
        addStat(statPanel, "Crit rate / sát thương",
                String.format(Locale.ROOT, "%.0f%% / %.0f%%", stats.getCritRate() * 100f,
                        stats.getCritMultiplier() * 100f));
        addStat(statPanel, "Hồi mana", formatDecimal(stats.getRecoveryMana()) + " /giây");
        addStat(statPanel, "Hồi stamina", stats.getRecoverySta() + " /giây");
        statPanel.add(new Label("Kỹ năng: " + PlayableCharacterFactory.skillName(characterId),
                game.skin(), "gold")).colspan(2).left().padTop(12f).padBottom(4f).row();
        String description = PlayableCharacterFactory.skillDescription(characterId);
        if (profile != null) {
            float coefficient = ("fighter".equals(characterId) ? 1.8f : 2f) * io.github.pyralis.economy.MetaStats.skillMultiplier(characterId, profile);
            description = description.replace("fighter".equals(characterId) ? "1,8×" : "2×", coefficient(coefficient));
        }
        Label skillDescription = new Label(description,
                game.skin(), "small");
        skillDescription.setWrap(true);
        statPanel.add(skillDescription).colspan(2).width(380f).left().row();

        Table upgradePanel = new Table(game.skin());
        upgradePanel.setBackground(game.skin().getDrawable("slot"));
        upgradePanel.pad(18f);
        upgradePanel.top().left();
        upgradePanel.add(new Label("Nâng cấp vĩnh viễn", game.skin(), "gold"))
                .left().padBottom(4f).row();
        upgradePanel.add(new Label(profile == null ? loaded.messageVi() : "Mảnh Hồn đã lưu: " + profile.soulBalance,
                game.skin(), "gold")).left().padBottom(10f).row();
        for (var track : io.github.pyralis.economy.EconomyCatalog.Track.values()) addUpgrade(upgradePanel, track, profile);
        Label status = new Label(message.isEmpty() ? "Mỗi mục tối đa 3 bậc. Chỉ mua tại menu chính." : message, game.skin(), "small");
        status.setWrap(true); upgradePanel.add(status).width(635).left().padTop(8).row();

        root.add(statPanel).width(440f).height(480f).pad(8f).top();
        root.add(upgradePanel).width(700f).height(480f).pad(8f).top().row();

        TextButton back = new TextButton("Quay lại menu", game.skin(), "small");
        back.addListener(action(() -> game.showMainMenu("")));
        root.add(back).colspan(2).width(220f).height(42f).padTop(6f);
    }

    private void select(String selectedClass) {
        if (!characterId.equals(selectedClass)) {
            characterId = selectedClass;
            rebuild();
        }
    }

    private void addStat(Table table, String name, String value) {
        table.add(new Label(name, game.skin(), "small")).left().width(180f).height(24f);
        table.add(new Label(value, game.skin(), "small")).left().width(200f).height(24f).row();
    }

    private static String formatDecimal(float value) {
        String text = String.format(Locale.ROOT, "%.2f", value);
        while (text.endsWith("0")) text = text.substring(0, text.length() - 1);
        if (text.endsWith(".")) text = text.substring(0, text.length() - 1);
        return text.replace('.', ',');
    }

    private static String coefficient(float value) {
        return String.format(Locale.ROOT, "%.2f×", value).replace('.', ',');
    }

    private void addUpgrade(Table panel, io.github.pyralis.economy.EconomyCatalog.Track track,
                            io.github.pyralis.persistence.SaveDtos.ProfileDto profile) {
        var catalog = io.github.pyralis.economy.EconomyData.catalog();
        int rank = profile == null ? 0 : profile.upgrades.get(characterId).rank(track);
        String name = switch (track) { case HP -> "HP tối đa"; case POWER -> "Sức tấn công"; case MANA -> "Mana tối đa"; case SKILL_DAMAGE -> "Sát thương skill"; };
        float base = switch (track) { case HP -> PlayableCharacterFactory.baseStats(characterId).getMaxHp();
            case POWER -> PlayableCharacterFactory.baseStats(characterId).getBaseAttack();
            case MANA -> PlayableCharacterFactory.baseStats(characterId).getMaxMana(); case SKILL_DAMAGE -> 1f; };
        float current = base + catalog.bonus(track) * rank;
        float next = base + catalog.bonus(track) * Math.min(3, rank + 1);
        String values = track == io.github.pyralis.economy.EconomyCatalog.Track.SKILL_DAMAGE
                ? coefficient(current) + " -> " + coefficient(next) : Math.round(current) + " -> " + Math.round(next);
        int price = rank >= 3 ? 0 : catalog.price(track, rank);
        Table row = new Table(game.skin()); row.setBackground(game.skin().getDrawable("slot")); row.pad(8, 12, 8, 12);
        row.add(new Label(name, game.skin(), "small")).width(165).left();
        row.add(new Label(profile == null ? "— / 3" : rank + " / 3", game.skin(), "small")).width(65);
        row.add(new Label(values, game.skin(), "gold")).width(155).left();
        row.add(new Label(rank >= 3 ? "Tối đa" : price + " Soul", game.skin(), "small")).width(82);
        TextButton buy = new TextButton("Nâng", game.skin(), "small");
        buy.setName("upgrade-" + track.name());
        buy.setDisabled(profile == null || rank >= 3 || profile.soulBalance < price);
        buy.addListener(action(() -> {
            buy.setDisabled(true);
            var result = new io.github.pyralis.economy.UpgradeService(game.saves(), () -> game.getScreen() == this).purchase(characterId, track, rank);
            game.audio().ui(result.success() ? "shop-buy" : "ui-denied");
            message = result.success() ? "Đã nâng " + name + "." : result.messageVi();
            com.badlogic.gdx.Gdx.app.postRunnable(this::rebuild);
        }));
        row.add(buy).width(76).height(36);
        panel.add(row).width(650).height(66).padBottom(7).row();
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