package dev.aicompanion.mod.gather;

final class InvestmentPortfolio {
    static final double EQUIPMENT_RATIO = 0.3D;
    static final double MATERIAL_RATIO = 0.4D;
    static final double RESERVE_RATIO = 0.3D;

    record InvestmentPlan(int equipment, int materials, int reserve) {}

    InvestmentPlan allocate(int totalEmeralds) {
        if (totalEmeralds <= 0) {
            return new InvestmentPlan(0, 0, 0);
        }
        int equipment = (int) Math.floor(totalEmeralds * EQUIPMENT_RATIO);
        int materials = (int) Math.floor(totalEmeralds * MATERIAL_RATIO);
        int reserve = Math.max(0, totalEmeralds - equipment - materials);
        return new InvestmentPlan(equipment, materials, reserve);
    }

    String emitCode(InvestmentPlan plan) {
        if (plan == null) {
            return "trade:investment:equip=0:materials=0:reserve=0";
        }
        return "trade:investment:equip=" + plan.equipment()
            + ":materials=" + plan.materials()
            + ":reserve=" + plan.reserve();
    }
}
