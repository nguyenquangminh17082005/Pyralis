package io.github.pyralis.combat;

import com.badlogic.gdx.math.Vector2;
import io.github.pyralis.model.CombatEntity;
import io.github.pyralis.model.Position;
import io.github.pyralis.world.CollisionWorld;
import io.github.pyralis.world.WorldPoint;

/** Explicit adapter for B's current two float-array previews; replace when request B #2 lands. */
public final class LegacySkillPreviewAdapter {
    private LegacySkillPreviewAdapter() {}
    public static SkillPreviewSnapshot read(Skill skill, CombatEntity player, WorldPoint aim,
                                             float simulationTime, CollisionWorld collision) {
        Vector2 origin = new Vector2(player.getPosition().getX(), player.getPosition().getY());
        Vector2 direction = new Vector2(aim.x(), aim.y()).sub(origin);
        if (direction.isZero(0.0001f)) direction.set(1, 0);
        direction.nor();
        Object raw = skill.getPreview(new CombatContext(simulationTime), new Position(direction.x, direction.y));
        if (!(raw instanceof float[] values) || values.length != 2 || values[0] <= 0) {
            throw new IllegalArgumentException("Unsupported legacy skill preview");
        }
        boolean cone = skill instanceof ConeSlashSkill;
        if (!cone && !(skill instanceof ProjectileSkill)) throw new IllegalArgumentException("Unknown legacy skill");
        float radius = cone ? 0f : values[1];
        Vector2 end = new Vector2(direction).scl(values[0]).add(origin);
        var wall = collision.castSegment(origin, end, radius);
        if (wall.isPresent()) end.set(wall.get().x(), wall.get().y());
        return new SkillPreviewSnapshot(cone ? SkillPreviewSnapshot.Shape.CONE : SkillPreviewSnapshot.Shape.LINE,
                new WorldPoint(origin.x, origin.y), new WorldPoint(end.x, end.y), direction.angleDeg(),
                values[0], radius, cone ? values[1] : 0, wall.isPresent());
    }
}
