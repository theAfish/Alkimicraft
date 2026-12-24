package net.thenotfish.alkimicraft.client.gui;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.item.Item;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;
import net.minecraft.text.Text;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import net.thenotfish.alkimicraft.AlkimiCraft;
import net.thenotfish.alkimicraft.client.DustWeather;
import net.thenotfish.alkimicraft.init.ItemInit;
import net.thenotfish.alkimicraft.items.PlantGuide;

import java.util.Map;

@Environment(EnvType.CLIENT)
public class GuideBookScreen extends Screen {
    private static final int INK = 0xff493524, GREEN = 0xff235444, RUST = 0xff99411f;
    private static final int PAPER = 0xfffff1cc, LINE = 0xffcbb383, GOLD = 0xffe8b960;
    private static final Map<Item, String> SPECIMENS = Map.ofEntries(
            Map.entry(ItemInit.EMBERBUD, "emberbud_3"),
            Map.entry(ItemInit.CINDERMOSS, "cindermoss_3"),
            Map.entry(ItemInit.PLUMEGRASS, "plumegrass_3"),
            Map.entry(ItemInit.OCHRE_ROSETTE, "ochre_rosette_3"),
            Map.entry(ItemInit.FROSTBELL, "frostbell_3"),
            Map.entry(ItemInit.ARTEMISIA_ARENARIA_SEEDS, "artemisia_arenaria_4"),
            Map.entry(ItemInit.SEA_BUCKTHORN_FRUITS, "sea_buckthorn_4"),
            Map.entry(ItemInit.REED_SEEDS, "reed"),
            Map.entry(ItemInit.DESERT_POPLAR_SEEDS, "desert_poplar_sapling_2"),
            Map.entry(ItemInit.PENCIL_PLANT_SEEDS, "pencil_plant_top"),
            Map.entry(ItemInit.FERTILE_BEANS_SEEDS, "fertile_beans_4"),
            Map.entry(ItemInit.JUJUBE, "jujube_sapling"),
            Map.entry(ItemInit.COPPER_ELSHOLTZIA_SEEDS, "copper_elsholtzia_leaves_3"),
            Map.entry(ItemInit.STAR_LAUREL_SEEDS, "star_laurel/star_laurel_sapling"),
            Map.entry(ItemInit.ROCK_LICHEN_SPORES, "rock_lichen_3"),
            Map.entry(ItemInit.SAND_CRUST_SPORES, "sand_crust_3"),
            Map.entry(ItemInit.GLASSWORT_SEEDS, "glasswort_3"),
            Map.entry(ItemInit.RESURRECTION_GRASS_SEEDS, "resurrection_grass_3"),
            Map.entry(ItemInit.IRON_ROOT_GRASS_SEED, "iron_root_grass_6"));
    private static final Item[] SOILS = {ItemInit.LOAMY_SAND, ItemInit.SANDY_LOAM, ItemInit.BARREN_LOAM, Items.DIRT};
    private final Hand hand;
    private static final int PAGE_SIZE = 10;
    private int first;
    private static final int START = -2, SOIL = -1;
    private static final Item[] FIRST_STEPS = {
            ItemInit.EMBERBUD, ItemInit.PLUMEGRASS, Items.SAND, ItemInit.REED_SEEDS
    };
    private int selected = START;
    private int x, y, spine, right, page, span;
    private ButtonWidget one, all;

    private GuideBookScreen(Hand hand) {
        super(ItemInit.PLANT_GUIDE.getName());
        this.hand = hand;
    }

    public static void open(Hand hand) {
        MinecraftClient.getInstance().setScreen(new GuideBookScreen(hand));
    }

    private static Text label(String key, Object... args) {
        return Text.translatable("guide.alkimicraft." + key, args);
    }

    private static String key(Item seed) {
        return Registries.ITEM.getId(seed).getPath();
    }

    @Override protected void init() {
        int bookWidth = Math.min(width - 4, 392);
        x = (width - bookWidth) / 2;
        y = (height - 234) / 2;
        spine = x + bookWidth * 39 / 100;
        right = x + bookWidth;
        page = spine + 12;
        span = right - 13 - page;
        int half = (spine - x - 17) / 2;
        addDrawableChild(new Tab(x + 6, y + 7, half, 19, label("start"), RUST, b -> select(START)));
        addDrawableChild(new Tab(x + 9 + half, y + 7, half, 19, label("soilTab"), GREEN, b -> select(SOIL)));
        addDrawableChild(new Tab(right - 27, y + 3, 16, 17, Text.literal("×"), RUST, b -> close()));
        for (int i = first; i < Math.min(first + PAGE_SIZE, ItemInit.SEEDS.size()); i++) addDrawableChild(new Entry(i));
        int pages = (ItemInit.SEEDS.size() + PAGE_SIZE - 1) / PAGE_SIZE;
        addDrawableChild(new Tab(x + 8, y + 209, spine - x - 15, 16,
                Text.literal("◀  " + (first / PAGE_SIZE + 1) + " / " + pages + "  ▶"), GREEN, b -> {
            first = (first + PAGE_SIZE) % (pages * PAGE_SIZE);
            selected = first;
            clearAndInit();
        }));
        one = takeButton(page, false);
        all = takeButton(page + (span + 5) / 2, true);
        select(selected);
    }

    private void select(int index) {
        selected = index;
        one.visible = all.visible = index >= 0;
        one.active = all.active = index >= 0 && stock(ItemInit.SEEDS.get(index)) > 0;
    }

    private ButtonWidget takeButton(int left, boolean takeAll) {
        return addDrawableChild(new Tab(left, y + 199, (span - 5) / 2, 20,
                label(takeAll ? "all" : "one"), takeAll ? RUST : GREEN, b ->
                ClientPlayNetworking.send(new PlantGuide.Take(hand == Hand.OFF_HAND, selected, takeAll))));
    }

    private int stock(Item seed) {
        return PlantGuide.remaining(client.player.getStackInHand(hand), seed);
    }

    @Override public void tick() {
        if (client.player == null || !client.player.getStackInHand(hand).isOf(ItemInit.PLANT_GUIDE)) close();
        else select(selected);
    }

    @Override public boolean shouldPause() { return false; }

    private class Tab extends ButtonWidget {
        private final int color;

        Tab(int left, int top, int w, int h, Text text, int color, PressAction action) {
            super(left, top, w, h, text, action, DEFAULT_NARRATION_SUPPLIER);
            this.color = color;
        }

        @Override protected void renderWidget(DrawContext g, int mx, int my, float delta) {
            int l = getX(), t = getY(), r = l + getWidth(), b = t + getHeight();
            int fill = active ? color : 0xff897862;
            g.fill(l + 1, t + 2, r - 1, b + 1, INK);
            g.fill(l, t + 1, r, b - 2, fill);
            g.fill(l + 1, t, r - 1, b - 1, fill);
            g.fill(l + 2, t + 1, r - 2, t + 2, 0x48ffffff);
            if (active && isSelected()) g.drawBorder(l, t, getWidth(), getHeight(), GOLD);
            g.drawText(textRenderer, getMessage(), (l + r - textRenderer.getWidth(getMessage())) / 2,
                    (t + b - 9) / 2, active && isSelected() ? GOLD : PAPER, false);
        }
    }

    private class Entry extends ButtonWidget {
        private final int index;

        Entry(int i) {
            super(GuideBookScreen.this.x + 8, GuideBookScreen.this.y + 29 + (i - first) * 18,
                    spine - GuideBookScreen.this.x - 15, 17, ItemInit.SEEDS.get(i).getName(),
                    b -> select(i), DEFAULT_NARRATION_SUPPLIER);
            index = i;
        }

        @Override protected void renderWidget(DrawContext g, int mx, int my, float delta) {
            Item seed = ItemInit.SEEDS.get(index);
            int l = getX(), t = getY(), r = l + getWidth();
            boolean current = selected == index;
            int count = stock(seed);
            if (current || isSelected()) {
                g.fill(l, t, r, t + 17, current ? GREEN : PAPER);
                g.fill(l, t, l + 2, t + 17, GOLD);
            }
            g.drawItem(seed.getDefaultStack(), l + 3, t);
            String name = label(key(seed) + ".name").getString();
            g.drawText(textRenderer, textRenderer.trimToWidth(name, getWidth() - 36), l + 21, t + 4,
                    current ? PAPER : INK, false);
            String number = Integer.toString(count);
            g.drawText(textRenderer, number, r - 3 - textRenderer.getWidth(number), t + 4,
                    current ? GOLD : count == 0 ? RUST : GREEN, false);
            if (isHovered()) g.drawTooltip(textRenderer, getMessage(), mx, my);
        }
    }

    @Override public void renderBackground(DrawContext g, int mx, int my, float delta) {
        super.renderBackground(g, mx, my, delta);
        // Stepped leather corners, cut page edges and sewn binding.
        g.fill(x + 3, y + 5, right - 3, y + 236, 0x88000000);
        g.fill(x, y + 3, right, y + 231, 0xff44291f);
        g.fill(x + 3, y, right - 3, y + 234, 0xff44291f);
        g.fill(x + 2, y + 3, right - 2, y + 231, 0xff965132);
        g.fill(x + 5, y + 6, right - 5, y + 230, LINE);
        g.fill(x + 6, y + 5, right - 6, y + 228, INK);
        g.fill(x + 6, y + 5, spine, y + 227, 0xffefdfb8);
        g.fill(spine, y + 5, right - 6, y + 227, PAPER);
        for (int i = 0; i < 5; i++) {
            g.fill(spine - 6 + i, y + 5, spine + 7 - i, y + 227, 0x13532b12);
        }
        g.fill(spine, y + 4, spine + 1, y + 230, 0xff88603f);
        for (int i = y + 16; i < y + 225; i += 25) {
            g.fill(spine - 4, i, spine + 5, i + 3, INK);
            g.fill(spine - 3, i, spine + 4, i + 2, GOLD);
        }
        if (selected == START) firstRainPage(g);
        else if (selected == SOIL) soilPage(g);
        else plantPage(g, ItemInit.SEEDS.get(selected));
    }

    private void firstRainPage(DrawContext g) {
        int edge = page + span;
        g.fill(page, y + 11, edge, y + 44, 0xff494247);
        g.fill(page, y + 27, edge, y + 44, 0xff705453);
        for (int i = 0; i < span; i += 3) {
            int end = Math.min(edge, page + i + 3);
            int ridge = (int) (3 * Math.sin(i * .081) + 2 * Math.sin(i * .15));
            g.fill(page + i, y + 33 + ridge, end, y + 44, 0xff423939);
            g.fill(page + i, y + 39 + (int) (3 * Math.cos(i * .08)), end, y + 44, 0xff28272e);
        }
        g.drawTexture(AlkimiCraft.id("textures/block/emberbud_3.png"), edge - 50, y + 9, 32, 32, 0, 0, 16, 16, 16, 16);
        g.drawText(textRenderer, label("chapter").copy().styled(s -> s.withBold(true)), page + 7, y + 19, PAPER, false);
        for (int i = 0; i < FIRST_STEPS.length; i++) {
            int top = y + 50 + i * 40;
            g.fill(page, top + 1, page + 19, top + 21, LINE);
            g.fill(page + 1, top + 2, page + 18, top + 20, 0xfff4dfad);
            g.drawItem(FIRST_STEPS[i].getDefaultStack(), page + 2, top + 3);
            g.drawText(textRenderer, label("rainStep" + i), page + 24, top, GREEN, false);
            paragraph(g, label("rainMethod" + i), page + 24, top + 12, span - 24, INK);
        }
        g.fill(page, y + 207, edge, y + 208, LINE);
        var note = client.world.getRegistryKey() == AlkimiCraft.WORLD_KEY ? DustWeather.conditions() : label("hint");
        g.drawText(textRenderer, note, page, y + 212, RUST, false);
        if (client.world.getRegistryKey() == AlkimiCraft.WORLD_KEY
                && textRenderer.getWidth(note) + 5 + textRenderer.getWidth("/alkiwind") <= span)
            g.drawText(textRenderer, "/alkiwind", edge - textRenderer.getWidth("/alkiwind"), y + 212, GREEN, false);
    }

    private void soilPage(DrawContext g) {
        int edge = page + span;
        // A pixel panorama of the dunes at sunrise.
        g.fill(page, y + 11, edge, y + 44, 0xfff5cf89);
        g.fill(edge - 50, y + 15, edge - 38, y + 31, 0xfffff4bc);
        g.fill(edge - 52, y + 18, edge - 36, y + 28, 0xfffff4bc);
        for (int i = 0; i < span; i += 3) {
            int end = Math.min(edge, page + i + 3);
            int ridge = (int)(4 * Math.sin(i * .057) + 2 * Math.sin(i * .12));
            g.fill(page + i, y + 34 + ridge, end, y + 44, 0xffd9934f);
            g.fill(page + i, y + 39 + (int)(3 * Math.cos(i * .08)), end, y + 44, 0xffa85430);
        }
        g.drawText(textRenderer, title.copy().styled(s -> s.withBold(true)), page + 6, y + 17, INK, false);
        for (int i = 0; i < SOILS.length; i++) {
            int top = y + 50 + 40 * i;
            if (i > 0) g.fill(page + 9, top - 18, page + 10, top + 2, LINE);
            g.fill(page, top + 1, page + 19, top + 21, LINE);
            g.fill(page + 1, top + 2, page + 18, top + 20, 0xfff4dfad);
            g.drawItem(SOILS[i].getDefaultStack(), page + 2, top + 3);
            g.drawText(textRenderer, label("step" + i), page + 24, top, GREEN, false);
            paragraph(g, label("method" + i), page + 24, top + 12, span - 24, INK);
        }
        g.fill(page, y + 207, edge, y + 208, LINE);
        g.drawText(textRenderer, label("hint"), page, y + 212, RUST, false);
    }

    private void specimen(DrawContext g, String name) {
        Identifier texture = AlkimiCraft.id("textures/block/" + name + ".png");
        g.drawTexture(texture, page + 3, y + 15, 40, 40, 0, 0, 16, 16, 16, 16);
    }

    private void plantPage(DrawContext g, Item seed) {
        String id = key(seed);
        int edge = page + span;
        g.fill(page, y + 13, page + 46, y + 59, 0xffefd9a7);
        g.drawBorder(page, y + 13, 46, 46, LINE);
        if (SPECIMENS.containsKey(seed)) {
            specimen(g, SPECIMENS.get(seed));
            if (seed == ItemInit.COPPER_ELSHOLTZIA_SEEDS) specimen(g, "copper_elsholtzia_flower_3");
        } else {
            g.getMatrices().push();
            g.getMatrices().translate(page + 7, y + 20, 0);
            g.getMatrices().scale(2, 2, 1);
            g.drawItem(Items.GRASS_BLOCK.getDefaultStack(), 0, 0);
            g.getMatrices().pop();
        }
        g.drawText(textRenderer, label("plate", String.format("%02d", selected + 1)), page + 53, y + 16, RUST, false);
        g.drawText(textRenderer, label(id + ".name").copy().styled(s -> s.withBold(true)), page + 53, y + 31, GREEN, false);
        g.fill(page + 53, y + 46, edge, y + 47, LINE);
        g.fill(page + 53, y + 45, page + 76, y + 48, RUST);
        int top = paragraph(g, label(id + ".soil"), page, y + 66, span, GREEN);
        paragraph(g, label(id), page, top + 6, span, INK);

        int left = stock(seed);
        g.fill(page, y + 159, edge, y + 160, LINE);
        g.drawText(textRenderer, label("stock", left, PlantGuide.CAPACITY), page, y + 166, GREEN, false);
        for (int i = 0; i < PlantGuide.CAPACITY; i++) {
            int cx = page + (2 * i + 1) * span / (2 * PlantGuide.CAPACITY);
            int color = i < left ? GREEN : LINE;
            g.fill(cx - 4, y + 184, cx + 2, y + 190, color);
            g.fill(cx - 2, y + 182, cx + 4, y + 188, color);
            g.fill(cx, y + 181, cx + 4, y + 183, color);
            g.fill(cx - 2, y + 184, cx, y + 187, i < left ? 0xff9eba64 : PAPER);
        }
    }

    private int paragraph(DrawContext g, Text text, int left, int top, int maxWidth, int color) {
        var lines = textRenderer.wrapLines(text, maxWidth);
        // Narrow windows can wrap a two-line instruction onto a third line.
        int step = lines.size() > 2 && (selected == START || selected == SOIL) ? 9 : 11;
        for (var line : lines) {
            g.drawText(textRenderer, line, left, top, color, false);
            top += step;
        }
        return top;
    }
}
