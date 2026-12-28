package io.github.wkeremtech.gatherlist;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public final class WantScreen extends ListScreen {
    private static final int LIMIT = 60;

    private record Match(Item item, String name) {
    }

    public WantScreen(Screen parent) {
        super(Component.translatable("gather-list.title"), parent, true);
    }

    @Override
    protected Component emptyText() {
        return Component.translatable("gather-list.empty");
    }

    @Override
    protected List<Row> rows(String query) {
        Amount amount = Amount.parse(query);
        return amount.text().isEmpty() ? wanted() : matches(amount);
    }

    private List<Row> wanted() {
        List<Row> rows = new ArrayList<>();
        for (GatherList.Want want : GatherList.here()) {
            Item item = want.item();
            var detail = Component.translatable("gather-list.need", want.have, want.need).withColor(want.done() ? 0x7CE06A : 0xE0B050);
            int size = item.getDefaultMaxStackSize();
            if (size > 1 && want.need > size) {
                detail = Component.empty().append(detail).append("  ·  ")
                        .append(Component.translatable("gather-list.stacks", Amount.stacks(want.need, size)));
            }
            rows.add(new Row(new ItemStack(item), item.getName(), detail,
                    () -> search(want.need + " " + item.getName().getString()),
                    () -> {
                        GatherList.here().remove(want);
                        GatherList.save();
                    }));
        }
        return rows;
    }

    private List<Row> matches(Amount amount) {
        List<Match> found = new ArrayList<>();
        String[] words = amount.text().split(" ");
        for (Item item : BuiltInRegistries.ITEM) {
            if (item == Items.AIR) continue;
            String name = item.getName().getString();
            String text = (name + " " + BuiltInRegistries.ITEM.getKey(item).getPath().replace('_', ' ')).toLowerCase(Locale.ROOT);
            boolean all = true;
            for (String word : words) all &= text.contains(word);
            if (all) found.add(new Match(item, name));
        }
        // "stone" should offer Stone before Stone Brick Stairs.
        found.sort(Comparator.comparing((Match m) -> !m.name.equalsIgnoreCase(amount.text()))
                .thenComparing(m -> !m.name.toLowerCase(Locale.ROOT).startsWith(amount.text()))
                .thenComparingInt(m -> m.name.length()).thenComparing(Match::name));
        List<Row> rows = new ArrayList<>();
        for (Match match : found.subList(0, Math.min(LIMIT, found.size()))) {
            int count = amount.of(match.item.getDefaultMaxStackSize());
            rows.add(new Row(new ItemStack(match.item), match.item.getName(), Component.translatable("gather-list.add", count), () -> {
                GatherList.want(match.item, count);
                search("");
            }, null));
        }
        return rows;
    }

    @Override
    protected List<Button> footer() {
        return List.of(Button.builder(Component.translatable("gather-list.held"), b -> {
            ItemStack held = minecraft.player.getMainHandItem();
            if (!held.isEmpty()) search(held.getMaxStackSize() + " " + held.getItem().getName().getString());
        }).build(), Button.builder(Component.translatable("gather-list.clean"), b -> {
            GatherList.here().removeIf(GatherList.Want::done);
            GatherList.save();
            refresh();
        }).build());
    }
}
