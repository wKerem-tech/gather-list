package io.github.wkeremtech.gatherlist;

import com.google.gson.reflect.TypeToken;
import com.mojang.blaze3d.platform.InputConstants;
import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.BundleContents;
import net.minecraft.world.item.component.ItemContainerContents;
import org.lwjgl.glfw.GLFW;

public final class GatherList implements ClientModInitializer {
    public static final String ID = "gather-list";
    private static final int LINES = 10;

    public static final class Want {
        public String id = "";
        public int need;
        /** What the player carries; counted again every few ticks. */
        public transient int have;
        private transient boolean counted;

        public boolean done() {
            return have >= need;
        }

        public Item item() {
            return BuiltInRegistries.ITEM.getValue(Identifier.parse(id));
        }
    }

    private static final class Data {
        boolean shown = true;
        Map<String, List<Want>> worlds = new HashMap<>();
    }

    private static final Type TYPE = new TypeToken<Data>() { }.getType();
    public static KeyMapping open;
    private static KeyMapping toggle;
    private static Data data = new Data();
    private static int ticks;

    @Override
    public void onInitializeClient() {
        data = Store.load(Places.config("list.json"), TYPE, Data::new);
        if (data.worlds == null) data.worlds = new HashMap<>();
        KeyMapping.Category category = KeyMapping.Category.register(Identifier.fromNamespaceAndPath(ID, "main"));
        open = KeyBindingHelper.registerKeyBinding(new KeyMapping("key.gather-list.open", GLFW.GLFW_KEY_B, category));
        toggle = KeyBindingHelper.registerKeyBinding(
                new KeyMapping("key.gather-list.toggle", InputConstants.UNKNOWN.getValue(), category));
        ClientTickEvents.END_CLIENT_TICK.register(GatherList::tick);
        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath(ID, "list"), GatherList::draw);
    }

    public static List<Want> here() {
        return data.worlds.computeIfAbsent(Places.world(), k -> new ArrayList<>());
    }

    public static void save() {
        data.worlds.values().removeIf(List::isEmpty);
        Store.save(Places.config("list.json"), data);
    }

    /** Adds an item, or changes the amount when it is already on the list. */
    public static void want(Item item, int need) {
        String id = BuiltInRegistries.ITEM.getKey(item).toString();
        Want want = null;
        for (Want old : here()) if (old.id.equals(id)) want = old;
        if (want == null) {
            want = new Want();
            want.id = id;
            here().add(want);
        }
        want.need = Math.max(1, need);
        want.counted = false;
        count(Minecraft.getInstance());
        save();
    }

    private static void tick(Minecraft mc) {
        if (mc.player == null) return;
        while (open.consumeClick()) mc.setScreen(new WantScreen(mc.screen));
        while (toggle.consumeClick()) {
            data.shown = !data.shown;
            save();
        }
        if (++ticks % 5 == 0 && !here().isEmpty()) count(mc);
    }

    private static void count(Minecraft mc) {
        if (mc.player == null) return;
        Map<Item, Integer> carried = new HashMap<>();
        Inventory inventory = mc.player.getInventory();
        for (int i = 0; i < inventory.getContainerSize(); i++) add(inventory.getItem(i), carried, 0);
        add(mc.player.containerMenu.getCarried(), carried, 0);
        for (Want want : here()) {
            boolean before = want.done();
            want.have = carried.getOrDefault(want.item(), 0);
            // No sound for what was already there when the line was added or the world was opened.
            if (want.counted && !before && want.done()) {
                mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.EXPERIENCE_ORB_PICKUP, 1.2F, 0.5F));
                mc.player.displayClientMessage(Component.translatable("gather-list.done", want.item().getName()), true);
            }
            want.counted = true;
        }
    }

    private static void add(ItemStack stack, Map<Item, Integer> carried, int depth) {
        if (stack.isEmpty()) return;
        carried.merge(stack.getItem(), stack.getCount(), Integer::sum);
        if (depth > 3) return;
        ItemContainerContents box = stack.get(DataComponents.CONTAINER);
        if (box != null) for (ItemStack inner : box.nonEmptyItems()) add(inner, carried, depth + 1);
        BundleContents bundle = stack.get(DataComponents.BUNDLE_CONTENTS);
        if (bundle != null) for (ItemStack inner : bundle.items()) add(inner, carried, depth + 1);
    }

    private static void draw(GuiGraphics g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        if (!data.shown || mc.player == null || mc.options.hideGui || mc.getDebugOverlay().showDebugScreen()) return;
        List<Want> list = here();
        if (list.isEmpty()) return;
        List<Want> shown = new ArrayList<>(list);
        // What is still missing stays on top.
        shown.sort((a, b) -> Boolean.compare(a.done(), b.done()));
        int more = Math.max(0, shown.size() - LINES);
        if (more > 0) shown = shown.subList(0, LINES);

        int width = 0;
        for (Want want : shown) width = Math.max(width, mc.font.width(want.have + " / " + want.need));
        width += 28;
        int height = shown.size() * 17 + (more > 0 ? 12 : 0) + 3;
        int x = 4;
        int y = Math.max(4, (g.guiHeight() - height) / 2 - 20);
        g.fill(x, y, x + width, y + height, 0x80101418);
        y += 2;
        for (Want want : shown) {
            g.renderItem(new ItemStack(want.item()), x + 3, y);
            g.drawString(mc.font, want.have + " / " + want.need, x + 23, y + 4, want.done() ? 0xFF7CE06A : 0xFFFFFFFF);
            y += 17;
        }
        if (more > 0) g.drawString(mc.font, Component.translatable("gather-list.more", more), x + 4, y + 1, 0xFFA0A0A0);
    }
}
