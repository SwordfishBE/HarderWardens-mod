package net.harderwardens;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.AlertScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.MouseButtonInfo;

public class ClothNoticeClientTest implements FabricClientGameTest {
    private Screen parent;
    private Screen screen;
    private boolean compatible;

    @Override
    public void runTest(ClientGameTestContext context) {
        context.runOnClient(client -> {
            parent = new TitleScreen();
            compatible = HarderWardensModMenuIntegration.hasCompatibleClothConfig();
            screen = new HarderWardensModMenuIntegration().getModConfigScreenFactory().create(parent);
            if (compatible) {
                if (!screen.getClass().getName().equals("me.shedaniel.clothconfig2.gui.ClothConfigScreen")) {
                    throw new AssertionError("Compatible Cloth Config must open the editor, got " + screen);
                }
            } else {
                if (!(screen instanceof AlertScreen)) throw new AssertionError("Missing/old Cloth must show a safe notice");
                String message = screen.getNarrationMessage().getString();
                if (!message.contains("config/harder_wardens.json") || !message.contains("/harderwardens reload")) {
                    throw new AssertionError("Notice must include manual configuration instructions: " + message);
                }
            }
            client.setScreenAndShow(screen);
        });
        context.waitTicks(3);
        context.takeScreenshot("harder-wardens-cloth-config");
        context.runOnClient(client -> {
            if (!compatible) {
                Button back = screen.children().stream().filter(Button.class::isInstance)
                        .map(Button.class::cast).findFirst().orElseThrow();
                back.onPress(new MouseButtonEvent(back.getX(), back.getY(), new MouseButtonInfo(0, 0)));
                if (client.gui.screen() != parent) throw new AssertionError("Back must restore the parent screen");
            }
        });
        context.setScreen(TitleScreen::new);
    }
}
