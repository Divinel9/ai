package dev.aicompanion.mod.ai;

import dev.aicompanion.mod.entity.CompanionEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtList;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Evaluate decision trees for complex choices.
 * Tree of conditions to actions. Serializable to NBT.
 */
public final class DecisionTreeEvaluator {

    private static final String NBT_KEY = "DecisionTree";
    private static final String NBT_NODES = "Nodes";
    private static final int MAX_DEPTH = 10;

    private final List<DecisionNode> roots = new ArrayList<>();
    private String lastDecision = "";
    private long lastEvalTick;

    public String evaluate(CompanionEntity companion) {
        try {
            CompanionPerceptionSnapshot snapshot = companion.getPerceptionSnapshot();
            if (snapshot == null) {
                return "decision:no_snapshot";
            }

            for (DecisionNode root : this.roots) {
                Optional<String> result = evaluateNode(root, snapshot, 0);
                if (result.isPresent()) {
                    this.lastDecision = result.get();
                    this.lastEvalTick = companion.getWorld().getTime();
                    companion.getBehaviorSettings().setLastWorkCycleSummary("decision:" + this.lastDecision);
                    return this.lastDecision;
                }
            }

            return "decision:no_match";
        } catch (Exception e) {
            return "decision:error";
        }
    }

    private Optional<String> evaluateNode(DecisionNode node, CompanionPerceptionSnapshot snapshot, int depth) {
        if (depth >= MAX_DEPTH) {
            return Optional.empty();
        }

        if (!node.testCondition(snapshot)) {
            return Optional.empty();
        }

        if (node.isLeaf()) {
            return Optional.of(node.getAction());
        }

        List<DecisionNode> children = node.getChildren();
        if (children != null) {
            for (DecisionNode child : children) {
                Optional<String> result = evaluateNode(child, snapshot, depth + 1);
                if (result.isPresent()) {
                    return result;
                }
            }
        }

        return Optional.of(node.getAction());
    }

    public void addRoot(DecisionNode node) {
        this.roots.add(node);
    }

    public void clearRoots() {
        this.roots.clear();
    }

    public String getLastDecision() {
        return this.lastDecision;
    }

    public long getLastEvalTick() {
        return this.lastEvalTick;
    }

    public void addDefaultTree() {
        DecisionNode danger = new DecisionNode("danger_check", ConditionType.DANGER, "retreat");
        DecisionNode lowHealth = new DecisionNode("health_check", ConditionType.LOW_HEALTH, "heal");
        DecisionNode hungry = new DecisionNode("hunger_check", ConditionType.HUNGRY, "eat");
        DecisionNode night = new DecisionNode("night_check", ConditionType.NIGHT, "shelter");
        DecisionNode resources = new DecisionNode("resource_check", ConditionType.RESOURCES_NEARBY, "gather");
        DecisionNode defaultNode = new DecisionNode("default", ConditionType.ALWAYS, "idle");

        this.roots.add(danger);
        this.roots.add(lowHealth);
        this.roots.add(hungry);
        this.roots.add(night);
        this.roots.add(resources);
        this.roots.add(defaultNode);
    }

    public NbtCompound writeNbt() {
        NbtCompound nbt = new NbtCompound();
        NbtList list = new NbtList();
        for (DecisionNode root : this.roots) {
            list.add(root.writeNbt());
        }
        nbt.put(NBT_NODES, list);
        nbt.putString("LastDecision", this.lastDecision);
        nbt.putLong("LastEvalTick", this.lastEvalTick);
        return nbt;
    }

    public void readNbt(NbtCompound nbt) {
        this.roots.clear();
        this.lastDecision = nbt.getString("LastDecision");
        this.lastEvalTick = nbt.getLong("LastEvalTick");
        NbtList nodeList = nbt.getList(NBT_NODES, NbtElement.COMPOUND_TYPE);
        for (int i = 0; i < nodeList.size(); i++) {
            NbtCompound compound = nodeList.getCompound(i);
            this.roots.add(DecisionNode.fromNbt(compound));
        }
    }

    public enum ConditionType {
        DANGER,
        LOW_HEALTH,
        HUNGRY,
        NIGHT,
        RESOURCES_NEARBY,
        STORMY,
        OWNER_FAR,
        ALWAYS;

        public boolean test(CompanionPerceptionSnapshot snapshot) {
            return switch (this) {
                case DANGER -> snapshot.isDangerous();
                case LOW_HEALTH -> snapshot.isCompanionLowHealth();
                case HUNGRY -> snapshot.isCompanionHungry();
                case NIGHT -> snapshot.isNight();
                case RESOURCES_NEARBY -> snapshot.hasNearbyResources();
                case STORMY -> snapshot.isStormy();
                case OWNER_FAR -> snapshot.isOwnerFarAway();
                case ALWAYS -> true;
            };
        }
    }

    public static final class DecisionNode {
        private final String id;
        private final ConditionType condition;
        private final String action;
        private final List<DecisionNode> children = new ArrayList<>();

        public DecisionNode(String id, ConditionType condition, String action) {
            this.id = id;
            this.condition = condition;
            this.action = action;
        }

        public boolean testCondition(CompanionPerceptionSnapshot snapshot) {
            return this.condition.test(snapshot);
        }

        public boolean isLeaf() {
            return this.children.isEmpty();
        }

        public String getAction() {
            return this.action;
        }

        public List<DecisionNode> getChildren() {
            return this.children;
        }

        public void addChild(DecisionNode child) {
            this.children.add(child);
        }

        public NbtCompound writeNbt() {
            NbtCompound nbt = new NbtCompound();
            nbt.putString("Id", this.id);
            nbt.putString("Condition", this.condition.name());
            nbt.putString("Action", this.action);
            NbtList childList = new NbtList();
            for (DecisionNode child : this.children) {
                childList.add(child.writeNbt());
            }
            nbt.put("Children", childList);
            return nbt;
        }

        public static DecisionNode fromNbt(NbtCompound nbt) {
            String id = nbt.getString("Id");
            String condStr = nbt.getString("Condition");
            String action = nbt.getString("Action");
            if (id.isEmpty()) id = "unknown";
            if (condStr.isEmpty()) condStr = "ALWAYS";
            if (action.isEmpty()) action = "idle";
            ConditionType cond;
            try {
                cond = ConditionType.valueOf(condStr);
            } catch (IllegalArgumentException e) {
                cond = ConditionType.ALWAYS;
            }
            DecisionNode node = new DecisionNode(id, cond, action);
            NbtList childList = nbt.getList("Children", NbtElement.COMPOUND_TYPE);
            for (int i = 0; i < childList.size(); i++) {
                NbtCompound compound = childList.getCompound(i);
                node.addChild(fromNbt(compound));
            }
            return node;
        }
    }
}
