package dev.aicompanion.mod.gather;

final class AnimalExoticHandler {
    static final int EXOTIC_ANIMAL_TYPES = 8;

    String handleExoticAnimal(String animalType) {
        String normalized = animalType == null || animalType.isBlank()
            ? "animal"
            : animalType.toLowerCase(java.util.Locale.ROOT);
        String strategy = switch (normalized) {
            case "parrot" -> "perch_monitor";
            case "panda" -> "bamboo_supply";
            case "turtle" -> "shore_guard";
            case "fox" -> "night_enclosure";
            case "bee" -> "flower_route";
            case "axolotl" -> "water_tank";
            case "camel" -> "desert_patrol";
            case "frog" -> "swamp_rotation";
            default -> "observe";
        };
        return "animal:exotic:type=" + normalized + ":strategy=" + strategy;
    }
}
