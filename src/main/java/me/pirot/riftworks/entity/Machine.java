package me.pirot.riftworks.entity;

import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.PlayState;
import software.bernie.geckolib.animation.RawAnimation;

import java.util.Map;

/**
 * GeckoLib animation wiring for everything mechanical, hostile or not. Every model has looping "idle"
 * and "walk" animations and a one-shot "attack"; classes add their own one-shot actions (see
 * {@link #actions()}), played with triggerAnim(ACTION, name).
 */
public interface Machine extends GeoEntity {
    String MAIN = "main";
    String ACTION = "action";
    RawAnimation IDLE = RawAnimation.begin().thenLoop("idle");
    RawAnimation WALK = RawAnimation.begin().thenLoop("walk");
    RawAnimation ATTACK = RawAnimation.begin().thenPlay("attack");

    /** One-shot animations besides "attack", by name. */
    default Map<String, RawAnimation> actions() {
        return Map.of();
    }

    @Override
    default void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, MAIN, 4,
                state -> state.setAndContinue(state.isMoving() ? WALK : IDLE)));
        AnimationController<Machine> action = new AnimationController<>(this, ACTION, 2, state -> PlayState.STOP);
        action.triggerableAnim("attack", ATTACK);
        actions().forEach(action::triggerableAnim);
        controllers.add(action);
    }
}
