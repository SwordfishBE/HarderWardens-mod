package net.harderwardens;

import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ModContainer;
import net.fabricmc.loader.api.VersionParsingException;
import net.fabricmc.loader.api.metadata.version.VersionPredicate;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.AlertScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.Optional;

public final class HarderWardensModMenuIntegration implements ModMenuApi {
    private static final String CLOTH_VERSION_RANGE = ">=26.4- <26.5-";
    private static final String MANUAL_CONFIG =
            "You can also edit config/harder_wardens.json and run /harderwardens reload.";

    @Override
    public ConfigScreenFactory<?> getModConfigScreenFactory() {
        return parent -> {
            var cloth = clothConfig();
            if (cloth.isEmpty()) {
                return notice(parent, "Install Cloth Config for Minecraft 26.4 to edit the configuration here. " + MANUAL_CONFIG);
            }
            if (!hasCompatibleClothConfig()) {
                return notice(parent, "This configuration menu requires Cloth Config for Minecraft 26.4"
                        + " in the 26.4 series"
                        + ". Installed version: " + cloth.get().getMetadata().getVersion().getFriendlyString()
                        + ". This version cannot render the menu safely. " + MANUAL_CONFIG);
            }
            try {
                return HarderWardensClothConfigScreen.create(parent);
            } catch (LinkageError | RuntimeException exception) {
                HarderWardensMod.LOGGER.warn("{} Could not open Cloth Config screen.", HarderWardensMod.LOG_PREFIX, exception);
                return notice(parent, "The installed Cloth Config could not open this menu. "
                        + "Install a compatible Cloth Config version for Minecraft 26.4. " + MANUAL_CONFIG);
            }
        };
    }

    static boolean hasCompatibleClothConfig() {
        return clothConfig().map(cloth -> {
            try {
                return VersionPredicate.parse(CLOTH_VERSION_RANGE).test(cloth.getMetadata().getVersion());
            } catch (VersionParsingException exception) {
                return false;
            }
        }).orElse(false);
    }

    private static Optional<ModContainer> clothConfig() {
        return FabricLoader.getInstance().getModContainer("cloth-config")
                .or(() -> FabricLoader.getInstance().getModContainer("cloth-config2"));
    }

    private static Screen notice(Screen parent, String message) {
        return new AlertScreen(() -> Minecraft.getInstance().setScreenAndShow(parent),
                Component.literal("Harder Wardens"), Component.literal(message));
    }
}
