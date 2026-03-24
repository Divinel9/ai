package dev.aicompanion.mod.ai;
import dev.aicompanion.mod.entity.CompanionEntity;
import net.minecraft.world.World;
public final class NetherDetector {
    private static final int INTERVAL = 200;
    private boolean inNether;
    private int cooldown;
    public void tick(CompanionEntity companion) {
        if (this.cooldown > 0) { this.cooldown--; return; }
        this.cooldown = INTERVAL;
        boolean nether = companion.getWorld().getRegistryKey() == World.NETHER;
        if (nether && !this.inNether) {
            companion.getBehaviorSettings().setLastWorkCycleSummary("dimension:entered_nether");
            this.inNether = true;
        } else if (!nether && this.inNether) {
            companion.getBehaviorSettings().setLastWorkCycleSummary("dimension:left_nether");
            this.inNether = false;
        }
    }
}
