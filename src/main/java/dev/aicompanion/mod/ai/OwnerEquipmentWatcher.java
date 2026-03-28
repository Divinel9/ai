package dev.aicompanion.mod.ai;
import dev.aicompanion.mod.entity.CompanionEntity;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.server.network.ServerPlayerEntity;
public final class OwnerEquipmentWatcher {
    private static final int CHECK_INTERVAL = 400;
    private String lastMainhand = "";
    private int cooldown;
    public void tick(CompanionEntity companion) {
        if (this.cooldown > 0) { this.cooldown--; return; }
        this.cooldown = CHECK_INTERVAL;
        ServerPlayerEntity owner = companion.getOwnerPlayer();
        if (owner == null) return;
        net.minecraft.item.ItemStack equipped = owner.getEquippedStack(EquipmentSlot.MAINHAND);
        if (equipped == null || equipped.isEmpty()) return;
        String current = net.minecraft.registry.Registries.ITEM.getId(equipped.getItem()).getPath();
        if (!current.equals(this.lastMainhand) && !current.equals("air")) {
            companion.getBehaviorSettings().setLastWorkCycleSummary("observation:player_equipped:" + current);
            this.lastMainhand = current;
        }
    }
}
