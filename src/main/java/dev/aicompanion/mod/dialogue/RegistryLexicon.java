package dev.aicompanion.mod.dialogue;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Registry-driven lexicon: maps Korean/English synonyms → canonical Minecraft IDs.
 * To support a new mob, block, or item, add entries here only — no other code changes needed.
 *
 * Insertion order matters: more specific (longer) synonyms must appear before
 * shorter ones that are substrings of them (e.g. "짙은 참나무" before "참나무").
 */
public final class RegistryLexicon {

    private static final Map<String, String> ENTITY = new LinkedHashMap<>();
    private static final Map<String, String> BLOCK   = new LinkedHashMap<>();
    private static final Map<String, String> ITEM    = new LinkedHashMap<>();
    private static final Map<String, String> INTERACTABLE = new LinkedHashMap<>();
    private static final Map<String, String> ENTITY_FAMILY = new LinkedHashMap<>();
    private static final String[] PAUSE_TASK_MARKERS = {"잠깐 멈춰", "잠깐 멈춰줘", "잠깐만 멈춰", "잠시 멈춰", "멈춰", "보류", "일시정지", "pause task"};
    private static final String[] RESUME_TASK_MARKERS = {"이어서 해", "이어서", "계속 해줘", "계속 해", "계속해", "다시 시작", "다시 이어", "재개", "resume task"};
    private static final String[] TIME_SOON_MARKERS = {"조금 후", "좀 있다가", "조금 있다가", "이따가", "좀 이따", "있다가"};
    private static final String[] TIME_LATER_MARKERS = {"나중에", "이따", "뒤에", "여유 있을 때"};
    private static final String[] TIME_NOW_MARKERS = {"지금 당장", "지금 해", "지금해", "지금 바로", "바로 해", "당장 해"};
    private static final String[] TIME_WAIT_MOMENT_MARKERS = {"잠깐만", "잠깐", "잠시만", "잠시"};
    private static final String[] TIME_CONTINUE_MARKERS = {"계속", "계속해", "계속 해", "이어서", "재개", "쭉"};
    // NOTE: 인텐트 감지 키워드는 여기 넣지 마세요!
    // → dialogue/UrgencyExtractor, SentenceTypeDetector, ExclamationFilter 등에 넣으세요.
    // 자세한 규칙: coordination/RULE_REGISTRY_LEXICON.md

    static {
        // ── Hostile mobs (specific before generic) ───────────────────────────
        entity("wither_skeleton",  "위더 스켈레톤", "wither skeleton");
        entity("cave_spider",      "동굴 거미", "cave spider");
        entity("spider",           "거미", "거미 기수", "spider", "spider jockey");
        entity("skeleton",         "스켈레톤", "해골", "skeleton");
        entity("zombie_villager",  "좀비 주민", "zombie villager");
        entity("zombie",           "좀비", "zombie");
        entity("creeper",          "크리퍼", "creeper");
        entity("witch",            "마녀", "witch");
        entity("enderman",         "엔더맨", "enderman");
        entity("slime",            "슬라임", "slime");
        entity("magma_cube",       "마그마 큐브", "magma cube");
        entity("blaze",            "블레이즈", "blaze");
        entity("ghast",            "가스트", "ghast");
        entity("drowned",          "익사체", "drowned");
        entity("phantom",          "팬텀", "phantom");
        entity("husk",             "허스크", "husk");
        entity("stray",            "스트레이", "stray");
        entity("silverfish",       "좀벌레", "silverfish");
        entity("endermite",        "엔더마이트", "endermite");
        entity("piglin_brute",     "피글린 야만인", "piglin brute");
        entity("piglin",           "피글린", "piglin");
        entity("hoglin",           "호글린", "hoglin");
        entity("zoglin",           "좀비 호글린", "zoglin");
        entity("pillager",         "약탈자", "pillager");
        entity("ravager",          "파괴수", "ravager");
        entity("vindicator",       "심판자", "vindicator");
        entity("evoker",           "소환사", "evoker");
        entity("warden",           "워든", "warden");
        entity("bogged",           "보그드", "bogged");
        entity("breeze",           "브리즈", "breeze");
        entity("guardian",         "가디언", "guardian");
        entity("elder_guardian",   "엘더 가디언", "elder guardian");
        entity("shulker",          "셜커", "shulker");
        entity("vex",              "벡스", "vex");

        // ── Passive / neutral animals ─────────────────────────────────────────
        entity("mooshroom",        "무셔룸", "mooshroom");
        entity("glow_squid",       "발광 오징어", "glow squid");
        entity("squid",            "오징어", "squid");
        entity("tropical_fish",    "열대어", "tropical fish");
        entity("pufferfish",       "복어", "pufferfish");
        entity("axolotl",          "아홀로틀", "axolotl");
        entity("armadillo",        "아르마딜로", "armadillo");
        entity("sniffer",          "스니퍼", "sniffer");
        entity("strider",          "스트라이더", "strider");
        entity("chicken",          "닭", "chicken");
        entity("rabbit",           "토끼", "rabbit");
        entity("goat",             "염소", "goat");
        entity("camel",            "낙타", "camel");
        entity("llama",            "라마", "llama");
        entity("sheep",            "양", "sheep");
        entity("pig",              "돼지", "pig");
        entity("cow",              "소", "cow");
        entity("bee",              "벌", "꿀벌", "bee");
        entity("fox",              "여우", "fox");
        entity("dolphin",          "돌고래", "dolphin");
        entity("salmon",           "연어", "salmon");
        entity("cod",              "대구", "cod");
        entity("turtle",           "거북이", "turtle");
        entity("frog",             "개구리", "frog");
        entity("bat",              "박쥐", "bat");

        // ── Tameable / rideable ───────────────────────────────────────────────
        entity("parrot",           "앵무새", "parrot");
        entity("wolf",             "늑대", "개", "wolf");
        entity("cat",              "고양이", "cat");
        entity("donkey",           "당나귀", "donkey");
        entity("mule",             "노새", "mule");
        entity("horse",            "말", "horse");

        // ── Special / boss mobs ───────────────────────────────────────────────
        entity("wither",           "위더", "wither");
        entity("ender_dragon",     "엔더 드래곤", "엔더드래곤", "ender dragon");
        entity("panda",            "판다", "panda");
        entity("polar_bear",       "북극곰", "polar bear");
        entity("ocelot",           "오셀롯", "ocelot");
        entity("tadpole",          "올챙이", "tadpole");
        entity("allay",            "알레이", "allay");
        entity("zombie_horse",     "좀비 말", "zombie horse");
        entity("skeleton_horse",   "해골 말", "skeleton horse");

        // ── Constructed entities ──────────────────────────────────────────────
        entity("iron_golem",       "철 골렘", "아이언 골렘", "iron golem");
        entity("snow_golem",       "눈 골렘", "snow golem");

        // ── Villagers ─────────────────────────────────────────────────────────
        entity("wandering_trader", "떠돌이 상인", "wandering trader");
        entity("villager",         "주민", "villager");

        // ── Generic aliases ───────────────────────────────────────────────────
        entity("hostile",          "적대적", "적", "몹", "몬스터", "hostile");

        // ── Entity family map ─────────────────────────────────────────────────
        for (String id : new String[]{
            "wither_skeleton","cave_spider","spider","skeleton","zombie_villager","zombie",
            "creeper","witch","enderman","slime","magma_cube","blaze","ghast","drowned",
            "phantom","husk","stray","silverfish","endermite","piglin_brute","piglin",
            "hoglin","zoglin","pillager","ravager","vindicator","evoker","warden",
            "bogged","breeze","guardian","elder_guardian","shulker","vex"
        }) ENTITY_FAMILY.put(id, "hostile");
        for (String id : new String[]{
            "mooshroom","glow_squid","squid","tropical_fish","pufferfish","axolotl",
            "armadillo","sniffer","strider","chicken","rabbit","goat","camel","llama",
            "bee","fox","dolphin",
            "sheep","pig","cow","salmon","cod","turtle","frog","bat"
        }) ENTITY_FAMILY.put(id, "passive");
        for (String id : new String[]{
            "parrot","wolf","cat","donkey","mule","horse"
        }) ENTITY_FAMILY.put(id, "tameable");

        // ── Ore / mineral blocks (specific variants before base name) ─────────
        block("ancient_debris",  "고대 잔해", "ancient debris");
        block("netherite",       "네더라이트", "netherite");
        block("diamond",         "다이아몬드", "다이아", "diamond");
        block("emerald",         "에메랄드", "emerald");
        block("lapis",           "청금석", "라피스", "lapis", "lapis lazuli");
        block("redstone",        "레드스톤", "redstone");
        block("gold",            "금광석", "금", "gold ore", "gold");
        block("copper",          "구리 광석", "구리", "copper ore", "copper");
        block("iron",            "철광석", "iron ore", "iron");
        block("coal",            "석탄", "coal");
        block("quartz",          "네더 석영", "쿼츠", "nether quartz", "quartz");
        block("amethyst",        "자수정", "amethyst");
        block("glowstone",       "글로우스톤", "glowstone");

        // ── Stone variants (specific before generic) ──────────────────────────
        block("cobbled_deepslate","심층 조약돌", "cobbled deepslate");
        block("deepslate",       "심층암", "deepslate");
        block("blackstone",      "흑암", "blackstone");
        block("basalt",          "현무암", "basalt");
        block("obsidian",        "흑요석", "obsidian");
        block("end_stone",       "엔드 석재", "엔드스톤", "end stone", "endstone");
        block("netherrack",      "네더랙", "netherrack");
        block("stone",           "돌", "stone", "cobble", "cobblestone");
        block("gravel",          "자갈", "gravel");
        block("sand",            "모래", "sand");
        block("dirt",            "흙", "dirt");
        block("clay",            "점토", "clay");
        block("ender_chest",     "엔더 상자", "엔더상자", "ender chest");
        block("chest",           "상자", "chest");
        block("barrel",          "배럴", "통", "barrel");
        block("hopper",          "호퍼", "hopper");
        block("dispenser",       "발사기", "dispenser");
        block("dropper",         "투척기", "dropper");
        block("blast_furnace",   "고로", "용광로", "blast furnace");
        block("smoker",          "훈연기", "smoker");
        block("furnace",         "화로", "furnace");
        block("campfire",        "캠프파이어", "캠프 파이어", "campfire");
        block("grindstone",      "숫돌", "grindstone");
        block("stonecutter",     "석재절단기", "석재 절단기", "stonecutter");
        block("loom",            "베틀", "loom");
        block("cartography_table","지도 제작대", "지도제작대", "cartography table");
        block("smithing_table",  "대장장이 작업대", "대장장이작업대", "smithing table");
        block("lectern",         "독서대", "서랍장", "lectern");
        block("beehive",         "벌집", "벌 둥지", "beehive", "bee nest");
        block("fence",           "울타리", "fence");
        block("bed",             "침대", "bed");
        block("door",            "문", "door");
        block("lever",           "레버", "lever");
        block("button",          "버튼", "button");
        block("bell",            "종", "bell");
        block("trapdoor",        "함정문", "trapdoor");

        // ── Wood / logs (specific before "나무" generic) ──────────────────────
        block("dark_oak",        "짙은 참나무", "다크 오크", "dark oak");
        block("mangrove",        "맹그로브", "mangrove");
        block("jungle",          "정글나무", "정글 나무", "jungle");
        block("spruce",          "가문비나무", "가문비 나무", "spruce");
        block("acacia",          "아카시아", "acacia");
        block("birch",           "자작나무", "자작 나무", "birch");
        block("cherry",          "벚나무", "체리", "cherry");
        block("crimson",         "진홍나무", "crimson stem", "crimson");
        block("warped",          "뒤틀린나무", "warped stem", "warped");
        block("bamboo",          "대나무", "bamboo");
        block("oak",             "참나무", "oak");
        block("wood",            "나무", "목재", "원목", "wood", "log");
        block("leaves",          "나뭇잎", "잎", "leaves");
        block("sugar_cane",      "사탕수수", "sugar cane", "sugarcane");
        block("pumpkin",         "호박", "pumpkin");
        block("melon",           "수박", "melon");

        // ── Items / equipment (specific before generic) ───────────────────────
        item("torch",            "횃불", "torch");
        item("arrow",            "화살", "arrow");
        item("gold_ingot",       "금 인곳", "금주괴", "gold ingot");
        item("iron_ingot",       "철주괴", "철 주괴", "iron ingot");
        item("copper_ingot",     "구리주괴", "구리 주괴", "copper ingot");
        item("glass_bottle",     "유리병", "glass bottle");
        item("honey_bottle",     "꿀병", "honey bottle");
        item("honeycomb",        "벌집 조각", "honeycomb");
        item("book",             "책", "book");
        item("paper",            "종이", "paper");
        item("banner",           "배너", "banner");
        item("netherite_ingot",  "네더라이트 주괴", "netherite ingot");
        item("netherite_upgrade_smithing_template", "대장장이 형판", "smithing template", "netherite upgrade template");
        item("pickaxe",          "곡괭이", "pickaxe");
        item("shovel",           "삽", "shovel");
        item("crossbow",         "석궁", "crossbow");
        item("trident",          "삼지창", "trident");
        item("shield",           "방패", "shield");
        item("bow",              "활", "bow");
        item("axe",              "도끼", "axe");
        item("sword",            "검", "칼", "sword");
        item("hoe",              "괭이", "hoe");
        item("ore",              "광물", "ore");
        item("iron",             "철", "iron ingot", "iron");
        item("emerald",          "에메랄드", "emerald");
        item("lapis_lazuli",     "청금석", "lapis lazuli", "lapis");
        item("redstone",         "레드스톤", "redstone");
        item("quartz",           "석영", "quartz");
        item("wood",             "나무", "목재", "wood");

        // ── Armor ─────────────────────────────────────────────────────────────
        item("helmet",           "헬멧", "머리 갑옷", "helmet");
        item("chestplate",       "흉갑", "갑옷", "chestplate");
        item("leggings",         "레깅스", "바지 갑옷", "leggings");
        item("boots",            "부츠", "신발 갑옷", "boots");

        // ── Food ──────────────────────────────────────────────────────────────
        item("bread",            "빵", "bread");
        item("cooked_beef",      "스테이크", "구운 소고기", "steak", "cooked beef");
        item("wheat",            "밀", "wheat");
        item("carrot",           "당근", "carrot");
        item("potato",           "감자", "potato");
        item("beetroot",         "비트", "비트루트", "beetroot");
        item("apple",            "사과", "apple");
        item("cooked_porkchop",  "돼지고기", "구운 돼지", "pork", "cooked pork");
        item("cooked_chicken",   "닭고기", "구운 닭", "cooked chicken");
        item("beef",             "고기", "생고기", "raw meat", "meat", "beef");

        // ── Potions ───────────────────────────────────────────────────────────
        item("potion_healing",   "회복 포션", "치유 포션", "healing potion");
        item("potion_strength",  "힘 포션", "strength potion");
        item("potion_speed",     "속도 포션", "빠름 포션", "speed potion");
        item("potion_fire_resistance", "화염 저항 포션", "불 포션", "fire resistance potion");
        item("potion",           "포션", "물약", "potion");

        // ── Tools / utility ───────────────────────────────────────────────────
        item("bucket_water",     "물양동이", "water bucket");
        item("bucket",           "양동이", "bucket");
        item("compass",          "나침반", "compass");
        item("map",              "지도", "map");
        item("fishing_rod",      "낚싯대", "fishing rod", "fishing");
        item("flint_and_steel",  "부싯돌", "flint and steel", "lighter");
        item("clock",            "시계", "clock");
        item("shears",           "가위", "shears");
        item("cooked_salmon",    "구운 연어", "cooked salmon");
        item("lantern",          "랜턴", "lantern");

        interactable("door", "문", "door");
        interactable("lever", "레버", "lever");
        interactable("button", "버튼", "button");
        interactable("bell", "종", "bell");
        interactable("trapdoor", "함정문", "trapdoor");
        interactable("fence_gate", "울타리 문", "울타리문", "fence gate");
    }

    private RegistryLexicon() {}

    /** Resolve text → canonical entity ID (e.g. "돼지" → "pig"). Empty string if unknown. */
    public static String resolveEntity(String text) {
        return resolve(text, ENTITY);
    }

    /** Resolve text → canonical block/resource ID (e.g. "석탄" → "coal"). Empty string if unknown. */
    public static String resolveBlock(String text) {
        return resolve(text, BLOCK);
    }

    /** Resolve text → canonical item ID (e.g. "곡괭이" → "pickaxe"). Empty string if unknown. */
    public static String resolveItem(String text) {
        return resolve(text, ITEM);
    }

    /**
     * Resolve text → canonical Minecraft ID, searching entity, block, item, and interactable maps.
     * Returns the first match found (entity > block > item > interactable).
     * Example: "좀비" → "zombie", "다이아" → "diamond", "곡괭이" → "pickaxe".
     * Returns empty string if no match.
     */
    public static String resolveAny(String text) {
        if (text == null || text.isBlank()) return "";
        String result = resolveEntity(text);
        if (!result.isEmpty()) return result;
        result = resolveBlock(text);
        if (!result.isEmpty()) return result;
        result = resolveItem(text);
        if (!result.isEmpty()) return result;
        result = resolveInteractable(text);
        if (!result.isEmpty()) return result;
        // If text is already a canonical ID, return it as-is
        String lower = text.trim().toLowerCase(Locale.ROOT);
        if (ENTITY.containsValue(lower) || BLOCK.containsValue(lower)
            || ITEM.containsValue(lower) || INTERACTABLE.containsValue(lower)) {
            return lower;
        }
        return "";
    }

    public static boolean exists(String canonicalOrText) {
        String text = canonicalOrText == null ? "" : canonicalOrText.trim();
        if (text.isBlank()) {
            return false;
        }
        return !resolveEntity(text).isBlank()
            || !resolveBlock(text).isBlank()
            || !resolveItem(text).isBlank()
            || !resolveInteractable(text).isBlank()
            || ITEM.containsValue(text)
            || BLOCK.containsValue(text)
            || ENTITY.containsValue(text)
            || INTERACTABLE.containsValue(text);
    }

    public static String resolveInteractable(String text) {
        return resolve(text, INTERACTABLE);
    }

    public static Set<String> itemGroup(String canonicalId) {
        String normalized = normalizeCanonicalId(canonicalId);
        if (normalized.isBlank()) {
            return Set.of();
        }
        if (normalized.contains("iron")) {
            return Set.of("iron_ore", "deepslate_iron_ore", "raw_iron", "iron_ingot", "iron_nugget");
        }
        if (normalized.contains("gold")) {
            return Set.of("gold_ore", "deepslate_gold_ore", "raw_gold", "gold_ingot", "gold_nugget");
        }
        if (normalized.contains("diamond")) {
            return Set.of("diamond", "diamond_ore", "deepslate_diamond_ore");
        }
        if (normalized.contains("emerald")) {
            return Set.of("emerald", "emerald_ore", "deepslate_emerald_ore");
        }
        if (normalized.contains("coal")) {
            return Set.of("coal", "coal_ore", "deepslate_coal_ore", "charcoal");
        }
        if (normalized.contains("redstone")) {
            return Set.of("redstone", "redstone_ore", "deepslate_redstone_ore");
        }
        if (normalized.contains("lapis")) {
            return Set.of("lapis_lazuli", "lapis_ore", "deepslate_lapis_ore");
        }
        if (normalized.contains("quartz")) {
            return Set.of("quartz", "nether_quartz_ore");
        }
        if (normalized.contains("wood") || normalized.endsWith("_log") || normalized.endsWith("_wood")) {
            return Set.of(
                "oak_log", "spruce_log", "birch_log", "jungle_log", "acacia_log", "dark_oak_log",
                "mangrove_log", "cherry_log", "pale_oak_log", "oak_wood", "spruce_wood", "birch_wood",
                "jungle_wood", "acacia_wood", "dark_oak_wood", "mangrove_wood", "cherry_wood"
            );
        }
        return Set.of(normalized);
    }

    public static boolean isLowPriorityGatherItem(String itemId) {
        String normalized = normalizeCanonicalId(itemId);
        return containsAny(normalized, "gravel", "sand", "dirt", "cobblestone", "netherrack");
    }

    /** Return entity family: "hostile", "passive", "tameable", or "unknown". */
    public static String entityFamily(String canonicalId) {
        return ENTITY_FAMILY.getOrDefault(canonicalId, "unknown");
    }

    /** True if the canonical entity ID is in the hostile family. */
    public static boolean isHostile(String canonicalId) {
        return "hostile".equals(entityFamily(canonicalId));
    }

    public static boolean isRangedHostile(String canonicalId) {
        if (canonicalId == null || canonicalId.isBlank()) {
            return false;
        }
        String normalized = canonicalId.toLowerCase(Locale.ROOT);
        return normalized.equals("skeleton")
            || normalized.equals("stray")
            || normalized.equals("drowned")
            || normalized.equals("bogged")
            || normalized.equals("pillager")
            || normalized.equals("phantom")
            || normalized.equals("witch");
    }

    public static boolean matchesStopCombat(String text) {
        return containsAny(text,
            "싸움 그만해", "도망가", "후퇴해", "싸움 끝내", "전투 중단해",
            "그만 때려", "그만 싸워", "싸움 멈춰", "공격 중단", "전투 포기",
            "잠깐 멈춰봐", "공격 그만", "물러서", "전투 다 끝났어 쉬어",
            "공격 멈춰", "공격 멈추고", "전투 끊어", "건드리지 마", "싸우지 마", "싸우지 말고"
        );
    }

    public static boolean matchesCombatStyle(String text) {
        return containsAny(text,
            "더 공격적으로", "보수적으로 싸워", "무리하지 마", "가까이 붙지 말고",
            "신중하게 싸워", "체력 아끼면서 싸워", "막 달려들지 마", "같이 싸워",
            "빠르게 처리해", "밀어붙여", "aggressive", "같이 싸워줘", "조심해서 싸워",
            "천천히 싸워", "천천히 신중하게 싸워", "방어적으로", "방패 들고 싸워", "방패 들고 막아줘", "활 들고 멀리서 쏴",
            "방패로 막으면서 공격해"
        );
    }

    public static boolean matchesProtectPlayer(String text) {
        if (text == null || text.isBlank()) {
            return false;
        }
        if (containsAny(text, "구멍 막아줘", "벽 막아줘", "방패 들고 막아줘")) {
            return false;
        }
        return containsAny(text,
            "지켜줘", "지켜 줘", "나 지켜", "내 주변 적", "맞기 전에 막아",
            "보호해줘", "앞에서 받아줘", "막아줘", "날 보호해줘", "방패막이 해줘",
            "옆에 붙어서 지켜줘", "내 앞에서 막아줘", "나 대신 맞아줘",
            "날 막아줘", "나 대신 막아줘"
        );
    }

    public static boolean matchesOpenTrade(String text) {
        return containsAny(text,
            "주민한테 가줘", "주민이랑 거래해", "상인 찾아", "에메랄드로 거래해",
            "빵 사와", "주민한테 팔아줘", "에메랄드 교환해줘",
            "주민 거래", "거래 확인", "trade villager", "open trade"
        );
    }

    public static boolean matchesPiglinBarter(String text) {
        return containsAny(text,
            "피글린이랑 거래", "피글린과 거래", "피글린 바터", "바터", "물물교환", "piglin barter"
        );
    }

    public static boolean matchesRepeatTrade(String text) {
        return containsAny(text, "계속 거래", "반복 거래", "계속해", "계속");
    }

    public static boolean matchesFarmForTrade(String text) {
        return containsAny(text,
            "에메랄드 농사", "에메랄드 농사 시작해", "거래용 작물",
            "거래 준비해", "밀 팔아", "밀 팔아줘", "당근 팔아",
            "당근 팔아줘", "감자 팔아", "감자 팔아줘", "비트 팔아", "비트 팔아줘"
        );
    }

    public static boolean matchesBreedAnimals(String text) {
        return containsAny(text,
            "동물 번식시켜", "소 교배시켜줘", "소 번식시켜줘", "소 교배해",
            "양 교배해", "닭 번식시켜", "교배", "번식", "breed animals"
        );
    }

    public static boolean matchesShearSheep(String text) {
        return containsAny(text,
            "양 털 깎아줘", "양털 깎아줘", "양 털", "shear sheep"
        );
    }

    public static boolean matchesMilkCow(String text) {
        return containsAny(text,
            "우유 짜줘", "우유", "milk cow", "소젖 짜줘", "우유 얻어줘"
        );
    }

    public static boolean matchesHarvestHoney(String text) {
        return containsAny(text, "꿀 수확", "양봉", "벌집 조각", "벌집", "honey")
            || "beehive".equals(resolveBlock(text));
    }

    public static boolean matchesFenceCheck(String text) {
        return containsAny(text, "울타리 점검", "울타리 확인", "울타리 빈 곳", "울타리 봐줘");
    }

    public static boolean matchesLureAnimal(String text) {
        return containsAny(text, "유인해", "데려와", "끌고 와", "lure");
    }

    public static boolean matchesJukebox(String text) {
        return containsAny(text,
            "주크박스", "주크박스 틀어줘", "음악 틀어",
            "음반 틀어줘", "노래", "jukebox", "play music"
        );
    }

    public static boolean matchesRingBell(String text) {
        return containsAny(text,
            "종 울려", "종 쳐", "종 쳐줘", "ring bell", "bell", "벨 울려줘"
        );
    }

    public static boolean matchesSleep(String text) {
        return containsAny(text,
            "침대 써", "자러 가", "침대에서 자", "침대 써줘",
            "침대에서 쉬어", "자러 가줘", "자줘", "잠 자줘", "침대 찾아줘"
        );
    }

    public static boolean matchesCheckFarm(String text) {
        return containsAny(text,
            "작물 다 자랐어", "밀 언제 수확해", "언제 수확해", "작물 상태 확인해줘"
        );
    }

    public static boolean matchesFurnaceFuel(String text) {
        return containsAny(text,
            "화로에 석탄 넣어줘", "화로에 연료 넣어줘", "화로 연료 넣어",
            "화로에 숯 넣어줘", "제련해줘"
        );
    }

    public static boolean matchesSaveBlueprint(String text) {
        return containsAny(text,
            "청사진 저장해줘", "이 구조 저장해", "청사진으로 저장해", "구조 저장해",
            "이 집 모양 기억해", "구조물 복사해", "여기 건물 저장해",
            "설계도 저장", "청사진 저장", "이 구조물 기억해", "건물 저장",
            "구조물 저장해", "건물 기억해"
        );
    }

    public static boolean matchesRepairDamage(String text) {
        return containsAny(text,
            "구멍 메워", "벽 수리해", "바닥 다시 깔", "부서진 데 고쳐",
            "수리해줘", "벽 고쳐줘", "부서진 거 고쳐", "여기 고쳐줘",
            "빠진 블록 채워줘", "구멍 막아줘", "균열 수리해줘", "부서진 곳 고쳐줘"
        );
    }

    public static boolean matchesBuildStructure(String text) {
        return containsAny(text,
            "집 지어", "창고 만들", "build shelter",
            "지붕 올려줘", "바닥 깔아줘", "창문 만들어줘", "문 달아줘", "벽 세워줘",
            "벽 쌓아줘"
        );
    }

    public static boolean matchesDigArea(String text) {
        return containsAny(text,
            "싹 치워", "치워버려", "전부 치워", "철거해", "다 부숴",
            "구조물 철거", "공중 블록 치워", "여기 치워줘", "치워줘", "주변 정리해줘",
            "깔끔하게 해줘", "여기 블록 없애줘", "이 구조물 철거해줘",
            "부셔", "부숴", "부셔줘", "파괴해"
        );
    }

    // ── System intents ────────────────────────────────────────────────────
    public static boolean matchesCannotDo(String text) {
        return containsAny(text, "모르겠어", "못 해", "지금은 안 돼");
    }

    public static boolean matchesShowTaskQueue(String text) {
        return containsAny(text, "할 일 목록", "작업 목록", "task queue");
    }

    public static boolean matchesCancelTask(String text) {
        return containsAny(text, "작업 취소", "명령 취소", "그만해", "취소해", "됐어", "cancel task");
    }

    public static boolean matchesPauseTask(String text) {
        return containsAny(text, PAUSE_TASK_MARKERS);
    }

    public static boolean matchesResumeTask(String text) {
        return containsAny(text, RESUME_TASK_MARKERS);
    }

    public static boolean matchesDiagnostics(String text) {
        return containsAny(text, "진단", "왜 못 하고", "막힌 이유", "diagnostics");
    }

    public static boolean matchesVoicePolicy(String text) {
        return containsAny(text, "음성만", "채팅도 같이", "자막만", "voice", "subtitle");
    }

    public static boolean matchesVoicePolicySubtitleOnly(String text) {
        return containsAny(text, "자막만", "말은 하지 말고", "subtitle only");
    }

    public static boolean matchesVoicePolicyVoiceAndText(String text) {
        return containsAny(text, "같이 보여", "채팅도 같이", "voice and text");
    }

    public static boolean matchesVoicePolicyVoiceOnly(String text) {
        return containsAny(text, "음성만", "voice only");
    }

    public static boolean matchesStandby(String text) {
        return containsAny(text, "스탠바이", "조용히 대기", "호출할 때까지 쉬어", "standby");
    }

    public static boolean matchesTeachMode(String text) {
        return containsAny(text, "학습 켜", "학습 모드", "학습모드", "teach mode", "가르쳐줄게", "배워봐");
    }

    public static boolean matchesTeachModeOff(String text) {
        return containsAny(text, "학습 꺼", "학습 모드 꺼", "학습모드 꺼", "teach mode off", "그만 배워");
    }

    // ── Follow / Movement ─────────────────────────────────────────────────
    public static boolean matchesCurrentTask(String text) {
        return containsAny(text, "지금 뭐 해", "지금 뭐해", "뭐 하는 중", "무슨 작업 중");
    }

    public static boolean matchesFollowOffsetPrimary(String text) {
        return containsAny(text, "내 앞에", "내 뒤에", "왼쪽에 있어", "오른쪽에 있어", "앞에 서", "뒤에 있어");
    }

    public static boolean matchesFollowOffsetLeft(String text) {
        return containsAny(text, "왼쪽");
    }

    public static boolean matchesFollowOffsetRight(String text) {
        return containsAny(text, "오른쪽");
    }

    public static boolean matchesFollowOffsetPosition(String text) {
        return containsAny(text, "있어", "서");
    }

    public static boolean matchesExploration(String text) {
        return containsAny(text, "앞쪽", "정찰", "scout", "탐색", "동굴", "찾아봐", "찾아 봐");
    }

    public static boolean matchesDirectionalExplore(String text) {
        return containsAny(text,
            "저기 가봐", "동쪽으로", "서쪽으로", "북쪽으로", "남쪽으로", "마을 찾아봐",
            "동굴 찾아봐", "광산 찾아봐", "저쪽 가줘", "거기 탐색해줘", "거기 탐색해",
            "주변 둘러봐", "저쪽으로 이동해", "북쪽으로 가줘", "그쪽으로 이동해"
        );
    }

    public static boolean matchesKeepDistance(String text) {
        return containsAny(text, "좀 떨어져 있어", "조금 떨어져서", "조금만 떨어져서", "멀찍이", "거리 두고", "keep distance",
            "떨어져", "거리 유지", "나한테서 떨어져");
    }

    public static boolean matchesPatrol(String text) {
        return containsAny(text, "순찰", "한 바퀴 돌아", "patrol");
    }

    public static boolean matchesLead(String text) {
        return containsAny(text, "앞장서", "안내해", "lead");
    }

    public static boolean matchesGuardArea(String text) {
        return containsAny(text, "지켜", "감시", "경계", "방어해", "guard", "뒤를 봐");
    }

    public static boolean matchesWeatherWait(String text) {
        return containsAny(text, "비 그칠 때까지 기다려");
    }

    public static boolean matchesWait(String text) {
        return containsAny(text, "여기서 기다려", "기다려", "가만히 있어", "hold position",
            "따라오지 마", "따라오지마", "따라가지 마", "따라가지마", "쫓아오지 마", "쫓아오지마",
            "거기 서", "거기 있어", "움직이지 마", "움직이지마", "여기 있어", "자리 지켜",
            "멈춰 있어", "stop", "wait", "stay here", "don't follow",
            "나랑 떨어져");
    }

    public static boolean matchesIdleAutonomous(String text) {
        return containsAny(text, "알아서 해줘", "자유롭게 해", "혼자 있어", "네 마음대로 해", "잠시 쉬어");
    }

    public static boolean matchesStatusReport(String text) {
        return containsAny(text, "상태 보고", "상태 알려", "지금 상태", "status report", "집이 어디야", "집 위치 알려줘", "기지 어디야");
    }

    public static boolean matchesFollow(String text) {
        return containsAny(text, "따라와", "따라", "follow");
    }

    public static boolean matchesRegroup(String text) {
        return containsAny(text, "돌아와", "복귀해", "내 옆으로 와", "합류해", "regroup", "여기 와", "여기로 와", "이리 와");
    }

    public static boolean matchesGoTo(String text) {
        return containsAny(text, "여기로 와", "저기까지 가", "저기로 가", "go to", "move to");
    }

    public static boolean matchesGoToNegative(String text) {
        return containsAny(text, "집 지어");
    }

    // ── Observation ───────────────────────────────────────────────────────
    public static boolean matchesScanArea(String text) {
        return containsAny(text, "주변 살펴봐", "살펴봐", "근처 위험", "근처에 몹", "주변 스캔",
            "뒤돌아봐");
    }

    public static boolean matchesInventoryReport(String text) {
        return containsAny(text, "뭐 들고 있어", "들고 있는 거 알려줘", "인벤 보여", "인벤토리 보여", "인벤토리 뭐 있나", "인벤 뭐 있나");
    }

    public static boolean matchesInspectTarget(String text) {
        return containsAny(text, "이거 뭐야", "저 몹 뭐지", "내가 보는 블록 확인");
    }

    public static boolean matchesInspectTargetNegative(String text) {
        return containsAny(text, "상자에 넣어", "상자에서");
    }

    public static boolean matchesCountEntities(String text) {
        return containsAny(text, "몇 마리야", "몇 마리 있어", "몇 마리 보여", "몇 개 보이냐", "몇 그루");
    }

    public static boolean matchesTimeWeather(String text) {
        return containsAny(text, "지금 몇 시야", "지금 밤이야", "비 와", "날씨 어때", "해 질까", "언제 자면");
    }

    public static boolean matchesObserveSurroundings(String text) {
        return containsAny(text, "뭐가 보여", "주변에 뭐 있어", "주변 좀 봐", "뭐 보여");
    }

    public static boolean matchesLocationReport(String text) {
        return containsAny(text, "어디야", "좌표 알려", "지금 위치", "현재 위치");
    }

    public static boolean matchesBiomeReport(String text) {
        return containsAny(text, "바이옴 뭐야", "여기 어떤 곳", "무슨 바이옴", "biome");
    }

    public static boolean matchesTimeReport(String text) {
        return containsAny(text, "몇 시야", "시간 알려", "지금 시간", "time");
    }

    public static boolean matchesWeatherReport(String text) {
        return containsAny(text, "날씨 어때", "비 와", "맑아", "weather");
    }

    public static boolean matchesMissingRequirements(String text) {
        return containsAny(text, "뭐 부족해", "재료 있어", "만들 수 있어");
    }

    public static boolean matchesMissingRequirementsNegative(String text) {
        return containsAny(text, "만들어", "조합");
    }

    public static boolean matchesRememberPoiTrigger(String text) {
        return containsAny(text, "기억해", "위치 저장", "저장해", "마킹해");
    }

    public static boolean matchesRememberPoiLocation(String text) {
        return containsAny(text, "여기", "이 자리", "이 상자", "이 위치", "좌표", "포탈", "집");
    }

    public static boolean matchesPoiQuery(String text) {
        return containsAny(text, "어디야", "어디였지", "위치", "어디 있는지");
    }

    public static boolean matchesPoiList(String text) {
        return containsAny(text, "기억한 거 알려줘", "poi 목록", "기억한 곳", "저장한 곳");
    }

    public static boolean matchesNavigatePoi(String text) {
        return containsAny(text, "으로 가", "으로 가자", "위치로 가", "길 안내");
    }

    public static boolean matchesMapView(String text) {
        return containsAny(text, "지도 봐", "지도 보여", "탐험한 지도", "map");
    }

    public static boolean matchesCompassView(String text) {
        return containsAny(text, "나침반 봐", "스폰 어디야", "어느 쪽이야", "compass");
    }

    public static boolean matchesPoiDeath(String text) {
        return containsAny(text, "죽은 곳", "죽었던 곳", "데스 위치", "death");
    }

    public static boolean matchesPoiContainer(String text) {
        return containsAny(text, "상자", "컨테이너", "chest", "container");
    }

    public static String resolvePoiName(String text) {
        if (text == null || text.isBlank()) {
            return "waypoint";
        }
        if (matchesHomeLocation(text)) {
            return "home";
        }
        if (matchesMineLocation(text) || matchesMiningContext(text)) {
            return "mine";
        }
        if (matchesPoiDeath(text)) {
            return "death_location";
        }
        if (matchesPortalLocation(text) || matchesPortal(text)) {
            return "portal";
        }
        if (matchesPoiContainer(text)) {
            return "container";
        }
        return "waypoint";
    }

    // ── Utility ───────────────────────────────────────────────────────────
    public static boolean matchesNetherPortalBuild(String text) {
        return containsAny(text, "네더 포탈", "엔드 포탈");
    }

    public static boolean matchesNetherPortalBuildAction(String text) {
        return containsAny(text, "만들어", "build");
    }

    public static boolean matchesPortal(String text) {
        return containsAny(text, "포탈 찾아", "포탈 들어", "포탈 만들어", "portal");
    }

    public static boolean matchesPortalReturn(String text) {
        return containsAny(text, "돌아가자", "오버월드 가자", "귀환 포탈", "return portal")
            || (containsAny(text, "돌아가") && !containsAny(text, "돌아가서"));
    }

    public static boolean matchesSign(String text) {
        return containsAny(text, "표지판", "sign");
    }

    public static boolean matchesHazard(String text) {
        return containsAny(text, "불 꺼줘", "불 꺼", "불꺼", "여기 물 채워", "용암 조심", "물 뿌려");
    }

    public static boolean matchesHazardLava(String text) {
        return containsAny(text, "용암", "lava");
    }

    public static boolean matchesHazardWater(String text) {
        return containsAny(text, "물 채워", "물 뿌려", "fill water");
    }

    public static boolean matchesToggleBlock(String text) {
        return containsAny(text, "문 열어", "문 닫아", "레버 당겨", "레버 켜줘", "레버 꺼줘", "버튼 눌러", "불 켜", "불 꺼", "함정문");
    }

    public static boolean matchesToggleIgnite(String text) {
        return containsAny(text, "불 켜");
    }

    public static boolean matchesToggleExtinguish(String text) {
        return containsAny(text, "불 꺼");
    }

    public static boolean matchesBell(String text) {
        return containsAny(text, "종 울려", "종 쳐", "종 쳐줘", "ring bell", "bell");
    }

    public static boolean matchesUseGrindstone(String text) {
        return matchesDisenchant(text) || "grindstone".equals(resolveBlock(text));
    }

    public static boolean matchesUseStonecutter(String text) {
        return matchesStonecutter(text) || "stonecutter".equals(resolveBlock(text));
    }

    public static boolean matchesUseLoom(String text) {
        return containsAny(text, "배너 꾸며", "배너 만들", "배너 디자인", "loom")
            || "loom".equals(resolveBlock(text));
    }

    public static boolean matchesUseCartographyTable(String text) {
        return containsAny(text, "지도 확대", "지도 복사", "지도 제작대", "cartography")
            || "cartography_table".equals(resolveBlock(text));
    }

    public static boolean matchesUseSmithingTable(String text) {
        return containsAny(text, "네더라이트 업그레이드", "대장장이 작업대", "smithing")
            || "smithing_table".equals(resolveBlock(text));
    }

    public static boolean matchesUseHopper(String text) {
        return "hopper".equals(resolveBlock(text)) || containsAny(text, "호퍼에", "호퍼에서");
    }

    public static boolean matchesUseDispenser(String text) {
        return "dispenser".equals(resolveBlock(text)) || containsAny(text, "발사기에", "발사기");
    }

    public static boolean matchesUseDropper(String text) {
        return "dropper".equals(resolveBlock(text)) || containsAny(text, "투척기에", "투척기");
    }

    public static boolean matchesUseBarrel(String text) {
        return "barrel".equals(resolveBlock(text)) || containsAny(text, "배럴에", "배럴에서");
    }

    public static boolean matchesUseChest(String text) {
        if (containsAny(text, "넣어", "보관", "store", "꺼내", "retrieve")) return false;
        return "chest".equals(resolveBlock(text)) || containsAny(text, "상자에", "상자에서", "상자 열어");
    }

    public static boolean matchesInspectContainer(String text) {
        return containsAny(text, "뭐 있어", "내용물", "안에 뭐", "뭐 들었");
    }

    public static boolean matchesWithdrawContainer(String text) {
        return containsAny(text, "꺼내", "빼", "가져와", "withdraw", "retrieve");
    }

    public static boolean matchesDepositContainer(String text) {
        return containsAny(text, "넣어", "담아", "보관", "store", "deposit");
    }

    public static boolean matchesUseLectern(String text) {
        return "lectern".equals(resolveBlock(text)) || containsAny(text, "책 올려", "책 꽂아", "독서대", "서랍장");
    }

    public static boolean matchesUseEnderChest(String text) {
        return "ender_chest".equals(resolveBlock(text)) || containsAny(text, "엔더 상자", "엔더상자");
    }

    public static boolean matchesUseCampfire(String text) {
        return "campfire".equals(resolveBlock(text)) || containsAny(text, "캠프파이어에", "캠프파이어", "모닥불에");
    }

    public static boolean matchesUseSmoker(String text) {
        return "smoker".equals(resolveBlock(text)) || containsAny(text, "훈연기", "smoker");
    }

    public static boolean matchesUseBlastFurnace(String text) {
        return "blast_furnace".equals(resolveBlock(text)) || containsAny(text, "고로", "blast furnace");
    }

    // ── Crafting ──────────────────────────────────────────────────────────
    public static boolean matchesSmelt(String text) {
        return containsAny(text, "녹여", "구워", "제련", "화로에 넣어", "smelt", "cook");
    }

    public static boolean matchesSmeltNegative(String text) {
        return containsAny(text, "횃불", "torch");
    }

    public static boolean matchesCraftExplicit(String text) {
        return containsAny(text, "만들어줘", "제작해줘", "craft for me");
    }

    public static boolean matchesCraftExplicitNegative(String text) {
        return containsAny(text, "횃불", "torch", "상자", "막대기", "사다리", "planks", "창문", "지붕", "벽");
    }

    public static boolean matchesCraftRecipe(String text) {
        return containsAny(text, "만들어", "조합", "craft");
    }

    public static boolean matchesCraftRecipeContext(String text) {
        return containsAny(text, "횃불", "torch", "상자", "막대기", "사다리", "planks");
    }

    public static boolean matchesCraftQuery(String text) {
        return containsAny(text, "뭐 만들 수 있어", "무엇 만들 수 있어", "craftable", "can craft", "만들 수 있는 것");
    }

    public static boolean matchesEnchant(String text) {
        return containsAny(text, "인챈트", "마법 부여", "enchant");
    }

    public static boolean matchesBrew(String text) {
        return containsAny(text, "물약", "양조", "brew potion", "brew");
    }

    public static boolean matchesFish(String text) {
        return containsAny(text, "낚시", "물고기 잡", "fishing", "fish");
    }

    public static boolean matchesShieldRaise(String text) {
        return containsAny(text, "방패 들어", "방패 올려", "블로킹", "raise shield", "block with shield");
    }

    public static boolean matchesShieldLower(String text) {
        return containsAny(text, "방패 내려", "블로킹 해제", "stop blocking", "lower shield");
    }

    public static boolean matchesThrowEnderPearl(String text) {
        return containsAny(text, "엔더 진주 던", "엔더펄 던", "throw ender pearl", "ender pearl");
    }

    public static boolean matchesThrowSplashPotion(String text) {
        return containsAny(text, "투척 물약 던", "스플래시 포션 던", "throw splash potion", "splash potion");
    }

    public static boolean matchesDisenchant(String text) {
        return containsAny(text, "인챈트 제거", "마법 제거", "숫돌", "grindstone", "disenchant");
    }

    public static boolean matchesStonecutter(String text) {
        return containsAny(text, "석재절단", "돌 잘라", "stonecutter");
    }

    public static boolean matchesEnchantTable(String text) {
        return containsAny(text, "인챈팅 테이블", "enchanting table");
    }

    public static boolean matchesBrewingStand(String text) {
        return containsAny(text, "양조기", "brewing stand");
    }

    public static boolean matchesAnvil(String text) {
        return containsAny(text, "모루", "anvil");
    }

    // ── Farming ───────────────────────────────────────────────────────────
    public static boolean matchesHarvestRipeTrigger(String text) {
        return containsAny(text, "수확", "익은 밀", "harvest ripe");
    }

    public static boolean matchesHarvestReplantContext(String text) {
        return containsAny(text, "다시 심어", "재심어", "재파종", "익은");
    }

    public static boolean matchesReplant(String text) {
        return containsAny(text, "재파종");
    }

    public static boolean matchesPlantCropWheat(String text) {
        return containsAny(text, "밀 심어", "감자 심어", "당근 심어", "비트 심어");
    }

    public static boolean matchesHarvestRipe(String text) {
        return containsAny(text,
            "밀 수확", "감자 수확", "당근 수확", "비트 수확", "호박 수확", "수박 수확",
            "수확해줘", "수확해", "작물 거둬",
            "밭 정리해줘", "밭 정리해", "익은 거 따줘", "먹을 거 모아",
            "작물 다 자랐어", "밀 언제 수확해", "언제 수확해",
            "당근 캐줘", "감자 캐줘"
        );
    }

    public static boolean matchesTillSoil(String text) {
        return containsAny(text, "갈아줘", "밭 갈아", "경작지 만들어");
    }

    public static boolean matchesPrepareFarmland(String text) {
        return containsAny(text, "farmland 준비", "밭 준비", "경작지 준비", "prepare farmland");
    }

    public static boolean matchesPlantSeeds(String text) {
        return containsAny(text, "씨앗 심어", "plant crop", "심어줘", "심어");
    }

    public static boolean matchesPlantSeedsNegative(String text) {
        return containsAny(text, "표지판");
    }

    // ── Animals ───────────────────────────────────────────────────────────
    public static boolean matchesLeash(String text) {
        return containsAny(text, "리드로 데리고 가", "리드", "leash");
    }

    public static boolean matchesAnimalInteract(String text) {
        return containsAny(text, "양 털 깎아줘", "소 먹여줘", "동물 번식시켜", "닭 잡아", "말 길들여");
    }

    public static boolean matchesShearSheepTrigger(String text) {
        return containsAny(text, "양 털", "shear sheep");
    }

    public static boolean matchesShearSheepNegative(String text) {
        return containsAny(text, "깎아줘", "깎아 줘");
    }

    public static boolean matchesFeedAnimals(String text) {
        return containsAny(text, "먹이", "feed animal");
    }

    public static boolean matchesHuntAnimal(String text) {
        return containsAny(text, "사냥해줘", "잡아와", "먹을 것 구해와", "고기 구해", "저 동물 잡아")
            || (containsAny(text, "잡아", "kill", "사냥", "hunt") && containsAnyAnimalKeyword(text));
    }

    private static boolean containsAnyAnimalKeyword(String text) {
        return containsAny(text,
            "양", "소", "돼지", "닭", "토끼", "말",
            "sheep", "cow", "pig", "chicken", "rabbit", "horse"
        );
    }

    public static boolean matchesRide(String text) {
        return containsAny(text, "보트 타줘", "광차 타", "말 타줘");
    }

    public static boolean matchesDismount(String text) {
        return containsAny(text, "내려", "내려줘", "dismount");
    }

    public static boolean matchesDismountNegative(String text) {
        return containsAny(text, "내려가", "길", "계단");
    }

    public static boolean matchesAnimalSheepContext(String text) {
        return containsAny(text, "양", "sheep");
    }

    public static boolean matchesAnimalShearAction(String text) {
        return containsAny(text, "털", "깎아", "shear");
    }

    public static boolean matchesAnimalBreed(String text) {
        return containsAny(text, "번식", "교배", "breed");
    }

    public static boolean matchesAnimalHunt(String text) {
        return containsAny(text, "잡아", "kill", "사냥", "hunt", "먹을 것 구해", "고기 구해");
    }

    public static boolean matchesAnimalTame(String text) {
        return containsAny(text, "길들여", "tame");
    }

    public static boolean matchesFishing(String text) {
        return containsAny(text, "낚시", "물고기 잡", "fishing", "fish");
    }

    public static boolean matchesStopFishing(String text) {
        return containsAny(text, "낚시 중단", "그만 낚시", "낚시 멈춰", "stop fishing");
    }

    public static boolean matchesPetSummon(String text) {
        return containsAny(text, "데려와", "소환해", "불러와", "summon pet");
    }

    public static boolean matchesPetNaming(String text) {
        return containsAny(text, "이름 지어", "이름표", "이름 붙여", "name pet");
    }

    public static boolean matchesRideBoat(String text) {
        return containsAny(text, "보트", "boat");
    }

    public static boolean matchesRideMinecart(String text) {
        return containsAny(text, "광차", "minecart");
    }

    // ── Trade ─────────────────────────────────────────────────────────────
    public static boolean matchesTrade(String text) {
        return containsAny(text,
            "주민한테 가줘", "주민이랑 거래해", "상인 찾아", "에메랄드로 거래해",
            "빵 사와", "주민한테 팔아줘", "에메랄드 교환해줘"
        );
    }

    // ── Combat ────────────────────────────────────────────────────────────
    public static boolean matchesCombatPriority(String text) {
        return containsAny(text,
            "크리퍼 먼저", "원거리부터", "우선순위 변경", "먼저 처리해",
            "활 쏘는 놈", "사격하는 놈", "뒤에 있는 거 먼저", "스켈레톤 먼저"
        );
    }

    public static boolean matchesCombatMisc(String text) {
        return containsAny(text, "눈 마주치지 마", "독 조심해서 싸워", "돌아가서 때려", "뒤로 돌아가서 때려", "화살 조심해");
    }

    public static boolean matchesCombatPriorityRanged(String text) {
        return containsAny(text, "원거리", "멀리 있는", "ranged", "활 쏘는 놈", "사격하는 놈");
    }

    public static boolean matchesCombatAggressionHigh(String text) {
        return containsAny(text, "더 공격적으로", "밀어붙여", "aggressive", "빠르게 처리해", "같이 싸워", "같이 싸워줘");
    }

    public static boolean matchesLootAfterCombat(String text) {
        return containsAny(text, "드랍도 주워", "전투 후 아이템 챙겨", "전리품 챙겨", "끝나면 드랍", "싸우면서 아이템도 주워");
    }

    public static boolean matchesAttack(String text) {
        return containsAny(text,
            "잡아줘", "잡아", "처리해", "없애", "해치워", "공격", "전투", "attack",
            "저놈 잡아", "물리쳐", "때려줘", "혼내줘",
            "눈 마주치지 마", "독 조심해서 싸워", "돌아가서 때려", "뒤로 돌아가서 때려", "화살 조심해",
            "죽여", "죽여줘", "처치해"
        );
    }

    public static boolean matchesAttackNegative(String text) {
        return containsAny(text, "표지판", "집 지어", "블록 없애", "구조물 철거", "철거해", "치워줘");
    }

    // ── Gathering ─────────────────────────────────────────────────────────
    public static boolean matchesChopTreeNegative(String text) {
        return containsAny(text, "만들어", "나무 캐줘");
    }

    public static boolean matchesChopTree(String text) {
        return containsAny(text,
            "벌목", "벌목해줘", "나무 베어", "나무 잘라", "나무 잘라줘",
            "참나무 베어", "나무 베줘", "베어줘", "통나무 챙겨", "통나무 모아줘",
            "원목 모아줘", "나무 좀 가져와", "목재 구해줘",
            "나무 캐", "나무 해"
        );
    }

    public static boolean matchesMineTargetBlock(String text) {
        return containsAny(text, "캐", "캐줘", "찾아", "파줘");
    }

    public static boolean matchesPickupDrops(String text) {
        return containsAny(text,
            "바닥 아이템", "바닥에 아이템 다 주워", "바닥 아이템 줍자",
            "드랍된 거", "드랍 챙겨", "떨어진 거 주워", "떨어진 거 줍자",
            "바닥에 있는 거", "떨군 아이템", "흘린 아이템", "루팅해",
            "주변 드랍", "근처 드랍", "전리품 주워", "아이템 좀 주워",
            "바닥 전리품", "주변 드롭", "드롭 아이템", "drop 챙겨",
            "loot 줍", "땅에 떨어진 거", "드랍 주워", "드롭 다 모아줘", "아이템 가져와"
        );
    }

    public static boolean matchesGather(String text) {
        return containsAny(text, "모아줘", "모아와", "gather wood", "자원 모아", "utility 모아", "나무 캐줘",
            "채집해", "채집해와", "모아와", "꽃 채집", "모아", "가져와줘", "가져와");
    }

    public static boolean matchesGatherNegative(String text) {
        return containsAny(text,
            "통나무", "벌목", "나무 베어", "나무 잘라",
            "드랍", "드롭", "바닥 아이템", "떨어진 거", "떨군 아이템"
        );
    }

    public static boolean matchesResourceBudgetItem(String text) {
        return containsAny(text, "다이아", "철", "목재", "참나무", "스택");
    }

    public static boolean matchesResourceBudgetTrigger(String text) {
        return containsAny(text, "쓰지 마", "남겨줘", "보존해");
    }

    public static boolean matchesDeliverItemsTrigger(String text) {
        return containsAny(text, "나한테 줘", "건네", "give me");
    }

    public static boolean matchesDeliverItemsContext(String text) {
        return containsAny(text, "모은 거", "모아온", "횃불", "화살", "광물");
    }

    // ── Storage / Inventory ───────────────────────────────────────────────
    public static boolean matchesOpenContainer(String text) {
        return containsAny(text, "상자 열어줘", "상자 열어", "배럴 열어");
    }

    public static boolean matchesStoreByCategoryItems(String text) {
        return containsAny(text, "광물은", "음식은", "잡템");
    }

    public static boolean matchesStoreByCategoryContext(String text) {
        return containsAny(text, "상자에 넣어", "배럴에 넣어", "넣어줘", "store");
    }

    public static boolean matchesStoreItems(String text) {
        return containsAny(text, "상자에 넣어", "배럴에 넣어", "넣어줘", "store");
    }

    public static boolean matchesStoreItemsNegative(String text) {
        return containsAny(text, "꺼내");
    }

    public static boolean matchesGiveItem(String text) {
        return containsAny(text, "좀 줘", "나 줘", "give me");
    }

    public static boolean matchesGiveItemNegative(String text) {
        return containsAny(text, "모은 거", "모아온");
    }

    public static boolean matchesRetrieveFromContainerNamed(String text) {
        return containsAny(text, "상자에서 꺼내줘", "배럴에서 꺼내줘");
    }

    public static boolean matchesHasContainerRef(String text) {
        return containsAny(text, "상자", "배럴");
    }

    public static boolean matchesHasRetrieveAction(String text) {
        return containsAny(text, "꺼내줘");
    }

    public static boolean matchesRetrieveItems(String text) {
        return containsAny(text, "상자에서", "배럴에서", "꺼내", "retrieve");
    }

    public static boolean matchesTakeItemTrigger(String text) {
        return containsAny(text, "받아", "take this", "pick this up");
    }

    public static boolean matchesTakeItemNegative(String text) {
        return containsAny(text, "우유", "milk", "모은 거 나한테 줘");
    }

    public static boolean matchesEquip(String text) {
        return containsAny(text, "검 들어", "착용", "equip");
    }

    public static boolean matchesSortContainer(String text) {
        return containsAny(text, "정리해줘", "분류해줘");
    }

    public static boolean matchesSortContainerContext(String text) {
        return containsAny(text, "상자", "배럴");
    }

    public static boolean matchesSortInventory(String text) {
        return containsAny(text, "인벤 정리", "sort inventory");
    }

    public static boolean matchesSortInventoryContext(String text) {
        return containsAny(text, "인벤", "inventory");
    }

    // ── Building (remaining) ──────────────────────────────────────────────
    public static boolean matchesBuildFromBlueprint(String text) {
        return containsAny(text, "저장된", "청사진으로 지어", "청사진으로 만들어", "청사진 다시 지어");
    }

    public static boolean matchesPlaceUtility(String text) {
        return containsAny(text, "상자 놔", "화로 설치", "침대 놓아", "작업대 깔아", "화로 놔", "작업대 설치해줘", "침대 여기 놔줘",
            "횃불 놓아줘", "횃불 놓아", "횃불 놔줘");
    }

    public static boolean matchesLightArea(String text) {
        return containsAny(text, "횃불 설치", "집 주변 밝게", "스폰 방지", "불 밝혀줘", "밝게 해줘");
    }

    public static boolean matchesBridgeGap(String text) {
        return containsAny(text, "다리 놔", "다리 만들어", "발판 깔아", "강 위로 다리");
    }

    public static boolean matchesFenceWall(String text) {
        return containsAny(text, "울타리 쳐", "울타리 만들어", "둘레막 만들어", "담장 만들어");
    }

    public static boolean matchesSmallStructure(String text) {
        return containsAny(text, "작은 집 지어줘", "간단한 구조물 만들어", "3×3 상자 만들어", "3x3 상자 만들어", "hollow box 만들어", "껍데기 집 만들어");
    }

    public static boolean matchesBlueprintLoad(String text) {
        return containsAny(text, "설계도 불러와", "청사진 써서", "저장된 구조물", "블루프린트로 지어", "설계도대로 지어");
    }

    public static boolean matchesReplaceMaterial(String text) {
        return containsAny(text, "흙 대신", "블록 교체", "재료 교체", "로 교체해");
    }

    public static boolean matchesFlattenArea(String text) {
        return containsAny(text, "평평하게", "평탄", "flatten area");
    }

    public static boolean matchesDigHere(String text) {
        return containsAny(text, "땅파", "땅 파", "dig here",
            "땅이나 파", "파줘", "파봐");
    }

    public static boolean matchesDigHereNegative(String text) {
        return containsAny(text, "감자", "씨앗");
    }

    public static boolean matchesTunnel(String text) {
        return containsAny(text,
            "터널 뚫어", "갱도 만들어", "앞으로 터널", "tunnel", "앞으로 쭉 파",
            "직선 터널", "갱도 파", "앞으로 파줘", "직진 굴착", "터널 뚫어줘", "길 내줘"
        );
    }

    public static boolean matchesResourceAreaSearch(String text) {
        return containsAny(text, "동굴 탐험해줘");
    }

    public static boolean matchesDeeperMining(String text) {
        return containsAny(text, "지하 파줘", "광산 더 깊이 파줘");
    }

    public static boolean matchesStairsDown(String text) {
        return containsAny(text,
            "계단 파", "아래로 계단", "광산 계단", "내려가는 길 만들어",
            "아래로 파 내려가", "내려가는 계단", "아래로 파줘", "내려가는 길",
            "계단 파줘", "지하로 내려가", "지하 파줘", "광산 더 깊이 파줘"
        );
    }

    public static boolean matchesQuarry(String text) {
        return containsAny(text, "채석장", "quarry", "사각형으로 파", "구역 파", "넓게 파줘", "구역 전체 파", "광산 만들어");
    }

    public static boolean matchesQuarryMeasured(String text) {
        return containsAny(text, "파줘");
    }

    // ── Private method helpers ────────────────────────────────────────────
    public static boolean matchesRecoverySafePlace(String text) {
        return containsAny(text, "안전한 데", "안전한 곳", "safe place");
    }

    public static boolean matchesBulkStorage(String text) {
        return containsAny(text, "전부", "모든", "다", "잔뜩", "광물", "아이템");
    }

    public static boolean matchesCaveExploration(String text) {
        return containsAny(text, "동굴", "cave");
    }

    // ── ContextResolver keyword checks (migrated from hardcoded Sets) ────

    // Proximal demonstratives: "여기", "이쪽", "이거"
    public static boolean matchesProximal(String text) {
        return containsAny(text, "여기", "이쪽", "이거");
    }

    // Distal demonstratives: "저기", "거기", "저쪽", "저거", "그거"
    public static boolean matchesDistal(String text) {
        return containsAny(text, "저기", "거기", "저쪽", "저거", "그거");
    }

    // Mine location keyword
    public static boolean matchesMineLocation(String text) {
        return containsAny(text, "광산");
    }

    // Portal location keyword
    public static boolean matchesPortalLocation(String text) {
        return containsAny(text, "포탈");
    }

    // Recent time references: "아까", "전에", "방금"
    public static boolean matchesRecentTimeReference(String text) {
        return containsAny(text, "아까", "전에", "방금");
    }

    // Maximum modifier: "최대한"
    public static boolean matchesMaximumModifier(String text) {
        return containsAny(text, "최대한");
    }

    // Delay modifier: "나중에", "천천히"
    public static boolean matchesDelayModifier(String text) {
        return containsAny(text, "나중에", "천천히");
    }

    // "여기에", "여기서" — build-here context
    public static boolean matchesBuildHere(String text) {
        return containsAny(text, "여기에", "여기서");
    }

    // Explore context: "뭐가 있지", "저쪽"
    public static boolean matchesExploreContext(String text) {
        return containsAny(text, "뭐가 있지", "저쪽");
    }

    // Farewell keywords: "잘 가", "이따 봐", "bye"
    public static boolean matchesFarewell(String text) {
        return containsAny(text, "잘 가", "이따 봐", "bye");
    }

    // Teaching keywords: "이렇게 해", "배워", "가르쳐"
    public static boolean matchesTeaching(String text) {
        return containsAny(text, "이렇게 해", "배워", "가르쳐");
    }

    // Prohibition keywords: "하지마", "하지 마", "줍지마", "줍지 마", "공격하지마", "don't", "never"
    public static boolean matchesProhibition(String text) {
        return containsAny(text, "하지마", "하지 마", "줍지마", "줍지 마", "캐지마", "캐지 마", "don't", "do not", "never");
    }

    public static boolean matchesProhibitionAttack(String text) {
        return containsAny(text, "공격하지", "공격 하지", "때리지", "때리지 마", "치지마", "치지 마", "don't attack", "never attack", "do not attack");
    }

    public static boolean matchesProhibitionPickup(String text) {
        return containsAny(text, "줍지", "줍지 마", "줍지마", "주워오지", "주워오지 마", "don't pick", "never pick", "do not pick");
    }

    public static boolean matchesProhibitionGather(String text) {
        return containsAny(text, "캐지", "캐지 마", "캐지마", "모으지", "모으지 마", "don't gather", "never gather", "do not gather", "don't mine", "never mine");
    }

    // Sit/Stand keywords
    public static boolean matchesSit(String text) {
        return containsAny(text, "앉아", "앉아줘", "앉아 봐", "sit", "sit down");
    }

    public static boolean matchesStand(String text) {
        return containsAny(text, "일어나", "일어서", "서줘", "서 봐", "stand", "stand up", "get up",
            "점프해", "점프", "뛰어", "jump");
    }

    // Brief duration: "잠깐", "잠시"
    public static boolean matchesBriefDuration(String text) {
        return containsAny(text, "잠깐", "잠시");
    }

    // Continuous duration: "계속", "쭉"
    public static boolean matchesContinuousDuration(String text) {
        return containsAny(text, "계속", "쭉");
    }

    // Small duration: "조금"
    public static boolean matchesSmallDuration(String text) {
        return containsAny(text, "조금");
    }

    // Long duration: "오래", "한참"
    public static boolean matchesLongDuration(String text) {
        return containsAny(text, "오래", "한참");
    }

    // Direction left: "왼쪽"
    public static boolean matchesDirectionLeft(String text) {
        return containsAny(text, "왼쪽");
    }

    // Direction right: "오른쪽"
    public static boolean matchesDirectionRight(String text) {
        return containsAny(text, "오른쪽");
    }

    // Direction forward: "앞"
    public static boolean matchesDirectionForward(String text) {
        return containsAny(text, "앞");
    }

    // Direction backward: "뒤"
    public static boolean matchesDirectionBackward(String text) {
        return containsAny(text, "뒤");
    }

    // Direction far: "저기"
    public static boolean matchesDirectionFar(String text) {
        return containsAny(text, "저기");
    }

    // Direction toward player: "이쪽"
    public static boolean matchesDirectionTowardPlayer(String text) {
        return containsAny(text, "이쪽");
    }

    // Idiom: pile quantity "한 무더기"
    public static boolean matchesIdiomPile(String text) {
        return containsAny(text, "한 무더기");
    }

    // Idiom: massive quantity "엄청 많이"
    public static boolean matchesIdiomMassive(String text) {
        return containsAny(text, "엄청 많이");
    }

    // Idiom: tiny quantity "살짝만"
    public static boolean matchesIdiomTiny(String text) {
        return containsAny(text, "살짝만");
    }

    // Idiom: moderate quantity "적당히"
    public static boolean matchesIdiomModerate(String text) {
        return containsAny(text, "적당히");
    }

    // Idiom: until complete "끝까지"
    public static boolean matchesIdiomUntilComplete(String text) {
        return containsAny(text, "끝까지");
    }

    // Slot: half stack "반 스택", "반스택"
    public static boolean matchesHalfStack(String text) {
        return containsAny(text, "반 스택", "반스택");
    }

    // Slot: full stack "한 스택", "스택", "가득"
    public static boolean matchesFullStack(String text) {
        return containsAny(text, "한 스택", "스택", "가득");
    }

    // Slot: a few "서너"
    public static boolean matchesSlotFew(String text) {
        return containsAny(text, "서너");
    }

    // Slot: a couple "두어"
    public static boolean matchesSlotCouple(String text) {
        return containsAny(text, "두어");
    }

    // Slot: some "몇 개", "몇개", "몇 블록", "몇블록"
    public static boolean matchesSlotSome(String text) {
        return containsAny(text, "몇 개", "몇개", "몇 블록", "몇블록");
    }

    // Slot: many "많이", "잔뜩", "최대한"
    public static boolean matchesSlotMany(String text) {
        return containsAny(text, "많이", "잔뜩", "최대한");
    }

    // Slot: a little "조금", "조금만", "살짝"
    public static boolean matchesSlotLittle(String text) {
        return containsAny(text, "조금", "조금만", "살짝");
    }

    // Implied food: "배고프다"
    public static boolean matchesImpliedFood(String text) {
        return containsAny(text, "배고프다");
    }

    // Joke pattern: "죽여줘" + "ㅋㅋ"
    public static boolean matchesJokeKill(String text) {
        return containsAny(text, "죽여줘");
    }

    public static boolean matchesJokeLaugh(String text) {
        return containsAny(text, "ㅋㅋ");
    }

    // "플레이어 앞"
    public static boolean matchesPlayerFront(String text) {
        return containsAny(text, "플레이어 앞");
    }

    // Conditional time: "밤이면"
    public static boolean matchesConditionNightTime(String text) {
        return containsAny(text, "밤이면");
    }

    // Conditional time: "낮이면"
    public static boolean matchesConditionDayTime(String text) {
        return containsAny(text, "낮이면");
    }

    // Repeat command: "반복"
    public static boolean matchesRepeatCommand(String text) {
        return containsAny(text, "반복");
    }

    // Correction: "말고"
    public static boolean matchesCorrectionExclude(String text) {
        return containsAny(text, "말고");
    }

    // Correction: starts with "아니"
    public static boolean matchesCorrectionNegative(String text) {
        if (text == null || text.isBlank()) return false;
        return text.trim().startsWith("아니");
    }

    // Resource shortage: "부족"
    public static boolean matchesResourceShortage(String text) {
        return containsAny(text, "부족");
    }

    // Hungry: "배고파"
    public static boolean matchesHungry(String text) {
        return containsAny(text, "배고파");
    }

    // Weak equipment: "약해", "장비"
    public static boolean matchesWeakEquipment(String text) {
        return containsAny(text, "약해", "장비");
    }

    // Breed animals: "기르자", "번식"
    public static boolean matchesBreedContext(String text) {
        return containsAny(text, "기르자", "번식");
    }

    // Structure types: "집", "탑", "다리"
    public static boolean matchesStructureHouse(String text) {
        return containsAny(text, "집");
    }

    public static boolean matchesStructureTower(String text) {
        return containsAny(text, "탑");
    }

    public static boolean matchesStructureBridge(String text) {
        return containsAny(text, "다리");
    }

    // Formality endings: "요", "습니다", "주세요"
    public static boolean matchesFormalSuffix(String text) {
        if (text == null || text.isBlank()) return false;
        String t = text.trim();
        return t.endsWith("요") || t.endsWith("습니다") || containsAny(text, "주세요");
    }

    // Multi-turn composition: "그걸로", "이어서"
    public static boolean matchesMultiTurnComposition(String text) {
        return containsAny(text, "그걸로", "그거", "이어서");
    }

    // Look direction references: "저 몹", "저기 있는 거"
    public static boolean matchesLookTarget(String text) {
        return containsAny(text, "저 몹", "저기 있는 거", "그거");
    }

    // Recent location references (compound phrases)
    public static boolean matchesRecentLocationReference(String text) {
        return containsAny(text, "아까 그 곳", "아까 그 위치", "방금 전 거기",
            "방금 전 그곳", "방금 거기", "아까 거기");
    }

    // Mining context: "채굴"
    public static boolean matchesMiningContext(String text) {
        return containsAny(text, "채굴");
    }

    // Building context: "건축", "지은", "구조물"
    public static boolean matchesBuildingContext(String text) {
        return containsAny(text, "건축", "지은", "구조물");
    }

    // Conversation history references: "아까 그곳", "이전에 말한 곳", "아까 거기"
    public static boolean matchesConversationHistoryLocation(String text) {
        return containsAny(text, "아까 그곳", "이전에 말한 곳", "아까 거기");
    }

    // Entity location: "있는 곳", "근처"
    public static boolean matchesEntityLocationContext(String text) {
        return containsAny(text, "있는 곳", "근처");
    }

    // "플레이어"
    public static boolean matchesPlayerKeyword(String text) {
        return containsAny(text, "플레이어");
    }

    // Village: "마을", "village"
    public static boolean matchesVillage(String text) {
        return containsAny(text, "마을", "village");
    }

    // Farm: "농장", "밭"
    public static boolean matchesFarmLocation(String text) {
        return containsAny(text, "농장", "밭");
    }

    // Home/shelter: "집", "기지", "은신처"
    public static boolean matchesHomeLocation(String text) {
        return containsAny(text, "집", "기지", "은신처");
    }

    // Shelter/building: "집", "기지", "은신처", "건물", "shelter"
    public static boolean matchesShelterLocation(String text) {
        return containsAny(text, "집", "기지", "은신처", "건물", "shelter");
    }

    // Emerald goal: "에메랄드", "emerald"
    public static boolean matchesGoalEmerald(String text) {
        return containsAny(text, "에메랄드", "emerald");
    }

    // House goal: "집", "house", "건축"
    public static boolean matchesGoalHouse(String text) {
        return containsAny(text, "집", "house", "건축");
    }

    // Wood goal: "나무", "wood"
    public static boolean matchesGoalWood(String text) {
        return containsAny(text, "나무", "wood");
    }

    // Goal trigger: "목표", "까지", "모아", "짓"
    public static boolean matchesGoalTrigger(String text) {
        return containsAny(text, "목표", "까지", "모아", "짓");
    }

    // Weather context: "비", "번개"
    public static boolean matchesWeatherContext(String text) {
        return containsAny(text, "비", "번개");
    }

    // Darkness/night context: "어두워", "밤"
    public static boolean matchesDarknessContext(String text) {
        return containsAny(text, "어두워", "밤");
    }

    // Danger context: "위험", "적"
    public static boolean matchesDangerContext(String text) {
        return containsAny(text, "위험", "적");
    }

    // Trade context: "팔아", "사"
    public static boolean matchesTradeContext(String text) {
        return containsAny(text, "팔아", "사");
    }

    // Proactive report: "danger", "attack"
    public static boolean matchesProactiveReportHigh(String text) {
        return containsAny(text, "danger", "attack");
    }

    // "가져와" — bring/fetch action
    public static boolean matchesBringAction(String text) {
        return containsAny(text, "가져와");
    }

    // "들어" — hold/equip action
    public static boolean matchesHoldAction(String text) {
        return containsAny(text, "들어");
    }

    // "검" — sword keyword
    public static boolean matchesSwordKeyword(String text) {
        return containsAny(text, "검");
    }

    // "만들어" — craft action
    public static boolean matchesCraftAction(String text) {
        return containsAny(text, "만들어");
    }

    // Sign keywords: "표지판"
    public static boolean matchesSignKeyword(String text) {
        return containsAny(text, "sign", "표지판");
    }

    // Jukebox keywords: "주크박스", "음악", "노래", "레코드"
    public static boolean matchesJukeboxKeyword(String text) {
        return containsAny(text, "jukebox", "record", "play music", "주크박스", "음악", "노래", "레코드");
    }

    public static boolean matchesPronounsThat(String text) {
        return containsAny(text, "그거", "그것", "아까 거", "방금 거");
    }

    public static boolean matchesLocationPronouns(String text) {
        return containsAny(text, "아까 그곳", "그 자리", "거기", "저기");
    }

    public static boolean matchesRepeatKeywords(String text) {
        return containsAny(text, "더 해", "계속 해", "한 번 더", "또 해");
    }

    public static boolean matchesStopKeywords(String text) {
        return containsAny(text, "그만", "멈춰", "중지", "스톱", "그만해");
    }

    public static boolean matchesRetryKeywords(String text) {
        return containsAny(text, "다시", "다시 해봐", "재시도", "한번만 더");
    }

    public static boolean matchesHighUrgencyContext(String text) {
        return containsAny(text, "빨리", "어서", "급해", "서둘러");
    }

    public static boolean matchesCriticalUrgencyContext(String text) {
        return containsAny(text, "지금 당장", "위험", "빨리빨리");
    }

    public static boolean matchesNegationKeywords(String text) {
        return containsAny(text, "하지 마", "말고", "그만", "멈춰", "안 해", "싫어");
    }

    public static boolean matchesPositiveConfirmation(String text) {
        return containsAny(text, "맞아", "응", "그래", "좋아", "오케이", "ㅇㅋ");
    }

    public static boolean matchesNegativeConfirmation(String text) {
        return containsAny(text, "아니", "아닌데", "아냐", "싫어", "아니야");
    }

    public static List<String> getExclamationWords() {
        return List.of("와", "오", "헐", "어", "우와");
    }

    public static Set<String> getConjunctions() {
        return Set.of("그리고", "그다음", "하고", "그리고나서", "다음에", "이랑", "랑");
    }

    public static List<String> getSequentialConjunctions() {
        return List.of("하고", "그리고", "이랑", "랑", "다음에");
    }

    public static List<String> getParallelKeywords() {
        return List.of("하면서", "면서", "하는 동안", "하는 사이");
    }

    public static List<String> getOrderKeywords() {
        return List.of("먼저", "그다음", "그 다음", "부터 하고", "후에");
    }

    public static List<String> getSubstitutionKeywords() {
        return List.of("대신", "말고");
    }

    public static Map<String, Integer> getQuantityApproximations() {
        return Map.ofEntries(
            Map.entry("한짐", 32),
            Map.entry("한 짐", 32),
            Map.entry("많이", 16),
            Map.entry("잔뜩", 24),
            Map.entry("좀", 5),
            Map.entry("조금", 3),
            Map.entry("약간", 3),
            Map.entry("몇 개", 4),
            Map.entry("최대한", 64)
        );
    }

    public static Map<String, long[]> getTimeExpressions() {
        return Map.ofEntries(
            Map.entry("아침", new long[]{0L, 2000L}),
            Map.entry("낮", new long[]{1000L, 12000L}),
            Map.entry("해질녘", new long[]{11000L, 13000L}),
            Map.entry("저녁", new long[]{12000L, 14000L}),
            Map.entry("밤", new long[]{13000L, 23000L}),
            Map.entry("새벽", new long[]{23000L, 24000L})
        );
    }

    public static Map<String, Integer> getRelativeTimeTicks() {
        return Map.ofEntries(
            Map.entry("바로", 0),
            Map.entry("지금", 0),
            Map.entry("곧", 40),
            Map.entry("좀 있다가", 100),
            Map.entry("이따가", 200),
            Map.entry("나중에", 600)
        );
    }

    public static Map<String, String> getLocationTypeKeywords() {
        return Map.ofEntries(
            Map.entry("광산", "mine"),
            Map.entry("밭", "farm"),
            Map.entry("농장", "farm"),
            Map.entry("집", "home"),
            Map.entry("기지", "home"),
            Map.entry("마을", "village"),
            Map.entry("던전", "dungeon"),
            Map.entry("포탈", "portal"),
            Map.entry("탑", "tower")
        );
    }

    public static Map<String, String> getVerbHints() {
        return Map.ofEntries(
            Map.entry("캐", "mine"),
            Map.entry("캐줘", "mine"),
            Map.entry("파", "dig"),
            Map.entry("짓", "build"),
            Map.entry("지어", "build"),
            Map.entry("만들", "craft"),
            Map.entry("심", "farm"),
            Map.entry("심어", "farm"),
            Map.entry("기르", "breed"),
            Map.entry("잡", "hunt"),
            Map.entry("잡아", "hunt"),
            Map.entry("모아", "gather"),
            Map.entry("거래", "trade"),
            Map.entry("팔아", "trade"),
            Map.entry("사", "trade"),
            Map.entry("탐험", "explore")
        );
    }

    public static Map<String, net.minecraft.util.math.Direction> getDirectionMap() {
        return Map.ofEntries(
            Map.entry("northeast", net.minecraft.util.math.Direction.NORTH),
            Map.entry("northwest", net.minecraft.util.math.Direction.NORTH),
            Map.entry("southeast", net.minecraft.util.math.Direction.SOUTH),
            Map.entry("southwest", net.minecraft.util.math.Direction.SOUTH),
            Map.entry("북동쪽", net.minecraft.util.math.Direction.NORTH),
            Map.entry("북서쪽", net.minecraft.util.math.Direction.NORTH),
            Map.entry("남동쪽", net.minecraft.util.math.Direction.SOUTH),
            Map.entry("남서쪽", net.minecraft.util.math.Direction.SOUTH),
            Map.entry("north", net.minecraft.util.math.Direction.NORTH),
            Map.entry("south", net.minecraft.util.math.Direction.SOUTH),
            Map.entry("east", net.minecraft.util.math.Direction.EAST),
            Map.entry("west", net.minecraft.util.math.Direction.WEST),
            Map.entry("북쪽", net.minecraft.util.math.Direction.NORTH),
            Map.entry("남쪽", net.minecraft.util.math.Direction.SOUTH),
            Map.entry("동쪽", net.minecraft.util.math.Direction.EAST),
            Map.entry("서쪽", net.minecraft.util.math.Direction.WEST),
            Map.entry("북", net.minecraft.util.math.Direction.NORTH),
            Map.entry("남", net.minecraft.util.math.Direction.SOUTH),
            Map.entry("동", net.minecraft.util.math.Direction.EAST),
            Map.entry("서", net.minecraft.util.math.Direction.WEST)
        );
    }

    // 아래 getter들은 과도기용입니다. 각 전용 클래스로 이전 후 제거 예정.
    // 새 코드에서는 RegistryLexicon 대신 전용 클래스를 직접 호출하세요.

    public static List<String> getFillerPhrases() {
        return List.of("음", "어", "그", "저기", "있잖아");
    }

    public static List<String> getExtendedFillerPhrases() {
        return List.of("ㅋㅋ", "하하", "아", "음", "그");
    }

    public static List<String> getVoiceLaughMarkers() {
        return List.of("ㅋ", "ㅎ");
    }

    public static boolean matchesCompanionAddress(String text) {
        String normalized = normalize(text);
        if (normalized.isBlank()) {
            return false;
        }
        for (String marker : List.of("동료", "컴패니언", "companion", "ai")) {
            if (normalized.equals(marker) || normalized.startsWith(marker + " ")) {
                return true;
            }
        }
        return false;
    }

    public static List<String> getHighUrgencyKeywords() {
        return List.of("빨리", "급해", "당장", "즉시", "서둘러");
    }

    public static List<String> getLowUrgencyKeywords() {
        return List.of("천천히", "느긋하게", "급하지 않게", "여유 있게");
    }

    public static List<String> getInterrogativeSuffixes() {
        return List.of("야?", "니?", "어?", "나?", "까?", "어디야?", "있어?");
    }

    public static List<String> getExclamationPatterns() {
        return List.of("젠장", "아씨", "헐", "와", "아이씨", "제발");
    }

    public static List<String> getSequenceConjunctions() {
        return List.of("하고 나서", "고 나서", "그 다음에", "이후에", "다음엔", "그리고");
    }

    public static List<String> getNegationSuffixes() {
        return List.of("하지 마", "하지말아", "하지말고", "그만해", "멈춰", "말고");
    }

    public static List<String> getNegationPrefixes() {
        return List.of("절대", "아예", "제발");
    }

    // ── Abbreviation expansion ─────────────────────────────────────────────
    private static final Map<String, String> ABBREVIATION = new LinkedHashMap<>();
    static {
        ABBREVIATION.put("다이아", "다이아몬드");
        ABBREVIATION.put("옵시", "흑요석");
        ABBREVIATION.put("금곡", "금 곡괭이");
        ABBREVIATION.put("철곡", "철 곡괭이");
        ABBREVIATION.put("석영", "네더 석영");
    }

    /** Return abbreviation map (insertion-order, longer-first). */
    public static Map<String, String> getAbbreviations() {
        return Map.copyOf(ABBREVIATION);
    }

    // ── Conversation repair markers ────────────────────────────────────────
    public static List<String> getRepairMarkers() {
        return List.of("아니 그게 아니라", "아니 말고", "정정", "다시 말할게");
    }

    // ── Negation detection ─────────────────────────────────────────────────
    public static List<String> getNegationStrippingPrefixes() {
        return List.of("절대 ", "아예 ", "제발 ");
    }

    public static Map<String, String> getNegationReplacements() {
        Map<String, String> map = new LinkedHashMap<>();
        map.put("가지 마", "가");
        map.put("오지 마", "오");
        map.put("하지 마", "");
        map.put("하지말아", "");
        map.put("하지말고", "");
        map.put("그만해", "");
        map.put("멈춰", "");
        map.put("말고", "");
        map.put("지 마", "");
        map.put("지마", "");
        map.put("해줘", "");
        return Map.copyOf(map);
    }

    public static List<String> getNegationActionMarkers() {
        return List.of("하지 마", "하지마", "지 마", "지마", "그만", "멈춰");
    }

    public static boolean matchesNegationStop(String text) {
        return containsAny(text, "그만", "멈춰");
    }

    public static boolean matchesNegationProhibit(String text) {
        return containsAny(text, "지 마", "하지 마", "말고");
    }

    // ── Direction keywords ─────────────────────────────────────────────────
    public static boolean matchesDirectionNortheast(String text) {
        return containsAny(text, "북동");
    }

    public static boolean matchesDirectionNorthwest(String text) {
        return containsAny(text, "북서");
    }

    public static boolean matchesDirectionSoutheast(String text) {
        return containsAny(text, "남동");
    }

    public static boolean matchesDirectionSouthwest(String text) {
        return containsAny(text, "남서");
    }

    public static boolean matchesDirectionNorth(String text) {
        return containsAny(text, "북쪽", "북으로");
    }

    public static boolean matchesDirectionSouth(String text) {
        return containsAny(text, "남쪽", "남으로");
    }

    public static boolean matchesDirectionEast(String text) {
        return containsAny(text, "동쪽", "동으로", "동쪽으로");
    }

    public static boolean matchesDirectionWest(String text) {
        return containsAny(text, "서쪽", "서으로", "서쪽으로");
    }

    public static boolean matchesDirectionUp(String text) {
        return containsAny(text, "위", "위쪽");
    }

    public static boolean matchesDirectionDown(String text) {
        return containsAny(text, "아래", "밑");
    }

    public static boolean matchesRelativeForward(String text) {
        return containsAny(text, "앞");
    }

    public static boolean matchesRelativeBackward(String text) {
        return containsAny(text, "뒤");
    }

    public static boolean matchesRelativeLeft(String text) {
        return containsAny(text, "왼");
    }

    public static boolean matchesRelativeRight(String text) {
        return containsAny(text, "오른");
    }

    // ── Exclamation keywords ───────────────────────────────────────────────
    public static List<String> getExclamationMarkers() {
        return List.of("와", "우와", "대박", "헐");
    }

    public static boolean matchesExclFear(String text) {
        return containsAny(text, "으악", "악");
    }

    public static boolean matchesExclSurprise(String text) {
        return containsAny(text, "와", "우와");
    }

    public static boolean matchesExclJoy(String text) {
        return containsAny(text, "오", "좋");
    }

    // ── Target reference keywords ──────────────────────────────────────────
    public static List<String> getTargetNearMarkers() {
        return List.of("가장 가까운", "제일 가까운");
    }

    public static boolean matchesTargetAll(String text) {
        return containsAny(text, "모든 적", "전부");
    }

    public static boolean matchesTargetSelf(String text) {
        return containsAny(text, "나", "내");
    }

    public static boolean matchesTargetDeictic(String text) {
        return containsAny(text, "저", "그");
    }

    public static boolean matchesTargetZombie(String text) {
        return containsAny(text, "좀비");
    }

    public static boolean matchesTargetBlock(String text) {
        return containsAny(text, "블록", "돌", "나무");
    }

    public static boolean matchesTargetProximal(String text) {
        if (text == null || text.isBlank()) return false;
        String lower = text.toLowerCase(Locale.ROOT);
        return lower.contains("이 ") || lower.startsWith("이");
    }

    // ── Compound command delimiters ────────────────────────────────────────
    public static List<String> getCompoundDelimiters() {
        return List.of("하고", "그리고", "다음에", "이후에");
    }

    public static boolean matchesParallelExecution(String text) {
        return containsAny(text, "동시에", "하면서");
    }

    // ── Conversation reference pronouns ────────────────────────────────────
    public static Set<String> getConversationPronouns() {
        return Set.of("그거", "거기", "아까", "그것", "저기");
    }

    public static String getPronounThis() {
        return "이거";
    }

    public static String getPronounThat() {
        return "그거";
    }

    public static String getPronounIt() {
        return "저거";
    }

    // ── Implicit intent keywords ───────────────────────────────────────────
    public static Map<String, String> getImplicitIntentMap() {
        Map<String, String> map = new LinkedHashMap<>();
        map.put("배고파", "gather:food");
        map.put("어두워", "build:light_area");
        map.put("위험해", "observe:hazard_scan");
        return Map.copyOf(map);
    }

    public static List<String> getExplicitCommandMarkers() {
        return List.of("해줘", "해", "가", "찾아", "만들어", "지어");
    }

    public static boolean matchesImplicitMining(String text) {
        return containsAny(text, "mine", "채굴");
    }

    public static boolean matchesImplicitCombat(String text) {
        return containsAny(text, "combat", "전투");
    }

    // ── Incomplete sentence markers ────────────────────────────────────────
    public static List<String> getIncompleteSentenceTrailingMarkers() {
        return List.of("...", "저기", "있잖아", "그게", "좀", "그거", "음..");
    }

    public static boolean matchesIncompleteSentenceEnding(String text) {
        return containsAny(text, "좀", "그거");
    }

    // ── Time expression keywords ───────────────────────────────────────────
    public static boolean matchesTimeSoon(String text) {
        return containsAny(text, TIME_SOON_MARKERS);
    }

    public static boolean matchesTimeLater(String text) {
        return containsAny(text, TIME_LATER_MARKERS);
    }

    public static boolean matchesTimeNow(String text) {
        return containsAny(text, TIME_NOW_MARKERS);
    }

    public static boolean matchesTimeWaitMoment(String text) {
        return containsAny(text, TIME_WAIT_MOMENT_MARKERS);
    }

    public static boolean matchesTimeContinue(String text) {
        return containsAny(text, TIME_CONTINUE_MARKERS);
    }

    public static boolean matchesTimeMorning(String text) {
        return containsAny(text, "아침");
    }

    public static boolean matchesTimeNoon(String text) {
        return containsAny(text, "낮");
    }

    public static boolean matchesTimeNight(String text) {
        return containsAny(text, "밤");
    }

    public static boolean matchesTimeEvening(String text) {
        return containsAny(text, "저녁");
    }

    // ── Urgency inference keywords ─────────────────────────────────────────
    public static boolean matchesUrgencyCritical(String text) {
        return containsAny(text, "위험", "지금 당장", "살려");
    }

    public static boolean matchesUrgencyHigh(String text) {
        return containsAny(text, "빨리", "급해", "어서");
    }

    public static boolean matchesUrgencyLow(String text) {
        return containsAny(text, "천천히", "나중에");
    }

    // ── Conditional command markers ────────────────────────────────────────
    public static List<String> getConditionMarkers() {
        return List.of("오면", "되면", "나타나면");
    }

    public static List<String> getTimeConditionMarkers() {
        return List.of("밤 되면", "아침 되면", "낮 되면");
    }

    public static boolean matchesConditionWeather(String text) {
        return containsAny(text, "비", "rain");
    }

    public static boolean matchesConditionTime(String text) {
        return containsAny(text, "밤", "아침", "낮");
    }

    public static boolean matchesConditionHealth(String text) {
        return containsAny(text, "체력", "health");
    }

    public static boolean matchesConditionValueNight(String text) {
        return containsAny(text, "밤");
    }

    public static boolean matchesConditionValueMorning(String text) {
        return containsAny(text, "아침");
    }

    public static boolean matchesConditionValueNoon(String text) {
        return containsAny(text, "낮");
    }

    // ── Quantity keywords ──────────────────────────────────────────────────
    public static boolean matchesQuantityAll(String text) {
        return containsAny(text, "전부");
    }

    public static boolean matchesQuantityMany(String text) {
        return containsAny(text, "많이");
    }

    public static boolean matchesQuantityFew(String text) {
        return containsAny(text, "조금");
    }

    public static boolean matchesQuantityHalf(String text) {
        return containsAny(text, "반");
    }

    public static boolean matchesQuantityMore(String text) {
        return containsAny(text, "좀 더", "더");
    }

    public static boolean matchesQuantityALittle(String text) {
        return containsAny(text, "조금만", "조금");
    }

    public static boolean matchesQuantityLess(String text) {
        return containsAny(text, "덜", "적게");
    }

    // ── Undo / Redo keywords ───────────────────────────────────────────────
    public static boolean matchesUndo(String text) {
        return containsAny(text, "되돌려", "취소", "원래대로");
    }

    public static boolean matchesRedo(String text) {
        return containsAny(text, "다시 해", "재실행", "다시해");
    }

    // ── Command modifier keywords ──────────────────────────────────────────
    public static boolean matchesModifierFast(String text) {
        return containsAny(text, "빨리");
    }

    public static boolean matchesModifierSlow(String text) {
        return containsAny(text, "천천히");
    }

    public static boolean matchesModifierCareful(String text) {
        return containsAny(text, "조심");
    }

    // ── Sentiment keywords ─────────────────────────────────────────────────
    public static List<String> getPraiseMarkers() {
        return List.of("잘했어", "좋아", "훌륭해", "대단해");
    }

    public static List<String> getStrongPraiseMarkers() {
        return List.of("완벽", "천재", "감동", "레전드", "최고야");
    }

    public static List<String> getCriticismMarkers() {
        return List.of("못하네", "못했", "못해", "별로", "왜 이래", "실망", "싫어", "나빠");
    }

    public static List<String> getStrongCriticismMarkers() {
        return List.of("최악", "답답", "엉망", "짜증", "형편없어");
    }

    public static List<String> getGratitudeMarkers() {
        return List.of("고마워", "감사", "땡큐");
    }

    public static List<String> getApologyMarkers() {
        return List.of("미안", "미안해", "죄송", "잘못했어");
    }

    public static List<String> getNonSentimentRequestMarkers() {
        return List.of("해줘", "가줘", "캐줘", "모아줘", "지어줘");
    }

    public static boolean matchesPraiseKeyword(String text) {
        return getPraiseMarkers().stream().anyMatch(marker -> containsAny(text, marker));
    }

    public static boolean matchesStrongPraiseKeyword(String text) {
        return getStrongPraiseMarkers().stream().anyMatch(marker -> containsAny(text, marker));
    }

    public static boolean matchesCriticismKeyword(String text) {
        return getCriticismMarkers().stream().anyMatch(marker -> containsAny(text, marker));
    }

    public static boolean matchesStrongCriticismKeyword(String text) {
        return getStrongCriticismMarkers().stream().anyMatch(marker -> containsAny(text, marker));
    }

    public static boolean matchesSentimentRequestLike(String text) {
        return getNonSentimentRequestMarkers().stream().anyMatch(marker -> containsAny(text, marker));
    }

    // ── Emotion expression keywords ────────────────────────────────────────
    public static Map<String, String> getEmotionKeywords() {
        Map<String, String> map = new LinkedHashMap<>();
        map.put("무서워", "afraid");
        map.put("좋아", "happy");
        map.put("화나", "angry");
        map.put("불안", "anxious");
        return Map.copyOf(map);
    }

    public static boolean matchesEmphasis(String text) {
        return containsAny(text, "너무");
    }

    public static boolean matchesToneUrgent(String text) {
        return containsAny(text, "빨리", "위험", "도와");
    }

    public static boolean matchesTonePositive(String text) {
        return containsAny(text, "좋아", "고마워", "잘했어");
    }

    public static boolean matchesToneNegative(String text) {
        return containsAny(text, "싫어", "못", "별로");
    }

    // ── Clarification response keywords ────────────────────────────────────
    public static boolean matchesClarificationFirst(String text) {
        return containsAny(text, "첫");
    }

    public static boolean matchesClarificationSecond(String text) {
        return containsAny(text, "둘");
    }

    private static String resolve(String text, Map<String, String> map) {
        if (text == null || text.isBlank()) return "";
        String lower = text.toLowerCase(Locale.ROOT);
        for (Map.Entry<String, String> e : map.entrySet()) {
            if (lower.contains(e.getKey())) return e.getValue();
        }
        return "";
    }

    private static String normalize(String text) {
        if (text == null) {
            return "";
        }
        return text.toLowerCase(Locale.ROOT).trim();
    }

    private static String normalizeCanonicalId(String canonicalId) {
        if (canonicalId == null) {
            return "";
        }
        return canonicalId.toLowerCase(Locale.ROOT)
            .replace("minecraft:", "")
            .replace("item.minecraft.", "")
            .replace("block.minecraft.", "")
            .trim();
    }

    private static boolean containsAny(String text, String... needles) {
        if (text == null || text.isBlank() || needles == null || needles.length == 0) {
            return false;
        }
        String lower = text.toLowerCase(Locale.ROOT);
        for (String needle : needles) {
            if (needle != null && !needle.isBlank() && lower.contains(needle.toLowerCase(Locale.ROOT))) {
                return true;
            }
        }
        return false;
    }

    private static void entity(String canonical, String... synonyms) {
        for (String s : synonyms) ENTITY.put(s.toLowerCase(Locale.ROOT), canonical);
    }

    private static void block(String canonical, String... synonyms) {
        for (String s : synonyms) BLOCK.put(s.toLowerCase(Locale.ROOT), canonical);
    }

    private static void item(String canonical, String... synonyms) {
        for (String s : synonyms) ITEM.put(s.toLowerCase(Locale.ROOT), canonical);
    }

    private static void interactable(String canonical, String... synonyms) {
        for (String s : synonyms) INTERACTABLE.put(s.toLowerCase(Locale.ROOT), canonical);
    }
}
