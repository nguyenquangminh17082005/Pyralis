package io.github.pyralis.presentation;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.Texture.TextureFilter;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.badlogic.gdx.scenes.scene2d.utils.ChangeListener;
import com.badlogic.gdx.scenes.scene2d.utils.TextureRegionDrawable;
import io.github.pyralis.PyralisGame;
import io.github.pyralis.model.PlayableCharacterFactory;

/** Class selection screen using the normalized player sprite sheets. */
public final class CharacterSelectScreen extends UiScreen {
    private Texture fighterTexture;
    private Texture mageTexture;

    public CharacterSelectScreen(PyralisGame game, String message) {
        super(game);
        fighterTexture = loadCharacterTexture("fighter");
        mageTexture = loadCharacterTexture("mage");
        build(message);
    }

    private Texture loadCharacterTexture(String id) {
        Texture texture = new Texture(game.asset("textures/characters/" + id + ".png"));
        texture.setFilter(TextureFilter.Nearest, TextureFilter.Nearest);
        return texture;
    }

    private void build(String message) {
        Table root = new Table();
        root.setFillParent(true);
        stage.addActor(root);

        Label title = new Label("Chọn nhân vật", game.skin(), "title");
        root.add(title).colspan(2).padBottom(6f).row();
        root.add(new Label("Mỗi class có bộ chỉ số và kỹ năng riêng.", game.skin(), "small"))
                .colspan(2).padBottom(18f).row();

        root.add(characterCard("fighter", fighterTexture,
                "Cận chiến · sát thương vật lý", "Trảm Tro",
                PlayableCharacterFactory.skillDescription("fighter")))
                .width(440f).height(470f).pad(12f);
        root.add(characterCard("mage", mageTexture,
                "Tầm xa · sát thương phép", "Mũi Lửa Khởi Nguyên",
                PlayableCharacterFactory.skillDescription("mage")))
                .width(440f).height(470f).pad(12f).row();

        if (message != null && !message.isBlank()) {
            Label status = new Label(message, game.skin(), "small");
            status.setWrap(true);
            root.add(status).colspan(2).width(900f).padTop(8f).row();
        }

        TextButton back = new TextButton("Quay lại menu", game.skin(), "small");
        back.addListener(action(() -> game.showMainMenu("")));
        root.add(back).colspan(2).width(220f).height(42f).padTop(10f);
    }

    private Table characterCard(String classId, Texture texture, String style,
                                String skillName, String skillDescription) {
        Table card = new Table(game.skin());
        card.setBackground(game.skin().getDrawable("slot"));
        card.pad(18f);
        card.defaults().center();
        card.add(new Label(PlayableCharacterFactory.displayName(classId), game.skin(), "gold"))
                .padBottom(6f).row();
        TextureRegion region = new TextureRegion(texture, 0, 0, 64, 64);
        card.add(new Image(new TextureRegionDrawable(region))).size(176f).padBottom(6f).row();
        card.add(new Label(style, game.skin(), "small")).padBottom(10f).row();
        card.add(new Label("Kỹ năng: " + skillName, game.skin(), "default")).padBottom(4f).row();
        Label description = new Label(skillDescription, game.skin(), "small");
        description.setWrap(true);
        card.add(description).width(370f).height(78f).padBottom(12f).row();

        TextButton choose = new TextButton("Chọn và bắt đầu", game.skin());
        choose.addListener(action(() -> game.startNewCampaign(classId)));
        card.add(choose).width(280f).height(48f);
        return card;
    }

    private static ChangeListener action(Runnable callback) {
        return new ChangeListener() {
            @Override
            public void changed(ChangeEvent event, Actor actor) {
                callback.run();
            }
        };
    }

    @Override
    public void dispose() {
        super.dispose();
        if (fighterTexture != null) {
            fighterTexture.dispose();
            fighterTexture = null;
        }
        if (mageTexture != null) {
            mageTexture.dispose();
            mageTexture = null;
        }
    }
}
