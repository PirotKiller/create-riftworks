package me.pirot.riftworks.client;

import me.pirot.riftworks.Riftworks;
import me.pirot.riftworks.entity.Machine;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.world.entity.Mob;
import software.bernie.geckolib.model.DefaultedEntityGeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.renderer.layer.AutoGlowingGeoLayer;

/**
 * Renders a creature from its GeckoLib files, found by name:
 * geo/entity/NAME.geo.json, animations/entity/NAME.animation.json, textures/entity/NAME.png
 * and the emissive textures/entity/NAME_glowmask.png. The model's "head" bone follows where it looks.
 */
public class MachineRenderer<T extends Mob & Machine> extends GeoEntityRenderer<T> {
    public MachineRenderer(EntityRendererProvider.Context context, String name, float scale, float shadow) {
        super(context, new DefaultedEntityGeoModel<>(Riftworks.id(name), true));
        withScale(scale);
        shadowRadius = shadow;
        addRenderLayer(new AutoGlowingGeoLayer<>(this));
    }
}
