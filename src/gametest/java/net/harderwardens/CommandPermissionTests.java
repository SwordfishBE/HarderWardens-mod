package net.harderwardens;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.commands.CommandSource;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.permissions.LevelBasedPermissionSet;

import java.util.ArrayList;
import java.util.List;

public class CommandPermissionTests {
    @GameTest
    public void commandsRequireGamemaster(GameTestHelper helper) {
        var server = helper.getLevel().getServer();
        var commands = server.getCommands();
        var output = new RecordingSource();
        var source = server.createCommandSourceStack().withSource(output);
        var previousConfig = HarderWardensMod.CONFIG;

        try {
            for (var command : List.of("info", "reload")) {
                var fullCommand = "harderwardens " + command;
                var expected = command.equals("info") ? "Warden HP:" : "Config reloaded!";

                for (var permissions : List.of(LevelBasedPermissionSet.ALL, LevelBasedPermissionSet.MODERATOR)) {
                    output.messages.clear();
                    commands.performPrefixedCommand(source.withPermission(permissions), fullCommand);
                    helper.assertTrue(!output.messages.isEmpty()
                                    && output.messages.stream().noneMatch(message -> message.contains(expected)),
                            Component.literal("Command was not denied for " + permissions.level() + ": " + fullCommand));
                    helper.assertTrue(HarderWardensMod.CONFIG == previousConfig,
                            Component.literal("Denied command changed config: " + fullCommand));
                }

                output.messages.clear();
                commands.performPrefixedCommand(source.withPermission(LevelBasedPermissionSet.GAMEMASTER), fullCommand);
                helper.assertTrue(output.messages.stream().anyMatch(message -> message.contains(expected)),
                        Component.literal("Command failed for gamemaster: " + fullCommand + " " + output.messages));
            }
        } finally {
            HarderWardensMod.CONFIG = previousConfig;
        }

        helper.succeed();
    }

    private static class RecordingSource implements CommandSource {
        private final List<String> messages = new ArrayList<>();

        @Override
        public void sendSystemMessage(Component message) {
            messages.add(message.getString());
        }

        @Override
        public boolean acceptsSuccess() {
            return true;
        }

        @Override
        public boolean acceptsFailure() {
            return true;
        }

        @Override
        public boolean shouldInformAdmins() {
            return false;
        }
    }
}
