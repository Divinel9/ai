package dev.aicompanion.mod.observation;

import java.util.List;

public record PathNetworkMapper(int paths, int intersections, int averageLength, String dominantMaterial) {
    public static PathNetworkMapper map(List<Integer> pathLengths, int intersections, List<String> pathMaterials) {
        List<Integer> safeLengths = pathLengths == null ? List.of() : List.copyOf(pathLengths);
        return new PathNetworkMapper(safeLengths.size(), Math.max(0, intersections), ObservationRound2Support.average(safeLengths), ObservationRound2Support.dominant(pathMaterials));
    }

    public String statusCode() {
        return "observation:path_network:paths=" + this.paths + ":intersections=" + this.intersections + ":avg_length=" + this.averageLength + ":material=" + this.dominantMaterial;
    }

    public String summary() {
        return "paths=" + this.paths + ",intersections=" + this.intersections;
    }
}
