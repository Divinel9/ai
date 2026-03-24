package dev.aicompanion.mod.memory;

import net.minecraft.nbt.NbtCompound;

public final class MemoryExportImport {
    public ExportImportReport build(MemorySystem memorySystem) {
        if (memorySystem == null) {
            return new ExportImportReport(0, 0, "memory:export_import:keys=0:total=0");
        }
        NbtCompound exported = memorySystem.serializeAll();
        String statusCode = "memory:export_import:keys=" + exported.getKeys().size()
            + ":total=" + memorySystem.getTotalCount();
        return new ExportImportReport(exported.getKeys().size(), memorySystem.getTotalCount(), statusCode);
    }

    public record ExportImportReport(int keyCount, int totalCount, String statusCode) {
        public ExportImportReport {
            keyCount = Math.max(0, keyCount);
            totalCount = Math.max(0, totalCount);
            statusCode = statusCode == null || statusCode.isBlank()
                ? "memory:export_import:keys=0:total=0"
                : statusCode;
        }
    }
}
