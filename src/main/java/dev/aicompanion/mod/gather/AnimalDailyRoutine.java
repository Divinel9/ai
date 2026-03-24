package dev.aicompanion.mod.gather;

import java.util.ArrayList;
import java.util.List;

final class AnimalDailyRoutine {
    static final int ROUTINE_TASKS_PER_DAY = 6;

    List<String> generateDailyRoutine(List<String> penIds, long currentTick) {
        List<String> routine = new ArrayList<>();
        List<String> pens = penIds == null || penIds.isEmpty() ? List.of("primary") : penIds;
        long bucket = Math.floorMod(currentTick, 24000L) / 4000L;
        routine.add("feed:" + pens.getFirst());
        routine.add("collect:" + pens.get((int) Math.min(pens.size() - 1, bucket % pens.size())));
        routine.add("inspect:" + pens.getFirst());
        routine.add("clean:" + pens.get((int) Math.min(pens.size() - 1, (bucket + 1) % pens.size())));
        routine.add("breed:" + pens.getFirst());
        routine.add("report:all");
        return routine.subList(0, ROUTINE_TASKS_PER_DAY);
    }

    String emitCode(List<String> routine) {
        int size = routine == null ? 0 : routine.size();
        String first = size == 0 ? "none" : routine.getFirst();
        return "animal:routine:tasks=" + size + ":first=" + first;
    }
}
