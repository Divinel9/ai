package dev.aicompanion.mod.nbt;

import dev.aicompanion.mod.AiCompanionMod;
import net.minecraft.nbt.NbtCompound;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;

/**
 * Compresses and decompresses large NBT data using GZip.
 * Useful for memory snapshots and other bulky data sections.
 */
public final class DataCompressionHelper {

    private static final String COMPRESSED_PREFIX = "GZ:";
    private static final int COMPRESSION_THRESHOLD = 512; // bytes

    private static long totalBytesCompressed;
    private static long totalBytesDecompressed;
    private static long totalBytesSaved;

    private DataCompressionHelper() {}

    /**
     * Compress a string value if it exceeds the threshold.
     *
     * @return compressed string with GZ: prefix, or original if below threshold
     */
    public static String compressIfNeeded(String data) {
        if (data == null || data.length() < COMPRESSION_THRESHOLD) {
            return data;
        }
        try {
            byte[] compressed = gzipCompress(data.getBytes(StandardCharsets.UTF_8));
            String encoded = java.util.Base64.getEncoder().encodeToString(compressed);
            long saved = data.length() - encoded.length() - COMPRESSED_PREFIX.length();
            if (saved > 0) {
                totalBytesCompressed += data.length();
                totalBytesSaved += saved;
                return COMPRESSED_PREFIX + encoded;
            }
            return data;
        } catch (Exception e) {
            AiCompanionMod.LOGGER.warn("DataCompressionHelper: compression failed, returning original", e);
            return data;
        }
    }

    /**
     * Decompress a string if it has the compressed prefix.
     */
    public static String decompressIfNeeded(String data) {
        if (data == null || !data.startsWith(COMPRESSED_PREFIX)) {
            return data;
        }
        try {
            String encoded = data.substring(COMPRESSED_PREFIX.length());
            byte[] compressed = java.util.Base64.getDecoder().decode(encoded);
            byte[] decompressed = gzipDecompress(compressed);
            totalBytesDecompressed += decompressed.length;
            return new String(decompressed, StandardCharsets.UTF_8);
        } catch (Exception e) {
            AiCompanionMod.LOGGER.warn("DataCompressionHelper: decompression failed, returning raw", e);
            return data;
        }
    }

    /**
     * Compress an NBT string field in-place if it exceeds the threshold.
     *
     * @return 0 on success or no-op, 1 on error
     */
    public static int compressField(NbtCompound nbt, String key) {
        if (nbt == null || !nbt.contains(key)) {
            return 0;
        }
        try {
            String value = nbt.getString(key);
            String compressed = compressIfNeeded(value);
            nbt.putString(key, compressed);
            return 0;
        } catch (Exception e) {
            AiCompanionMod.LOGGER.warn("DataCompressionHelper: field compression failed for '{}'", key, e);
            return 1;
        }
    }

    /**
     * Decompress an NBT string field in-place.
     *
     * @return 0 on success or no-op, 1 on error
     */
    public static int decompressField(NbtCompound nbt, String key) {
        if (nbt == null || !nbt.contains(key)) {
            return 0;
        }
        try {
            String value = nbt.getString(key);
            String decompressed = decompressIfNeeded(value);
            nbt.putString(key, decompressed);
            return 0;
        } catch (Exception e) {
            AiCompanionMod.LOGGER.warn("DataCompressionHelper: field decompression failed for '{}'", key, e);
            return 1;
        }
    }

    /**
     * Estimate the byte size of an NBT compound's string representation.
     */
    public static int estimateSize(NbtCompound nbt) {
        if (nbt == null) {
            return 0;
        }
        try {
            return nbt.toString().getBytes(StandardCharsets.UTF_8).length;
        } catch (Exception e) {
            return 0;
        }
    }

    /**
     * Check if a string is compressed.
     */
    public static boolean isCompressed(String data) {
        return data != null && data.startsWith(COMPRESSED_PREFIX);
    }

    public static long totalBytesCompressed() {
        return totalBytesCompressed;
    }

    public static long totalBytesSaved() {
        return totalBytesSaved;
    }

    private static byte[] gzipCompress(byte[] data) throws Exception {
        ByteArrayOutputStream bos = new ByteArrayOutputStream(data.length);
        try (GZIPOutputStream gzip = new GZIPOutputStream(bos)) {
            gzip.write(data);
        }
        return bos.toByteArray();
    }

    private static byte[] gzipDecompress(byte[] data) throws Exception {
        ByteArrayInputStream bis = new ByteArrayInputStream(data);
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        try (GZIPInputStream gzip = new GZIPInputStream(bis)) {
            byte[] buffer = new byte[1024];
            int len;
            while ((len = gzip.read(buffer)) != -1) {
                bos.write(buffer, 0, len);
            }
        }
        return bos.toByteArray();
    }
}
