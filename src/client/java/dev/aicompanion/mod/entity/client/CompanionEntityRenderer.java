package dev.aicompanion.mod.entity.client;

import dev.aicompanion.mod.AiCompanionMod;
import dev.aicompanion.mod.entity.CompanionEntity;
import net.minecraft.client.render.entity.BipedEntityRenderer;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.render.entity.feature.ArmorFeatureRenderer;
import net.minecraft.client.render.entity.model.BipedEntityModel;
import net.minecraft.client.render.entity.model.EntityModelLayers;
import net.minecraft.client.render.entity.state.BipedEntityRenderState;
import net.minecraft.item.BowItem;
import net.minecraft.item.CrossbowItem;
import net.minecraft.item.ItemStack;
import net.minecraft.item.MiningToolItem;
import net.minecraft.item.ShieldItem;
import net.minecraft.item.SwordItem;
import net.minecraft.util.Arm;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;

/**
 * Renders the AI companion as a humanoid entity using the standard player model.
 * <p>
 * The base {@link BipedEntityRenderer} constructor already registers
 * {@code HeadFeatureRenderer}, {@code ElytraFeatureRenderer} and
 * {@code HeldItemFeatureRenderer}.  This subclass adds
 * {@link ArmorFeatureRenderer} so that equipped armor is visible, and
 * points {@link #getTexture} at the dedicated companion skin texture.
 * <p>
 * Arm poses are set based on the companion's current actions:
 * <ul>
 *     <li>Mining/Attack: arm swing (handled by handSwingProgress via super)</li>
 *     <li>Eating: item use pose when food is active hand item</li>
 *     <li>Shield blocking: BLOCK pose on off-hand</li>
 *     <li>Bow/Crossbow: BOW_AND_ARROW / CROSSBOW_CHARGE / CROSSBOW_HOLD poses</li>
 * </ul>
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

        // Ensure held items are reflected in render state equipment stacks
        // (super already handles mainArm, handSwingProgress, isUsingItem, activeHand via
        //  updateBipedRenderState -> ArmedEntityRenderState.updateRenderState)
    }

    /**
     * Determines the arm pose for each arm based on the companion's held items and action state.
     * Called by the parent class during render state update for each arm.
     */
    @Override
    protected BipedEntityModel.ArmPose getArmPose(CompanionEntity companion, Arm arm) {
        // Determine which hand corresponds to this arm
        boolean isMainArm = arm == companion.getMainArm();
        ItemStack heldStack = isMainArm
                ? companion.getMainHandStack()
                : companion.getOffHandStack();
        Hand hand = isMainArm ? Hand.MAIN_HAND : Hand.OFF_HAND;

        if (heldStack.isEmpty()) {
            return BipedEntityModel.ArmPose.EMPTY;
        }

        // If the companion is actively using an item on this hand, determine pose by item type
        if (companion.isUsingItem() && companion.getActiveHand() == hand) {
            // Bow drawing pose
            if (heldStack.getItem() instanceof BowItem) {
                return BipedEntityModel.ArmPose.BOW_AND_ARROW;
            }
            // Crossbow charging pose
            if (heldStack.getItem() instanceof CrossbowItem) {
                return BipedEntityModel.ArmPose.CROSSBOW_CHARGE;
            }
            // Shield blocking pose
            if (heldStack.getItem() instanceof ShieldItem) {
                return BipedEntityModel.ArmPose.BLOCK;
            }
            // Eating / drinking / any other use action -> generic ITEM pose
            // (Minecraft renders eating animation when isUsingItem=true + itemUseTime > 0)
            return BipedEntityModel.ArmPose.ITEM;
        }

        // Loaded crossbow held (not actively charging) -> hold pose
        if (heldStack.getItem() instanceof CrossbowItem && CrossbowItem.isCharged(heldStack)) {
            return BipedEntityModel.ArmPose.CROSSBOW_HOLD;
        }

        // Default: item in hand
        return BipedEntityModel.ArmPose.ITEM;
    }

    @Override
    public Identifier getTexture(BipedEntityRenderState state) {
        return TEXTURE;
    }
}
