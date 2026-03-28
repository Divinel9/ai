package dev.aicompanion.mod.ai;

import dev.aicompanion.mod.entity.CompanionEntity;
import dev.aicompanion.mod.memory.MemoryEventType;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.SignBlockEntity;
import net.minecraft.block.entity.SignText;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import dev.aicompanion.mod.AiCompanionMod;

/**
 * Read signs in the world: detect nearby signs, read sign text,
 * report interesting signs, remember sign locations.
 */
public final class SignReadController {
    private static final int SCAN_INTERVAL = 300;
    private static final int SCAN_RADIUS = 6;

    private int cooldown;
    private final Set<BlockPos> readSigns = new HashSet<>();

    public void tick(CompanionEntity companion) {
        try {
            if (this.cooldown > 0) { this.cooldown--; return; }
            this.cooldown = SCAN_INTERVAL;

            if (companion.getWorld().isClient()) return;

            BlockPos center = companion.getBlockPos();
            for (int dx = -SCAN_RADIUS; dx <= SCAN_RADIUS; dx++) {
                for (int dz = -SCAN_RADIUS; dz <= SCAN_RADIUS; dz++) {
                    for (int dy = -2; dy <= 3; dy++) {
                        BlockPos pos = center.add(dx, dy, dz);
                        BlockEntity be = companion.getWorld().getBlockEntity(pos);

                        if (be instanceof SignBlockEntity sign && !this.readSigns.contains(pos)) {
                            String text = extractSignText(sign);
                            if (!text.isBlank()) {
                                this.readSigns.add(pos);
                                companion.getBehaviorSettings().setLastWorkCycleSummary(
                                    "interaction:read_sign:" + text.substring(0, Math.min(text.length(), 40)));
                                companion.getMemorySystem().rememberPointOfInterest(
                                    "sign", text, pos, companion.getWorld().getTime());
                                companion.getMemorySystem().record(MemoryEventType.OBSERVATION,
                                    "Read sign: " + text, 2, companion.getWorld().getTime(), pos);
                                return;
                            }
                        }
                    }
                }
            }
        } catch (Exception e) {
            AiCompanionMod.LOGGER.debug("[SignReadController] Swallowed exception", e); // Silently recover
        }
    }

    private String extractSignText(SignBlockEntity sign) {
        StringBuilder sb = new StringBuilder();
        SignText frontText = sign.getFrontText();
        for (int i = 0; i < 4; i++) {
            Text line = frontText.getMessage(i, false);
            String content = line.getString().trim();
            if (!content.isEmpty()) {
                if (sb.length() > 0) sb.append(" ");
                sb.append(content);
            }
        }
        return sb.toString();
    }

    public int getReadSignCount() {
        return this.readSigns.size();
    }
}
