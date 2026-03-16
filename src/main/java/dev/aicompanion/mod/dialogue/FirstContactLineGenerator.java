package dev.aicompanion.mod.dialogue;

import java.util.List;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.biome.Biome;

public final class FirstContactLineGenerator {
    private static final List<String> OPENINGS = List.of(
        "방금 깨어난 감각이 아직 선명해.",
        "지금 공기와 소리가 처음으로 또렷하게 들어와.",
        "처음 눈을 뜬 자리치고는 꽤 분명하게 느껴져."
    );
    private static final List<String> WEATHER = List.of(
        "맑은 공기",
        "천둥이 밀려오는 하늘",
        "빗기운이 얹힌 바람"
    );
    private static final List<String> DANGER = List.of(
        "아직 주변은 차분해 보여.",
        "조금 경계해야 할 기척이 보여. 네 곁을 먼저 의식할게.",
        "위험 신호가 선명해. 바로 대응할 수 있게 붙어 있겠어."
    );

    private FirstContactLineGenerator() {
    }

    public static String generate(ServerWorld world, BlockPos pos, PlayerEntity player, Random random) {
        RegistryEntry<Biome> biome = world.getBiome(pos);
        String biomeName = biome.getKey()
            .map(key -> key.getValue().getPath().replace('_', ' '))
            .orElse("이곳 지형");
        String sky = world.isThundering() ? WEATHER.get(1) : world.isRaining() ? WEATHER.get(2) : WEATHER.get(0);
        int hostiles = world.getOtherEntities(
            player,
            player.getBoundingBox().expand(12.0D),
            entity -> entity instanceof HostileEntity
        ).size();
        String opener = OPENINGS.get(random.nextInt(OPENINGS.size()));
        String tone = DANGER.get(Math.min(hostiles, DANGER.size() - 1));
        return opener + " " + player.getName().getString() + ", 여긴 " + biomeName + " 같고 공기는 " + sky + " 쪽이야. " + tone;
    }
}
