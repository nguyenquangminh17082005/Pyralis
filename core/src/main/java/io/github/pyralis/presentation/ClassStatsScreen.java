package io.github.pyralis.presentation;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import io.github.pyralis.PyralisGame;
import io.github.pyralis.model.PlayableCharacterFactory;
import io.github.pyralis.model.Stats;

/** Read-only E1 layout for class stats and the four planned permanent upgrade tracks. */
public final class ClassStatsScreen extends UiScreen {
    private String characterId;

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

        Stats stats = PlayableCharacterFactory.baseStats(characterId);
        Table statPanel = new Table(game.skin());
        statPanel.setBackground(game.skin().getDrawable("slot"));
        statPanel.pad(18f);
        statPanel.top().left();
        statPanel.add(new Label(PlayableCharacterFactory.displayName(characterId) + " · Chỉ số cơ bản", game.skin(), "gold"))
                .colspan(2).left().padBottom(8f).row();
        statPanel.add(new Label(PlayableCharacterFactory.attackStyle(characterId), game.skin(), "small"))
                .colspan(2).left().padBottom(10f).row();
        addStat(statPanel, "HP tối đa", Integer.toString(stats.getMaxHp()));
        addStat(statPanel, "Mana tối đa", Integer.toString(stats.getMaxMana()));
        addStat(statPanel, "Stamina tối đa", Integer.toString(stats.getMaxSta()));
        addStat(statPanel, "Sức tấn công", Integer.toString(stats.getBaseAttack()));
        addStat(statPanel, "Tốc chạy", String.format("%.1f tile/giây", stats.getRunSpeed()));
        addStat(statPanel, "Tốc đánh", String.format("%.1f lần/giây", stats.getAttackSpeed()));
        addStat(statPanel, "Tầm đánh", String.format("%.1f tile", stats.getAttackRange()));
        addStat(statPanel, "Giáp / kháng phép",
                stats.getDefenseDamage() + " / " + stats.getDefenseMagic());
        addStat(statPanel, "Crit rate / sát thương",
                String.format("%.0f%% / %.0f%%", stats.getCritRate() * 100f,
                        stats.getCritMultiplier() * 100f));
        addStat(statPanel, "Hồi mana", stats.getRecoveryMana() + " /giây");
        addStat(statPanel, "Hồi stamina", stats.getRecoverySta() + " /giây");
        statPanel.add(new Label("Kỹ năng: " + PlayableCharacterFactory.skillName(characterId),
                game.skin(), "gold")).colspan(2).left().padTop(12f).padBottom(4f).row();
        Label skillDescription = new Label(PlayableCharacterFactory.skillDescription(characterId),
                game.skin(), "small");
        skillDescription.setWrap(true);
        statPanel.add(skillDescription).colspan(2).width(380f).left().row();

        Table upgradePanel = new Table(game.skin());
        upgradePanel.setBackground(game.skin().getDrawable("slot"));
        upgradePanel.pad(18f);
        upgradePanel.top().left();
        upgradePanel.add(new Label("Nâng cấp vĩnh viễn", game.skin(), "gold"))
                .left().padBottom(4f).row();
        upgradePanel.add(new Label("Xem trước bậc đầu · Tiến trình riêng cho từng class",
                game.skin(), "small")).left().padBottom(10f).row();
        addUpgrade(upgradePanel, "HP tối đa", Integer.toString(stats.getMaxHp()),
                Integer.toString(stats.getMaxHp() + 5), 10);
        addUpgrade(upgradePanel, "Sức tấn công", Integer.toString(stats.getBaseAttack()),
                Integer.toString(stats.getBaseAttack() + 1), 10);
        addUpgrade(upgradePanel, "Mana tối đa", Integer.toString(stats.getMaxMana()),
                Integer.toString(stats.getMaxMana() + 5), 10);
        float baseSkillCoefficient = "fighter".equals(characterId) ? 1.8f : 2.0f;
        addUpgrade(upgradePanel, "Sát thương kỹ năng", coefficient(baseSkillCoefficient),
                coefficient(baseSkillCoefficient * 1.1f), 20);
        upgradePanel.add(new Label("Mỗi mục tối đa 3 bậc. Nâng cấp hiện chưa khả dụng.",
                game.skin(), "small")).left().padTop(7f).row();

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

    private static String coefficient(float value) {
        return String.format(java.util.Locale.ROOT, "%.2f×", value).replace('.', ',');
    }

    private void addUpgrade(Table panel, String name, String currentValue,
                            String nextValue, int nextRankPrice) {
        Table row = new Table(game.skin());
        row.setBackground(game.skin().getDrawable("slot"));
        row.pad(8f, 12f, 8f, 12f);
        row.add(new Label(name, game.skin(), "small")).width(185f).left();
        row.add(new Label("Bậc — / 3", game.skin(), "small")).width(84f).left();
        row.add(new Label(currentValue + " -> " + nextValue, game.skin(), "gold"))
                .width(160f).left();
        row.add(new Label(nextRankPrice + " Soul", game.skin(), "small")).width(70f).left();
        TextButton buy = new TextButton("Nâng", game.skin(), "small");
        buy.setDisabled(true);
        row.add(buy).width(76f).height(36f);
        panel.add(row).width(650f).height(66f).padBottom(7f).row();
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
