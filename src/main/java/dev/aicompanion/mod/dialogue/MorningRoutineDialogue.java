package dev.aicompanion.mod.dialogue;

public final class MorningRoutineDialogue {
    public RoutineLine plan(boolean breakfastReady, boolean weatherClear, boolean choresQueued) {
        String focus = breakfastReady ? "start_strong" : choresQueued ? "task_list" : weatherClear ? "outside" : "indoors";
        String message = "dialogue:morning_routine:focus=" + focus;
        return new RoutineLine(message, focus, choresQueued);
    }

    public record RoutineLine(String message, String focus, boolean choresQueued) {
    }
}
