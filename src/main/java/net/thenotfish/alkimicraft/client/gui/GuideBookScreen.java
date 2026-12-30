package net.thenotfish.alkimicraft.client.gui;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.NbtComponent;
import net.minecraft.text.OrderedText;
import net.minecraft.text.Text;
import net.minecraft.util.Hand;
import net.thenotfish.alkimicraft.init.ItemInit;
import net.thenotfish.alkimicraft.items.PlantGuide;
import org.lwjgl.glfw.GLFW;

import java.util.List;

import static net.thenotfish.alkimicraft.client.gui.FieldEntry.*;
import static net.thenotfish.alkimicraft.client.gui.FieldIllustrations.*;

@Environment(EnvType.CLIENT)
public final class GuideBookScreen extends FieldBookScreen {
    private static final int PAGE_SIZE = 10;
    private final Hand hand;
    private final int[] stock = new int[ItemInit.SEEDS.size()];
    private NbtComponent previousStock;
    private int first, selected = -1, phase;
    private boolean notes, soil, colony;
    private FieldRoutes recipe;
    private List<OrderedText> paragraph = List.of();
    private InkButton one, all;

    private GuideBookScreen(Hand hand) {
        super(ItemInit.PLANT_GUIDE.getName());
        this.hand = hand;
    }

    public static void open(Hand hand) {
        MinecraftClient.getInstance().setScreen(new GuideBookScreen(hand));
    }

    @Override public boolean shouldPause() { return false; }

    @Override protected void init() {
        super.init();
        one = all = null;
        if (selected < 0) indexButtons(); else plantButtons(FieldEntry.at(selected));
        refreshStock();
    }

    @Override public void tick() {
        if (client.player == null || !client.player.getStackInHand(hand).isOf(ItemInit.PLANT_GUIDE)) close();
        else refreshStock();
    }

    private void refreshStock() {
        if (client.player == null) return;
        var book = client.player.getStackInHand(hand);
        var data = book.getOrDefault(DataComponentTypes.CUSTOM_DATA, NbtComponent.DEFAULT);
        if (data != previousStock) {
            for (int i = 0; i < stock.length; i++) stock[i] = PlantGuide.remaining(book, ItemInit.SEEDS.get(i));
            previousStock = data;
        }
        if (one != null) one.active = all.active = stock[selected] > 0;
    }

    private void showPlant(int index) {
        selected = Math.floorMod(index, stock.length);
        first = selected / PAGE_SIZE * PAGE_SIZE;
        phase = FieldEntry.at(selected).samples.length - 1;
        colony = false;
        notes = false;
        recipe = null;
        clearAndInit();
    }

    private void index() {
        selected = -1;
        notes = false;
        recipe = null;
        clearAndInit();
    }

    private void changePage(int delta) {
        if (selected >= 0) showPlant(selected + delta);
        else {
            int pages = (stock.length + PAGE_SIZE - 1) / PAGE_SIZE;
            first = Math.floorMod(first / PAGE_SIZE + delta, pages) * PAGE_SIZE;
            clearAndInit();
        }
    }

    @Override public boolean keyPressed(int key, int scanCode, int modifiers) {
        if (key == GLFW.GLFW_KEY_BACKSPACE && (selected >= 0 || recipe != null)) {
            index();
            return true;
        }
        if (key == GLFW.GLFW_KEY_LEFT || key == GLFW.GLFW_KEY_RIGHT) {
            changePage(key == GLFW.GLFW_KEY_LEFT ? -1 : 1);
            return true;
        }
        return super.keyPressed(key, scanCode, modifiers);
    }

    private void indexButtons() {
        int cell = span / 2;
        boolean vertical = false;
        for (int i = first; i < Math.min(first + PAGE_SIZE, stock.length); i++)
            if (textRenderer.getWidth(FieldEntry.at(i).title()) > cell - 32) vertical = true;
        final boolean stacked = vertical;
        for (int i = first; i < Math.min(first + PAGE_SIZE, stock.length); i++) {
            int id = i, n = i - first;
            FieldEntry entry = FieldEntry.at(id);
            button(left + (n % 2) * cell, 34 + (n / 2) * 33, cell - 1, 32, entry.title(), () -> showPlant(id),
                    (a, b) -> {
                        int l = b.getX(), t = b.getY();
                        if (b.isSelected()) b.highlight();
                        int countColor = stock[id] > 0 ? TEAL : RUST;
                        if (stacked) {
                            a.sample(entry.full(), l + cell / 2, t + 20, 20);
                            a.text(entry.title(), l + cell / 2, t + 21, cell - 4, INK, true);
                            a.text(Text.literal(Integer.toString(stock[id])), l + cell - 10, t + 4, 15, countColor, true);
                        } else {
                            int size = Math.min(28, cell - 41);
                            a.sample(entry.full(), l + 2 + size / 2, t + 29, size);
                            a.text(entry.title(), l + size + 4, t + 6, cell - size - 5, INK, false);
                            a.item(entry.seed, l + size + 10, t + 22, 13);
                            a.text(Text.literal("×" + stock[id]), l + size + 18, t + 17, cell - size - 19, countColor, false);
                        }
                    });
        }
        navigation();
        int tab = (span - 23) / 2;
        for (int i = 0; i < 2; i++) {
            boolean page = i == 1;
            var name = label(page ? "soilTab" : "start");
            button(right + i * (tab + 2), 11, tab, 18, name, () -> {
                soil = page;
                recipe = null;
                clearAndInit();
            }, (a, b) -> {
                if (soil == page || b.isSelected()) b.highlight();
                b.graphics.fill(b.getX(), y + 27, b.getRight(), y + (soil == page ? 29 : 28), soil == page ? TEAL : LINE);
                b.center(a, name, soil == page ? TEAL : RUST);
            });
        }
        if (recipe == null) {
            var workshop = WorkshopKey.hint();
            button(right, 199, span, 19, workshop, () -> WorkshopScreen.open(this,
                    new WorkshopLesson.Page(WorkshopLesson.KILN, 0)), (a, b) -> {
                b.solid(TEAL);
                a.item(net.thenotfish.alkimicraft.glass.Glassworks.GLASS_KILN.asItem(), right + 12, y + 208, 16);
                a.text(workshop, right + span / 2 + 2, y + 204, span - 43, PAPER, true);
                a.arrow(right + span - 10, y + 208, GOLD, 1);
            });
            var lines = soil ? FieldRoutes.SOIL : FieldRoutes.RAIN;
            for (int i = 0; i < lines.length; i++) {
                var row = lines[i];
                button(right, 93 + 26 * i, span, 25, row.title(), () -> {
                    recipe = row;
                    clearAndInit();
                }, (a, b) -> {
                    if (b.isSelected()) b.highlight();
                    int width = span / 2;
                    row.sequence(a, right + 1, b.getY() + 13, width - 2, false);
                    a.text(row.title(), right + width + 3, b.getY() + 8, span - width - 12, INK, false);
                    a.text(Text.literal("›"), right + span - 5, b.getY() + 8, 8, RUST, true);
                    b.graphics.fill(right + 2, b.getY() + 25, right + span - 2, b.getY() + 26, FAINT);
                });
            }
        } else {
            paragraph = wrapParagraph(textRenderer, recipe.details(), span - 4);
            int back = span / 4;
            button(right, 197, back, 21, label("back"), this::index, (a, b) -> {
                if (b.isSelected()) b.highlight();
                b.center(a, label("back"), RUST);
            });
            int w = (span - back) / recipe.links.length;
            for (int i = 0; i < recipe.links.length; i++) {
                FieldEntry link = recipe.links[i];
                button(right + back + i * w, 197, w - 1, 21, link.title(),
                        () -> showPlant(ItemInit.SEEDS.indexOf(link.seed)), (a, b) -> {
                            b.solid(TEAL);
                            b.center(a, link.title(), PAPER);
                        });
            }
        }
    }

    private void navigation() {
        for (int dir : new int[]{-1, 1}) {
            button(dir < 0 ? left : left + span - 36, 200, 36, 20, label(dir < 0 ? "prev" : "next"),
                    () -> changePage(dir), (a, b) -> {
                        if (b.isSelected()) b.highlight();
                        a.arrow(b.getX() + 18, b.getY() + 10, b.isSelected() ? RUST : TEAL, dir);
                    });
        }
    }

    private void plantButtons(FieldEntry entry) {
        paragraph = wrapParagraph(textRenderer, notes ? label(entry.key) : entry.caption("summary"), span - 4);
        button(left, 11, 54, 18, label("index"), this::index, (a, b) -> {
            if (b.isSelected()) b.highlight();
            a.arrow(left + 7, y + 20, RUST, -1);
            a.text(label("index"), left + 17, y + 15, 36, TEAL, false);
        });
        if (entry.isMat()) {
            int tabs = (span - 55) / 2;
            for (int i = 0; i < 2; i++) {
                boolean group = i == 1;
                var title = label(group ? "colony" : "sample");
                button(left + 55 + tabs * i, 11, tabs, 18, title, () -> colony = group, (a, b) -> {
                    if (colony == group || b.isSelected()) b.highlight();
                    if (colony == group) b.graphics.fill(b.getX(), y + 27, b.getRight(), y + 29, TEAL);
                    b.center(a, title, colony == group ? TEAL : RUST);
                });
            }
        }
        String[] phases = entry.caption("phases").getString().split("[|]");
        int count = entry.samples.length;
        for (int i = 0; i < count; i++) {
            int id = i, l = left + i * span / count, end = left + (i + 1) * span / count;
            Text name = Text.literal(i < phases.length ? phases[i] : Integer.toString(i + 1));
            button(l, 147, end - l, 44, name, () -> phase = id, (a, b) -> {
                if (b.isSelected() || id == phase) b.highlight();
                int cx = (l + end) / 2;
                int size = entry == REED ? 9 * (id + 1) : Math.min(28, end - l - 4);
                a.sample(entry.samples[id], cx, y + 177, size);
                a.text(name, cx, y + 179, end - l - 3, phase == id ? TEAL : INK, true);
                if (id == phase) b.graphics.fill(l + 1, y + 190, end - 1, y + 192, TEAL);
            });
        }
        navigation();
        var tab = label(notes ? "figure" : "notes");
        button(right + span - 63, 11, 42, 18, tab, () -> {
            notes = !notes;
            clearAndInit();
        }, (a, b) -> {
            b.highlight();
            b.graphics.fill(b.getX(), y + 27, b.getRight(), y + 29, b.isSelected() ? RUST : TEAL);
            b.center(a, tab, b.isSelected() ? RUST : TEAL);
        });

        FieldEntry other = FieldEntry.of(entry.related);
        button(right, 153, span, 18, other.title(), () -> showPlant(ItemInit.SEEDS.indexOf(entry.related)), (a, b) -> {
            if (b.isSelected()) b.highlight();
            int pad = textRenderer.getWidth(label("related")) + 8;
            if (pad + 41 + textRenderer.getWidth(other.title()) > span) pad = 1;
            else a.text(label("related"), right + 3, y + 158, pad, RUST, false);
            a.sample(other.full(), right + pad + 9, y + 170, 17);
            a.text(other.title(), right + pad + 22, y + 158, span - pad - 41, TEAL, false);
            a.arrow(right + span - 9, y + 162, TEAL, 1);
        });
        int half = (span - 4) / 2;
        one = takeButton(right, half, selected, false);
        all = takeButton(right + half + 4, span - half - 4, selected, true);
    }

    private InkButton takeButton(int l, int w, int index, boolean takeAll) {
        var caption = label(takeAll ? "all" : "one");
        return button(l, 197, w, 21, caption,
                () -> ClientPlayNetworking.send(new PlantGuide.Take(hand == Hand.OFF_HAND, index, takeAll)), (a, b) -> {
                    b.solid(takeAll ? RUST : TEAL);
                    b.center(a, caption, PAPER);
                });
    }

    @Override public void renderBackground(DrawContext g, int mx, int my, float delta) {
        super.renderBackground(g, mx, my, delta);
        var a = new FieldIllustrations(g, textRenderer);
        if (selected < 0) indexPage(g, a); else plantPage(g, a, FieldEntry.at(selected));
        int page = selected < 0 ? first / PAGE_SIZE + 1 : selected + 1;
        int total = selected < 0 ? (stock.length + PAGE_SIZE - 1) / PAGE_SIZE : stock.length;
        g.fill(left, y + 198, left + span, y + 199, LINE);
        a.text(Text.literal(page + "  /  " + total), left + span / 2, y + 206, span - 72, RUST, true);
    }

    private static Text heading(Text text) {
        return text.copy().styled(style -> style.withBold(true));
    }

    private void indexPage(DrawContext g, FieldIllustrations a) {
        a.item(ItemInit.PLANT_GUIDE, left + 10, y + 20, 19);
        a.text(heading(label("flora")), left + 25, y + 15, span - 25, TEAL, false);
        g.fill(left, y + 30, left + span, y + 31, LINE);
        int divider = left + span / 2 - 1;
        g.fill(divider, y + 34, divider + 1, y + 198, FAINT);
        for (int i = 1; i < 5; i++) {
            int top = y + 33 + 33 * i;
            g.fill(left, top, left + span, top + 1, FAINT);
        }
        if (recipe == null) {
            a.indexPicture(soil, right, y + 34, span);
        } else {
            a.text(heading(recipe.title()), right + span / 2, y + 40, span, TEAL, true);
            g.fill(right, y + 54, right + span, y + 124, 0xfff1dfb5);
            g.drawBorder(right, y + 54, span, 70, LINE);
            recipe.plate(a, right + 1, y + 55, span - 2);
            drawParagraph(g, y + 130, y + 194);
        }
    }

    private void plantPage(DrawContext g, FieldIllustrations a, FieldEntry entry) {
        if (!entry.isMat()) {
            a.text(entry.caption("soil"), left + (span + 54) / 2, y + 15, span - 55, RUST, true);
        }
        if (colony) a.colony(entry, phase, left, y + 34, span);
        else a.specimen(entry, phase, left, y + 34, span);
        a.text(heading(entry.title()), left + span / 2, y + 130, span, TEAL, true);
        g.fill(left, y + 143, left + span, y + 144, LINE);

        a.text(heading(notes ? label("fieldNotes") : entry.caption("heading")), right, y + 15, span - 66, TEAL, false);
        if (notes) {
            int top = y + 35;
            if (entry.isMat()) {
                a.text(entry.caption("soil"), right + 2, top, span - 4, RUST, false);
                top += 14;
            }
            g.fill(right, top, right + span, top + 1, LINE);
            drawParagraph(g, top + 8, y + 151);
        } else {
            a.diagram(entry, right, y + 35, span);
            drawParagraph(g, y + 110, y + 151);
        }
        g.fill(right, y + 173, right + span, y + 174, LINE);
        a.item(entry.seed, right + 8, y + 185, 16);
        int count = stock[selected], cap = PlantGuide.CAPACITY;
        var amount = label("seedStore", count);
        int edge = right + span, space = Math.min(8, (span - 70) / cap);
        a.text(amount, right + 18, y + 180, span - space * cap - 21, TEAL, false);
        for (int i = 0; i < cap; i++) {
            int cx = edge - (cap - i) * space + space / 2;
            int color = i < count ? TEAL : LINE;
            g.fill(cx - 2, y + 184, cx + 1, y + 188, color);
            g.fill(cx - 1, y + 182, cx + 2, y + 187, color);
            g.fill(cx, y + 181, cx + 2, y + 183, color);
            g.fill(cx - 1, y + 184, cx, y + 186, i < count ? 0xff91aa6b : PAPER);
        }
    }

    private void drawParagraph(DrawContext g, int top, int bottom) {
        int lineHeight = Math.min(13, (bottom - top) / Math.max(1, paragraph.size()));
        for (var line : paragraph) {
            g.drawText(textRenderer, line, right + 2, top, INK, false);
            top += lineHeight;
        }
    }
}
