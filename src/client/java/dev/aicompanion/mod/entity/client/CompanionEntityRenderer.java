package dev.aicompanion.mod.entity.client;

import dev.aicompanion.mod.AiCompanionMod;
import dev.aicompanion.mod.entity.CompanionEntity;
import net.minecraft.client.render.entity.BipedEntityRenderer;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.render.entity.feature.ArmorFeatureRenderer;
import net.minecraft.client.render.entity.model.BipedEntityModel;
import net.minecraft.client.render.entity.model.EntityModelLayers;
import net.minecraft.client.render.entity.state.BipedEntityRenderState;
import net.minecraft.util.Identifier;

/**
 * Renders the AI companion as a humanoid entity using the standard player model.
 * <p>
 * The base {@link BipedEntityRenderer} constructor already registers
 * {@code HeadFeatureRenderer}, {@code ElytraFeatureRenderer} and
 * {@code HeldItemFeatureRenderer}.  This subclass adds
 * {@link ArmorFeatureRenderer} so that equipped armor is visible, and
 * points {@link #getTexture} at the dedicated companion skin texture.
 */
public final class CompanionEntityRenderer
        extends BipedEntityRenderer<CompanionEntity, BipedEntityRenderState, BipedEntityModel<BipedEntityRenderState>> {

    private static final Identifier TEXTURE =
            Identifier.of(AiCompanionMod.MOD_ID, "textures/entity/companion.png");

    public CompanionEntityRenderer(EntityRendererFactory.Context context) {
        super(context, new BipedEntityModel<>(context.getPart(EntityModelLayers.PLAYER)), 0.5F);

        // Armor layers – uses the same inner/outer model layers that players use.
        this.addFeature(new ArmorFeatureRenderer<>(
                this,
                new BipedEntityModel<>(context.getPart(EntityModelLayers.PLAYER_INNER_ARMOR)),
                new BipedEntityModel<>(context.getPart(EntityModelLayers.PLAYER_OUTER_ARMOR)),
                context.getEquipmentRenderer()));
    }

    @Override
    public BipedEntityRenderState createRenderState() {
        return new BipedEntityRenderState();
    }

    @Override
    public void updateRenderState(CompanionEntity entity, BipedEntityRenderState state, float tickDelta) {
        super.updateRenderState(entity, state, tickDelta);
    }

    @Override
    public Identifier getTexture(BipedEntityRenderState state) {
        return TEXTURE;
    }
}
