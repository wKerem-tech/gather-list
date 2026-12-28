package io.github.wkeremtech.gatherlist.test;

import io.github.wkeremtech.gatherlist.GatherList;
import io.github.wkeremtech.gatherlist.WantScreen;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;

public final class PlayTest implements FabricClientGameTest {
    @Override
    public void runTest(ClientGameTestContext context) {
        // The test machine has no graphics card: draw little until the world is there, or nothing is left to make it.
        context.runOnClient(mc -> {
            mc.options.menuBackgroundBlurriness().set(0);
            mc.options.framerateLimit().set(10);
            mc.options.renderDistance().set(5);
            mc.options.simulationDistance().set(5);
        });
        try (TestSingleplayerContext world = context.worldBuilder().create()) {
            world.getClientWorld().waitForChunksRender();
            context.runOnClient(mc -> {
                mc.options.menuBackgroundBlurriness().set(5);
                mc.options.framerateLimit().set(60);
            });
            var server = world.getServer();
            server.runCommand("give @p oak_planks 40");
            server.runCommand("give @p blue_shulker_box[container=[{slot:0,item:{id:\"minecraft:oak_planks\",count:30}}]]");
            server.runCommand("give @p glass 12");
            context.waitTicks(20);
            context.getInput().pressKey(GatherList.open);
            context.waitForScreen(WantScreen.class);
            add(context, "128 oak planks");
            add(context, "3s stone");
            add(context, "12 glass");
            context.waitTicks(5);
            context.takeScreenshot("list");
            context.getInput().typeChars("2s stone br");
            context.waitTicks(3);
            context.takeScreenshot("typing");
            context.setScreen(() -> null);
            context.waitTicks(10);
            context.takeScreenshot("hud");
            check(have(context, 0) == 70, "shulker boxes count too");
            check(context.computeOnClient(mc -> GatherList.here().get(1).need) == 192, "three stacks are 192");
            check(context.computeOnClient(mc -> GatherList.here().get(2).done()), "glass is done");
            server.runCommand("give @p oak_planks 58");
            context.waitTicks(20);
            check(context.computeOnClient(mc -> GatherList.here().get(0).done()), "collecting finishes a line");
            context.takeScreenshot("done");

            context.getInput().pressKey(GatherList.open);
            context.waitForScreen(WantScreen.class);
            context.clickScreenButton("gather-list.clean");
            check(context.computeOnClient(mc -> GatherList.here().size()) == 1, "finished lines can be removed");
        }
    }

    private static void add(ClientGameTestContext context, String text) {
        context.getInput().typeChars(text);
        context.waitTicks(3);
        context.getInput().setCursorPos(context.computeOnClient(mc -> mc.getWindow().getScreenWidth() / 2.0), 125);
        context.getInput().pressMouse(0);
        context.waitTicks(3);
    }

    private static int have(ClientGameTestContext context, int index) {
        return context.computeOnClient(mc -> GatherList.here().get(index).have);
    }

    private static void check(boolean ok, String what) {
        if (!ok) throw new AssertionError("Failed: " + what);
        System.out.println("PLAYTEST ok: " + what);
    }
}
