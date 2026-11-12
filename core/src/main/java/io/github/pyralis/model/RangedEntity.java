package io.github.pyralis.model;

import io.github.pyralis.combat.ActionResult;
import io.github.pyralis.combat.CombatContext;

public abstract class RangedEntity extends CombatEntity{
    public RangedEntity(long id , Position position , Bounds hitbox , Stats baseStats ,
        Vitals vitals , Equipment equipment , Team team){
            super(id , position, hitbox , baseStats , vitals , equipment , team);
        }

    @Override
    public ActionResult tryBasicAttack(CombatContext context, Entity target){
        // để tạm ở đây làm sau
        return null ;
    }
}
