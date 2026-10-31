package net.harderwardens;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.behavior.warden.SonicBoom;
import net.minecraft.world.entity.monster.warden.Warden;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;

import java.util.UUID;

public class SonicDamageRegressionTests {
    @GameTest
    public void sonicUsesConfiguredMultiplier(GameTestHelper helper) throws Exception {
        HarderWardensConfig previous = HarderWardensMod.CONFIG;
        try {
            for (double multiplier : new double[]{0.1, 1.0, 1.5, 3.0, 100.0}) {
                HarderWardensConfig config = new HarderWardensConfig();
                config.difficulty = "CUSTOM";
                config.customDamageMultiplier = multiplier;
                HarderWardensMod.CONFIG = config;
                Warden warden = helper.spawnWithNoFreeWill(EntityTypes.WARDEN, 1, 2, 1);
                try {
                    assertSonicDamage(helper, warden, (float) (10 * multiplier));
                    // A changed base attack attribute must not multiply the configured sonic bonus again.
                    warden.getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(60);
                    assertSonicDamage(helper, warden, (float) (10 * multiplier));
                    warden.getAttribute(Attributes.ATTACK_DAMAGE).removeModifier(HarderWardensMod.DAMAGE_MODIFIER_ID);
                    assertSonicDamage(helper, warden, 10);
                } finally {
                    warden.discard();
                }
            }
            String[] presets = {"EASY", "NORMAL", "HARD", "NIGHTMARE", "INSANE"};
            float[] damage = {10, 15, 20, 25, 30};
            for (int i = 0; i < presets.length; i++) {
                HarderWardensConfig config = new HarderWardensConfig();
                config.difficulty = presets[i];
                HarderWardensMod.CONFIG = config;
                Warden warden = helper.spawnWithNoFreeWill(EntityTypes.WARDEN, 1, 2, 1);
                try {
                    assertSonicDamage(helper, warden, damage[i]);
                } finally {
                    warden.discard();
                }
            }
            helper.succeed();
        } finally {
            HarderWardensMod.CONFIG = previous;
        }
    }

    @GameTest
    public void sonicKeepsSavedMultiplierAfterConfigChange(GameTestHelper helper) throws Exception {
        HarderWardensConfig previous = HarderWardensMod.CONFIG;
        Warden loaded = null;
        try {
            HarderWardensConfig config = new HarderWardensConfig();
            config.difficulty = "CUSTOM";
            config.customDamageMultiplier = 0.1;
            HarderWardensMod.CONFIG = config;
            Warden original = helper.spawnWithNoFreeWill(EntityTypes.WARDEN, 1, 2, 1);
            var output = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, helper.getLevel().registryAccess());
            original.setHealth(321);
            original.saveWithoutId(output);
            original.discard();
            HarderWardensConfig changed = new HarderWardensConfig();
            changed.difficulty = "INSANE";
            HarderWardensMod.CONFIG = changed;
            loaded = EntityTypes.WARDEN.create(helper.getLevel(), EntitySpawnReason.LOAD);
            loaded.load(TagValueInput.create(ProblemReporter.DISCARDING, helper.getLevel().registryAccess(), output.buildResult()));
            loaded.setUUID(UUID.randomUUID());
            loaded.setNoAi(true);
            helper.assertTrue(helper.getLevel().addFreshEntity(loaded), "Saved Warden is loaded");
            helper.assertTrue(loaded.getHealth() == 321, "Saved HP is retained");
            assertSonicDamage(helper, loaded, 1);
            helper.assertTrue(Math.abs(loaded.getAttributeValue(Attributes.ATTACK_DAMAGE) - 3) < 0.001,
                    "Melee still uses the same saved 0.1 multiplier");
            helper.succeed();
        } finally {
            if (loaded != null) loaded.discard();
            HarderWardensMod.CONFIG = previous;
        }
    }

    private static void assertSonicDamage(GameTestHelper helper, Warden warden, float expected) throws Exception {
        var target = helper.spawnWithNoFreeWill(EntityTypes.COW, 2, 2, 2);
        try {
            target.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1024);
            target.setHealth(1024);
            // Invoke the actual vanilla hit path, including the registered sonic mixin and damage source.
            var hit = SonicBoom.class.getDeclaredMethod("lambda$tick$2", Warden.class, ServerLevel.class, LivingEntity.class);
            hit.setAccessible(true);
            hit.invoke(null, warden, helper.getLevel(), target);
            float actual = 1024 - target.getHealth();
            helper.assertTrue(Math.abs(actual - expected) < 0.001,
                    "Sonic damage must be " + expected + ", got " + actual);
        } finally {
            target.discard();
        }
    }
}
