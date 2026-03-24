package dev.aicompanion.mod.task.observation;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.item.Item;
import net.minecraft.item.Items;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtList;
import net.minecraft.nbt.NbtString;
import net.minecraft.registry.Registries;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;

public final class ObservationNbtSerializer {
    public NbtCompound serialize(ObservationToSkillConverter converter) {
        NbtCompound root = new NbtCompound();
        if (converter == null) {
            return root;
        }
        NbtList history = new NbtList();
        for (ObservationToSkillConverter.ObservationRecord record : converter.observationHistory()) {
            NbtCompound entry = new NbtCompound();
            entry.putString("Pattern", record.pattern().name());
            entry.putLong("ObservedAt", record.observedAt());
            entry.putDouble("Quality", record.quality());
            entry.putString("SkillName", record.skillName());
            entry.put("Actions", serializeActions(record.actions()));
            history.add(entry);
        }
        NbtList events = new NbtList();
        for (ObservationToSkillConverter.ObservationEventRecord event : converter.events()) {
            NbtCompound entry = new NbtCompound();
            entry.putString("Event", event.event().name());
            entry.putString("Code", event.code());
            entry.putLong("Timestamp", event.timestamp());
            events.add(entry);
        }
        root.put("History", history);
        root.put("Events", events);
        root.put("GeneratedSkills", serializeStrings(converter.generatedSkills()));
        root.putLong("FirstObservedAt", converter.firstObservedAt());
        root.putString("LastStatus", converter.lastStatus());
        return root;
    }

    public void deserialize(NbtCompound nbt, ObservationToSkillConverter converter) {
        if (nbt == null || converter == null) {
            return;
        }
        List<ObservationToSkillConverter.ObservationRecord> history = new ArrayList<>();
        NbtList historyList = nbt.getList("History", NbtElement.COMPOUND_TYPE);
        for (int index = 0; index < historyList.size(); index++) {
            NbtCompound entry = historyList.getCompound(index);
            ObservationToSkillConverter.PatternType pattern;
            try {
                pattern = ObservationToSkillConverter.PatternType.valueOf(entry.getString("Pattern"));
            } catch (RuntimeException exception) {
                pattern = ObservationToSkillConverter.PatternType.NONE;
            }
            history.add(new ObservationToSkillConverter.ObservationRecord(
                pattern,
                deserializeActions(entry.getList("Actions", NbtElement.COMPOUND_TYPE)),
                entry.getLong("ObservedAt"),
                entry.getDouble("Quality"),
                entry.getString("SkillName")
            ));
        }
        List<ObservationToSkillConverter.ObservationEventRecord> events = new ArrayList<>();
        NbtList eventList = nbt.getList("Events", NbtElement.COMPOUND_TYPE);
        for (int index = 0; index < eventList.size(); index++) {
            NbtCompound entry = eventList.getCompound(index);
            ObservationToSkillConverter.ObservationEvent event;
            try {
                event = ObservationToSkillConverter.ObservationEvent.valueOf(entry.getString("Event"));
            } catch (RuntimeException exception) {
                event = ObservationToSkillConverter.ObservationEvent.OBSERVATION_DISCARDED;
            }
            events.add(new ObservationToSkillConverter.ObservationEventRecord(event, entry.getString("Code"), entry.getLong("Timestamp")));
        }
        converter.restoreState(
            history,
            events,
            new LinkedHashSet<>(deserializeStrings(nbt.getList("GeneratedSkills", NbtElement.STRING_TYPE))),
            nbt.getLong("FirstObservedAt"),
            nbt.getString("LastStatus")
        );
    }

    private static NbtList serializeActions(List<PlayerAction> actions) {
        NbtList list = new NbtList();
        if (actions == null) {
            return list;
        }
        for (PlayerAction action : actions) {
            NbtCompound entry = new NbtCompound();
            entry.putString("Type", action.type().name());
            entry.putLong("Pos", action.position().asLong());
            entry.putString("Item", action.item() == null ? "" : Registries.ITEM.getId(action.item()).toString());
            entry.putLong("Timestamp", action.timestamp());
            list.add(entry);
        }
        return list;
    }

    private static List<PlayerAction> deserializeActions(NbtList list) {
        List<PlayerAction> actions = new ArrayList<>();
        for (int index = 0; index < list.size(); index++) {
            NbtCompound entry = list.getCompound(index);
            PlayerAction.ActionType type;
            try {
                type = PlayerAction.ActionType.valueOf(entry.getString("Type"));
            } catch (RuntimeException exception) {
                type = PlayerAction.ActionType.MOVE;
            }
            Identifier itemId = Identifier.tryParse(entry.getString("Item"));
            Item item = itemId != null && Registries.ITEM.containsId(itemId) ? Registries.ITEM.get(itemId) : Items.AIR;
            actions.add(new PlayerAction(type, BlockPos.fromLong(entry.getLong("Pos")), item == Items.AIR ? null : item, null, entry.getLong("Timestamp")));
        }
        return List.copyOf(actions);
    }

    private static NbtList serializeStrings(Set<String> values) {
        NbtList list = new NbtList();
        if (values == null) {
            return list;
        }
        for (String value : values) {
            if (value != null && !value.isBlank()) {
                list.add(NbtString.of(value));
            }
        }
        return list;
    }

    private static List<String> deserializeStrings(NbtList list) {
        List<String> values = new ArrayList<>();
        for (int index = 0; index < list.size(); index++) {
            values.add(list.getString(index));
        }
        return List.copyOf(values);
    }
}
