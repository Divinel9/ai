package dev.aicompanion.mod.action;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

final class ActionRegistryDigFallbackTest {
    @Test
    void resolvesExplicitDigTaskWhenProvided() {
        assertEquals("mine stone near player", ActionRegistry.resolveDigTask("mine stone near player", 49));
    }

    @Test
    void synthesizesSquareAreaDigTaskFromRequestedCount() {
        assertEquals("dig 7x7 area", ActionRegistry.resolveDigTask("", 49));
        assertEquals("dig 3x3 area", ActionRegistry.resolveDigTask("", 9));
    }

    @Test
    void synthesizesGenericDigTaskWhenAreaCountIsNotPerfectSquare() {
        assertEquals("dig area near player", ActionRegistry.resolveDigTask("", 12));
        assertEquals("dig near player", ActionRegistry.resolveDigTask("", 0));
    }

    @Test
    void synthesizesSquareAreaDigTaskFromOriginalMessageWhenCountIsMissing() {
        assertEquals("dig 7x7 area", ActionRegistry.resolveDigTask("", 0, "dig 7x7 area here"));
        assertEquals("dig near player", ActionRegistry.resolveDigTask("", 0, "dig here"));
    }

    @Test
    void infersRequestedDigCountFromOriginalMessageWhenPlannerCountIsMissing() {
        assertEquals(3, ActionRegistry.resolveRequestedDigAmount(0, "mine 3 blocks here"));
        assertEquals(2, ActionRegistry.resolveRequestedDigAmount(0, "\uCCA0\uAD11\uC11D \uB450 \uAC1C \uCE90"));
        assertEquals(3, ActionRegistry.resolveRequestedDigAmount(0, "\uC800 \uBE14\uB85D \uC138 \uAC1C \uAE68"));
        assertEquals(4, ActionRegistry.resolveRequestedDigAmount(0, "break four blocks there"));
        assertEquals(9, ActionRegistry.resolveRequestedDigAmount(0, "\uC5EC\uAE30 3x3 \uD30C"));
    }

    @Test
    void keepsExplicitDigCountWhenPlannerAlreadyProvidedOne() {
        assertEquals(5, ActionRegistry.resolveRequestedDigAmount(5, "\uB3CC 3\uAC1C \uCE90"));
    }

    @Test
    void reroutesOreLikeGatherTargetsIntoDigTasks() {
        assertEquals("mine iron ore near player", ActionRegistry.inferDigTaskFromGatherTarget("iron"));
        assertEquals("mine coal ore near player", ActionRegistry.inferDigTaskFromGatherTarget("coal"));
        assertEquals("mine diamond ore near player", ActionRegistry.inferDigTaskFromGatherTarget("diamond"));
        assertEquals("mine redstone ore near player", ActionRegistry.inferDigTaskFromGatherTarget("레드스톤"));
        assertEquals("mine gravel near player", ActionRegistry.inferDigTaskFromGatherTarget("gravel"));
        assertEquals("mine stone near player", ActionRegistry.inferDigTaskFromGatherTarget("stone"));
        assertEquals("dig deepslate near player", ActionRegistry.inferDigTaskFromGatherTarget("deepslate"));
        assertEquals("dig deepslate near player", ActionRegistry.inferDigTaskFromGatherTarget("cobbled deepslate"));
        assertEquals("dig deepslate near player", ActionRegistry.inferDigTaskFromGatherTarget("\uC2EC\uCE35 \uC870\uC57D\uB3CC"));
        assertEquals("dig mud near player", ActionRegistry.inferDigTaskFromGatherTarget("mud"));
        assertEquals("dig netherrack near player", ActionRegistry.inferDigTaskFromGatherTarget("netherrack"));
        assertEquals("dig netherrack near player", ActionRegistry.inferDigTaskFromGatherTarget("\uB124\uB354\uB799"));
        assertEquals("dig blackstone near player", ActionRegistry.inferDigTaskFromGatherTarget("blackstone"));
        assertEquals("dig blackstone near player", ActionRegistry.inferDigTaskFromGatherTarget("\uD751\uC554\uC11D"));
        assertEquals("dig basalt near player", ActionRegistry.inferDigTaskFromGatherTarget("basalt"));
        assertEquals("dig basalt near player", ActionRegistry.inferDigTaskFromGatherTarget("\uD604\uBB34\uC554"));
        assertEquals("dig magma block near player", ActionRegistry.inferDigTaskFromGatherTarget("magma block"));
        assertEquals("dig magma block near player", ActionRegistry.inferDigTaskFromGatherTarget("\uB9C8\uADF8\uB9C8 \uBE14\uB85D"));
        assertEquals("dig end stone near player", ActionRegistry.inferDigTaskFromGatherTarget("end stone"));
        assertEquals("dig end stone near player", ActionRegistry.inferDigTaskFromGatherTarget("\uC5D4\uB4DC\uC2A4\uD1A4"));
        assertEquals("dig prismarine near player", ActionRegistry.inferDigTaskFromGatherTarget("prismarine"));
        assertEquals("dig prismarine near player", ActionRegistry.inferDigTaskFromGatherTarget("\uD504\uB9AC\uC988\uBA38\uB9B0"));
        assertEquals("dig calcite near player", ActionRegistry.inferDigTaskFromGatherTarget("calcite"));
        assertEquals("dig calcite near player", ActionRegistry.inferDigTaskFromGatherTarget("\uBC29\uD574\uC11D"));
        assertEquals("dig tuff near player", ActionRegistry.inferDigTaskFromGatherTarget("tuff"));
        assertEquals("dig tuff near player", ActionRegistry.inferDigTaskFromGatherTarget("\uC751\uD68C\uC554"));
        assertEquals("dig dripstone block near player", ActionRegistry.inferDigTaskFromGatherTarget("dripstone block"));
        assertEquals("dig dripstone block near player", ActionRegistry.inferDigTaskFromGatherTarget("\uC810\uC801\uC11D \uBE14\uB85D"));
        assertEquals("dig andesite near player", ActionRegistry.inferDigTaskFromGatherTarget("andesite"));
        assertEquals("dig andesite near player", ActionRegistry.inferDigTaskFromGatherTarget("\uC548\uC0B0\uC554"));
        assertEquals("dig diorite near player", ActionRegistry.inferDigTaskFromGatherTarget("diorite"));
        assertEquals("dig diorite near player", ActionRegistry.inferDigTaskFromGatherTarget("\uC12C\uB85D\uC554"));
        assertEquals("dig granite near player", ActionRegistry.inferDigTaskFromGatherTarget("granite"));
        assertEquals("dig granite near player", ActionRegistry.inferDigTaskFromGatherTarget("\uD654\uAC15\uC554"));
        assertEquals("dig bone block near player", ActionRegistry.inferDigTaskFromGatherTarget("bone block"));
        assertEquals("dig bone block near player", ActionRegistry.inferDigTaskFromGatherTarget("\uBF08 \uBE14\uB85D"));
        assertEquals("dig target block near player", ActionRegistry.inferDigTaskFromGatherTarget("target block"));
        assertEquals("dig target block near player", ActionRegistry.inferDigTaskFromGatherTarget("\uD45C\uC801 \uBE14\uB85D"));
        assertEquals("dig honeycomb block near player", ActionRegistry.inferDigTaskFromGatherTarget("honeycomb block"));
        assertEquals("dig honeycomb block near player", ActionRegistry.inferDigTaskFromGatherTarget("\uBC8C\uC9D1 \uBE14\uB85D"));
        assertEquals("dig nether wart block near player", ActionRegistry.inferDigTaskFromGatherTarget("nether wart block"));
        assertEquals("dig nether wart block near player", ActionRegistry.inferDigTaskFromGatherTarget("\uB124\uB354 \uC640\uD2B8 \uBE14\uB85D"));
        assertEquals("dig warped wart block near player", ActionRegistry.inferDigTaskFromGatherTarget("warped wart block"));
        assertEquals("dig warped wart block near player", ActionRegistry.inferDigTaskFromGatherTarget("\uB4A4\uD2C0\uB9B0 \uC640\uD2B8 \uBE14\uB85D"));
        assertEquals("dig shroomlight near player", ActionRegistry.inferDigTaskFromGatherTarget("shroomlight"));
        assertEquals("dig shroomlight near player", ActionRegistry.inferDigTaskFromGatherTarget("\uC26C\uB8F8\uB77C\uC774\uD2B8"));
        assertEquals("dig glowstone near player", ActionRegistry.inferDigTaskFromGatherTarget("glowstone"));
        assertEquals("dig glowstone near player", ActionRegistry.inferDigTaskFromGatherTarget("\uBC1C\uAD11\uC11D"));
        assertEquals("dig slime block near player", ActionRegistry.inferDigTaskFromGatherTarget("slime block"));
        assertEquals("dig slime block near player", ActionRegistry.inferDigTaskFromGatherTarget("\uC2AC\uB77C\uC784 \uBE14\uB85D"));
        assertEquals("dig honey block near player", ActionRegistry.inferDigTaskFromGatherTarget("honey block"));
        assertEquals("dig honey block near player", ActionRegistry.inferDigTaskFromGatherTarget("\uAFC0 \uBE14\uB85D"));
        assertEquals("dig brick block near player", ActionRegistry.inferDigTaskFromGatherTarget("brick block"));
        assertEquals("dig brick block near player", ActionRegistry.inferDigTaskFromGatherTarget("\uBCBD\uB3CC \uBE14\uB85D"));
        assertEquals("dig coal block near player", ActionRegistry.inferDigTaskFromGatherTarget("coal block"));
        assertEquals("dig coal block near player", ActionRegistry.inferDigTaskFromGatherTarget("\uC11D\uD0C4 \uBE14\uB85D"));
        assertEquals("dig redstone block near player", ActionRegistry.inferDigTaskFromGatherTarget("redstone block"));
        assertEquals("dig redstone block near player", ActionRegistry.inferDigTaskFromGatherTarget("\uB808\uB4DC\uC2A4\uD1A4 \uBE14\uB85D"));
        assertEquals("dig gold block near player", ActionRegistry.inferDigTaskFromGatherTarget("gold block"));
        assertEquals("dig gold block near player", ActionRegistry.inferDigTaskFromGatherTarget("\uAE08 \uBE14\uB85D"));
        assertEquals("dig mossy stone bricks near player", ActionRegistry.inferDigTaskFromGatherTarget("mossy stone bricks"));
        assertEquals("dig mossy stone bricks near player", ActionRegistry.inferDigTaskFromGatherTarget("\uC774\uB07C \uB080 \uC11D\uC7AC \uBCBD\uB3CC"));
        assertEquals("dig chiseled stone bricks near player", ActionRegistry.inferDigTaskFromGatherTarget("chiseled stone bricks"));
        assertEquals("dig chiseled stone bricks near player", ActionRegistry.inferDigTaskFromGatherTarget("\uC870\uAC01\uB41C \uC11D\uC7AC \uBCBD\uB3CC"));
        assertEquals("dig chiseled deepslate near player", ActionRegistry.inferDigTaskFromGatherTarget("chiseled deepslate"));
        assertEquals("dig chiseled deepslate near player", ActionRegistry.inferDigTaskFromGatherTarget("\uC870\uAC01\uB41C \uC2EC\uCE35\uC554"));
        assertEquals("dig deepslate bricks near player", ActionRegistry.inferDigTaskFromGatherTarget("deepslate bricks"));
        assertEquals("dig deepslate bricks near player", ActionRegistry.inferDigTaskFromGatherTarget("\uC2EC\uCE35\uC554 \uBCBD\uB3CC"));
        assertEquals("dig polished deepslate near player", ActionRegistry.inferDigTaskFromGatherTarget("polished deepslate"));
        assertEquals("dig polished deepslate near player", ActionRegistry.inferDigTaskFromGatherTarget("\uB9E4\uB044\uB7EC\uC6B4 \uC2EC\uCE35\uC554"));
        assertEquals("dig deepslate tiles near player", ActionRegistry.inferDigTaskFromGatherTarget("deepslate tiles"));
        assertEquals("dig deepslate tiles near player", ActionRegistry.inferDigTaskFromGatherTarget("\uC2EC\uCE35\uC554 \uD0C0\uC77C"));
        assertEquals("dig cracked deepslate tiles near player", ActionRegistry.inferDigTaskFromGatherTarget("cracked deepslate tiles"));
        assertEquals("dig cracked deepslate tiles near player", ActionRegistry.inferDigTaskFromGatherTarget("\uAE08 \uAC04 \uC2EC\uCE35\uC554 \uD0C0\uC77C"));
        assertEquals("dig cracked deepslate bricks near player", ActionRegistry.inferDigTaskFromGatherTarget("cracked deepslate bricks"));
        assertEquals("dig cracked deepslate bricks near player", ActionRegistry.inferDigTaskFromGatherTarget("\uAE08 \uAC04 \uC2EC\uCE35\uC554 \uBCBD\uB3CC"));
        assertEquals("dig cracked stone bricks near player", ActionRegistry.inferDigTaskFromGatherTarget("cracked stone bricks"));
        assertEquals("dig cracked stone bricks near player", ActionRegistry.inferDigTaskFromGatherTarget("\uAE08 \uAC04 \uC11D\uC7AC \uBCBD\uB3CC"));
        assertEquals("dig tuff bricks near player", ActionRegistry.inferDigTaskFromGatherTarget("tuff bricks"));
        assertEquals("dig tuff bricks near player", ActionRegistry.inferDigTaskFromGatherTarget("\uC751\uD68C\uC554 \uBCBD\uB3CC"));
        assertEquals("dig tuff tiles near player", ActionRegistry.inferDigTaskFromGatherTarget("tuff tiles"));
        assertEquals("dig tuff tiles near player", ActionRegistry.inferDigTaskFromGatherTarget("\uC751\uD68C\uC554 \uD0C0\uC77C"));
        assertEquals("dig stone bricks near player", ActionRegistry.inferDigTaskFromGatherTarget("stone bricks"));
        assertEquals("dig stone bricks near player", ActionRegistry.inferDigTaskFromGatherTarget("\uC11D\uC7AC \uBCBD\uB3CC"));
        assertEquals("dig prismarine near player", ActionRegistry.inferDigTaskFromGatherTarget("prismarine"));
        assertEquals("dig prismarine near player", ActionRegistry.inferDigTaskFromGatherTarget("\uD504\uB9AC\uC988\uBA38\uB9B0"));
        assertEquals("dig dark prismarine near player", ActionRegistry.inferDigTaskFromGatherTarget("dark prismarine"));
        assertEquals("dig dark prismarine near player", ActionRegistry.inferDigTaskFromGatherTarget("\uC5B4\uB450\uC6B4 \uD504\uB9AC\uC988\uBA38\uB9B0"));
        assertEquals("dig prismarine bricks near player", ActionRegistry.inferDigTaskFromGatherTarget("prismarine bricks"));
        assertEquals("dig prismarine bricks near player", ActionRegistry.inferDigTaskFromGatherTarget("\uD504\uB9AC\uC988\uBA38\uB9B0 \uBCBD\uB3CC"));
        assertEquals("dig sea lantern near player", ActionRegistry.inferDigTaskFromGatherTarget("sea lantern"));
        assertEquals("dig sea lantern near player", ActionRegistry.inferDigTaskFromGatherTarget("\uBC14\uB2E4 \uB79C\uD134"));
        assertEquals("dig wet sponge near player", ActionRegistry.inferDigTaskFromGatherTarget("wet sponge"));
        assertEquals("dig wet sponge near player", ActionRegistry.inferDigTaskFromGatherTarget("\uC816\uC740 \uC2A4\uD3F0\uC9C0"));
        assertEquals("dig sponge near player", ActionRegistry.inferDigTaskFromGatherTarget("sponge"));
        assertEquals("dig sponge near player", ActionRegistry.inferDigTaskFromGatherTarget("\uC2A4\uD3F0\uC9C0"));
        assertEquals("dig carved pumpkin near player", ActionRegistry.inferDigTaskFromGatherTarget("carved pumpkin"));
        assertEquals("dig carved pumpkin near player", ActionRegistry.inferDigTaskFromGatherTarget("\uC870\uAC01\uB41C \uD638\uBC15"));
        assertEquals("dig jack o lantern near player", ActionRegistry.inferDigTaskFromGatherTarget("jack o lantern"));
        assertEquals("dig jack o lantern near player", ActionRegistry.inferDigTaskFromGatherTarget("jack o'lantern"));
        assertEquals("dig jack o lantern near player", ActionRegistry.inferDigTaskFromGatherTarget("\uC7AD\uC624\uB79C\uD134"));
        assertEquals("dig pumpkin near player", ActionRegistry.inferDigTaskFromGatherTarget("pumpkin"));
        assertEquals("dig pumpkin near player", ActionRegistry.inferDigTaskFromGatherTarget("\uD638\uBC15"));
        assertEquals("dig cactus near player", ActionRegistry.inferDigTaskFromGatherTarget("cactus"));
        assertEquals("dig cactus near player", ActionRegistry.inferDigTaskFromGatherTarget("\uC120\uC778\uC7A5"));
        assertEquals("dig crafting table near player", ActionRegistry.inferDigTaskFromGatherTarget("crafting table"));
        assertEquals("dig crafting table near player", ActionRegistry.inferDigTaskFromGatherTarget("\uC791\uC5C5\uB300"));
        assertEquals("dig purpur block near player", ActionRegistry.inferDigTaskFromGatherTarget("purpur block"));
        assertEquals("dig purpur block near player", ActionRegistry.inferDigTaskFromGatherTarget("\uD37C\uD37C \uBE14\uB85D"));
        assertEquals("dig raw gold block near player", ActionRegistry.inferDigTaskFromGatherTarget("raw gold block"));
        assertEquals("dig raw gold block near player", ActionRegistry.inferDigTaskFromGatherTarget("\uC870\uAE08 \uBE14\uB85D"));
        assertEquals("dig raw copper block near player", ActionRegistry.inferDigTaskFromGatherTarget("raw copper block"));
        assertEquals("dig raw copper block near player", ActionRegistry.inferDigTaskFromGatherTarget("\uC870\uAD6C\uB9AC \uBE14\uB85D"));
        assertEquals("dig raw iron block near player", ActionRegistry.inferDigTaskFromGatherTarget("raw iron block"));
        assertEquals("dig raw iron block near player", ActionRegistry.inferDigTaskFromGatherTarget("\uC870\uCCA0 \uBE14\uB85D"));
        assertEquals("dig netherite block near player", ActionRegistry.inferDigTaskFromGatherTarget("netherite block"));
        assertEquals("dig netherite block near player", ActionRegistry.inferDigTaskFromGatherTarget("\uB124\uB354\uB77C\uC774\uD2B8 \uBE14\uB85D"));
        assertEquals("dig quartz block near player", ActionRegistry.inferDigTaskFromGatherTarget("quartz block"));
        assertEquals("dig quartz block near player", ActionRegistry.inferDigTaskFromGatherTarget("\uC11D\uC601 \uBE14\uB85D"));
        assertEquals("dig copper block near player", ActionRegistry.inferDigTaskFromGatherTarget("copper block"));
        assertEquals("dig copper block near player", ActionRegistry.inferDigTaskFromGatherTarget("\uAD6C\uB9AC \uBE14\uB85D"));
        assertEquals("dig iron block near player", ActionRegistry.inferDigTaskFromGatherTarget("iron block"));
        assertEquals("dig iron block near player", ActionRegistry.inferDigTaskFromGatherTarget("\uCCA0 \uBE14\uB85D"));
        assertEquals("dig lapis block near player", ActionRegistry.inferDigTaskFromGatherTarget("lapis block"));
        assertEquals("dig lapis block near player", ActionRegistry.inferDigTaskFromGatherTarget("\uCCAD\uAE08\uC11D \uBE14\uB85D"));
        assertEquals("dig emerald block near player", ActionRegistry.inferDigTaskFromGatherTarget("emerald block"));
        assertEquals("dig emerald block near player", ActionRegistry.inferDigTaskFromGatherTarget("\uC5D0\uBA54\uB784\uB4DC \uBE14\uB85D"));
        assertEquals("dig diamond block near player", ActionRegistry.inferDigTaskFromGatherTarget("diamond block"));
        assertEquals("dig diamond block near player", ActionRegistry.inferDigTaskFromGatherTarget("\uB2E4\uC774\uC544\uBAAC\uB4DC \uBE14\uB85D"));
        assertEquals("dig hay block near player", ActionRegistry.inferDigTaskFromGatherTarget("hay block"));
        assertEquals("dig hay block near player", ActionRegistry.inferDigTaskFromGatherTarget("\uAC74\uCD08 \uB354\uBBF8"));
        assertEquals("dig moss block near player", ActionRegistry.inferDigTaskFromGatherTarget("moss block"));
        assertEquals("dig moss block near player", ActionRegistry.inferDigTaskFromGatherTarget("\uC774\uB07C \uBE14\uB85D"));
        assertEquals("dig packed mud near player", ActionRegistry.inferDigTaskFromGatherTarget("packed mud"));
        assertEquals("dig packed mud near player", ActionRegistry.inferDigTaskFromGatherTarget("\uB2E8\uB2E8\uD55C \uC9C4\uD759"));
        assertEquals("dig amethyst block near player", ActionRegistry.inferDigTaskFromGatherTarget("amethyst block"));
        assertEquals("dig amethyst block near player", ActionRegistry.inferDigTaskFromGatherTarget("\uC790\uC218\uC815 \uBE14\uB85D"));
        assertEquals("dig crying obsidian near player", ActionRegistry.inferDigTaskFromGatherTarget("crying obsidian"));
        assertEquals("dig crying obsidian near player", ActionRegistry.inferDigTaskFromGatherTarget("\uC6B0\uB294 \uD751\uC694\uC11D"));
        assertEquals("dig obsidian near player", ActionRegistry.inferDigTaskFromGatherTarget("obsidian"));
        assertEquals("dig obsidian near player", ActionRegistry.inferDigTaskFromGatherTarget("\uD751\uC694\uC11D"));
        assertEquals("dig soul soil near player", ActionRegistry.inferDigTaskFromGatherTarget("soul soil"));
        assertEquals("dig soul sand near player", ActionRegistry.inferDigTaskFromGatherTarget("soul sand"));
        assertEquals("dig sand near player", ActionRegistry.inferDigTaskFromGatherTarget("sand"));
        assertEquals("dig dirt near player", ActionRegistry.inferDigTaskFromGatherTarget("dirt"));
    }

    @Test
    void leavesExistingBulkGatherTargetsOnGatherPath() {
        assertEquals("", ActionRegistry.inferDigTaskFromGatherTarget("wood"));
        assertEquals("", ActionRegistry.inferDigTaskFromGatherTarget("food"));
        assertEquals("", ActionRegistry.inferDigTaskFromGatherTarget(""));
    }
}
