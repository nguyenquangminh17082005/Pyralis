package io.github.pyralis.model;
public class Fighter extends MeleeEntity {

    public Fighter(long id, Position position, Bounds hitbox, Stats baseStats,
                   Vitals vitals, Equipment equipment, Team team) {
        super(id, position, hitbox, baseStats, vitals, equipment, team);
    }
}
