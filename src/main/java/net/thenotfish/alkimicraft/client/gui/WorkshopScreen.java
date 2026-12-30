package net.thenotfish.alkimicraft.client.gui;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.tooltip.Tooltip;
import net.minecraft.item.ItemStack;
import net.minecraft.recipe.CraftingRecipe;
import net.minecraft.recipe.RecipeEntry;
import net.minecraft.recipe.ShapedRecipe;
import net.minecraft.text.OrderedText;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.Util;
import net.minecraft.util.math.MathHelper;
import net.thenotfish.alkimicraft.AlkimiCraft;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;

import static net.thenotfish.alkimicraft.client.gui.FieldIllustrations.*;
import static net.thenotfish.alkimicraft.client.gui.WorkshopLesson.label;
import static org.lwjgl.glfw.GLFW.*;

/** A second spread of the field book. The clock belongs to the page, not to the world. */
final class WorkshopScreen extends FieldBookScreen {
    private static final Identifier PLATE = FieldEntry.art("workshop");
    private static final int STEP_MS = 8500;
    private static final int PLATE_TOP = 40, PLATE_HEIGHT = 152;
    private final Screen parent;
    private final ArrayDeque<WorkshopLesson.Page> history = new ArrayDeque<>();
    WorkshopLesson lesson;
    int index;
    float progress;
    boolean playing = true;
    private long lastFrame;
    private boolean dragging, exploded;
    private float yaw, pitch, layerPitch, spread;
    private List<OrderedText> paragraph;
    private ItemStack[] ingredients;
    private ItemStack result;
    private final List<Icon> icons = new ArrayList<>(5);
    private record Icon(ItemStack stack, int cx, int cy, int size) {
        boolean contains(double x, double y) {
            return x >= cx - size / 2 && x < cx + size / 2 && y >= cy - size / 2 && y < cy + size / 2;
        }
    }
    private InkButton play;

    private WorkshopScreen(Screen parent, WorkshopLesson.Page page) {
        super(label("title"));
        this.parent = parent;
        lesson = page.lesson();
        index = page.index();
        resetView();
    }

    static void open(Screen parent, WorkshopLesson.Page page) {
        MinecraftClient.getInstance().setScreen(new WorkshopScreen(parent, page));
    }

    @Override public void close() { client.setScreen(parent); }

    private WorkshopStep step() { return lesson.steps[index]; }

    private void resetView() {
        dragging = exploded = false;
        spread = 0;
        yaw = -27;
        pitch = WorkshopModel.elevation(step());
        layerPitch = 14;
    }

    private void show(WorkshopLesson next, int number, boolean run) {
        lesson = next;
        index = number;
        playing = run;
        progress = run ? 0 : 1;
        resetView();
        clearAndInit();
    }

    private void advance(int by) {
        int next = index + by;
        if (next >= 0 && next < lesson.steps.length) show(lesson, next, playing);
    }

    private Text playLabel() {
        return label(playing ? "pause" : progress == 1 ? "replay" : "play");
    }

    private void toggle() {
        if (!playing && progress == 1) {
            show(lesson, index == lesson.steps.length - 1 ? 0 : index, true);
            return;
        }
        playing = !playing;
        play.setMessage(playLabel());
    }

    @Override protected void init() {
        super.init();
        lastFrame = Util.getMeasuringTimeMs();
        paragraph = wrapParagraph(textRenderer, step().body(), span - 4);
        readRecipe();
        layOutIcons();
        for (var topic : WorkshopLesson.values()) {
            int i = topic.ordinal(), w = i < 3 ? span : span - 18;
            int l = (i < 3 ? left : right) + w * (i % 3) / 3;
            int size = w * (i % 3 + 1) / 3 - w * (i % 3) / 3;
            button(l, 12, size, 22, topic.title(), () -> {
                history.clear();
                show(topic, 0, true);
            }, (a, b) -> {
                boolean active = lesson == topic;
                if (active || b.isSelected()) b.highlight();
                int color = active ? TEAL : RUST;
                b.graphics.fill(l, y + 33, b.getRight(), y + (active ? 35 : 34), active ? TEAL : LINE);
                int icon = textRenderer.getWidth(topic.title()) <= size - 20 ? 17 : 0;
                if (icon > 0) a.item(topic.icon, l + 10, y + 22, 16);
                a.text(topic.title(), l + (size + icon) / 2, y + 18, size - icon - 3, color, true);
            });
        }
        int count = lesson.steps.length;
        for (int i = 0; i < count; i++) {
            int n = i, l = right + i * span / count, r = right + (i + 1) * span / count;
            var title = lesson.steps[i].title();
            button(l, 175, r - l, 20, title, () -> show(lesson, n, playing), (a, b) -> {
                int cx = (l + r) / 2;
                boolean current = n == index;
                int color = current ? RUST : b.isSelected() || n < index ? TEAL : LINE;
                b.graphics.fill(cx - 7, y + 178, cx + 7, y + 192, color);
                b.graphics.fill(cx - 6, y + 179, cx + 6, y + 191, current ? RUST : PAPER);
                a.text(Text.literal(Integer.toString(n + 1)), cx, y + 181, 12, current ? PAPER : INK, true);
            }).setTooltip(Tooltip.of(title));
        }
        int quarter = span / 4;
        if (WorkshopModel.layered(step())) {
            button(left + span / 2, 198, quarter, 20, label("split"), () -> {
                exploded = !exploded;
                clearAndInit();
            }, (a, b) -> {
                if (b.isSelected() || exploded) b.highlight();
                b.center(a, label(exploded ? "join" : "split"), TEAL);
            }).setMessage(label(exploded ? "join" : "split"));
        }
        button(left + span - quarter, 198, quarter, 20, label("reset"), () -> {
            resetView();
            clearAndInit();
        }, (a, b) -> {
            if (b.isSelected()) b.highlight();
            b.center(a, label("reset"), RUST);
        });
        int third = span / 3;
        for (int dir : new int[]{-1, 1}) {
            int l = dir == -1 ? right : right + span - third;
            var caption = label(dir == -1 ? "prev" : "next");
            var control = button(l, 198, third - 1, 20, caption, () -> advance(dir), (a, b) -> {
                if (b.active && b.isSelected()) b.highlight();
                int color = b.active ? TEAL : LINE;
                a.arrow(l + (dir < 0 ? 7 : third - 8), y + 208, color, dir);
                a.text(caption, l + third / 2 - dir * 7, y + 204, third - 18, color, true);
            });
            control.active = index + dir >= 0 && index + dir < count;
        }
        play = button(right + third, 198, span - 2 * third - 1, 20, playLabel(), this::toggle, (a, b) -> {
            b.solid(TEAL);
            b.center(a, b.getMessage(), PAPER);
        });
        play.setTooltip(Tooltip.of(label("keys")));
    }

    private void readRecipe() {
        ingredients = null;
        result = ItemStack.EMPTY;
        if (step().recipe == null || client.world == null) return;
        var recipe = client.world.getRecipeManager().get(AlkimiCraft.id(step().recipe))
                .map(RecipeEntry::value).orElse(null);
        if (!(recipe instanceof CraftingRecipe) || !recipe.fits(2, 2)) return;
        var slots = recipe.getIngredients();
        if (slots.size() > 4) return;
        int columns = recipe instanceof ShapedRecipe shape ? shape.getWidth() : 2;
        ingredients = new ItemStack[]{ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY};
        for (int i = 0; i < slots.size(); i++) {
            var choices = slots.get(i).getMatchingStacks();
            if (choices.length == 0) continue;
            ingredients[2 * (i / columns) + i % columns] = choices[0];
        }
        result = recipe.getResult(client.world.getRegistryManager());
    }

    @Override public boolean keyPressed(int key, int scan, int mods) {
        switch (key) {
            case GLFW_KEY_LEFT -> advance(-1);
            case GLFW_KEY_RIGHT -> advance(1);
            case GLFW_KEY_SPACE -> toggle();
            case GLFW_KEY_HOME -> show(lesson, 0, true);
            case GLFW_KEY_BACKSPACE -> back();
            default -> { return super.keyPressed(key, scan, mods); }
        }
        return true;
    }

    private void back() {
        if (history.isEmpty()) close();
        else {
            var page = history.pop();
            show(page.lesson(), page.index(), false);
        }
    }

    private void layOutIcons() {
        icons.clear();
        if (step().recipe == null) {
            var items = step().samples;
            for (int i = 0; i < items.length; i++)
                icons.add(new Icon(items[i], right + (2 * i + 1) * span / (2 * items.length), y + 83, 26));
        } else if (!result.isEmpty()) {
            int cx = right + span / 2;
            for (int i = 0; i < 4; i++)
                icons.add(new Icon(ingredients[i], cx - 35 + 20 * (i % 2), y + 73 + 20 * (i / 2), 16));
            icons.add(new Icon(result, cx + 34, y + 83, 28));
        }
    }

    private ItemStack itemAt(double x, double y) {
        for (var icon : icons) if (icon.contains(x, y)) return icon.stack;
        return ItemStack.EMPTY;
    }

    private WorkshopLesson.Page link(ItemStack stack) {
        if (stack.isEmpty()) return null;
        var page = WorkshopLesson.forItem(stack.getItem());
        return page != null && page.step() != step() ? page : null;
    }

    @Override public boolean mouseClicked(double mx, double my, int button) {
        if (button == 1 && !history.isEmpty()) {
            back();
            return true;
        }
        var page = link(itemAt(mx, my));
        if (button == 0 && page != null) {
            if (history.size() == 32) history.removeLast();
            history.push(new WorkshopLesson.Page(lesson, index));
            show(page.lesson(), page.index(), true);
            return true;
        }
        if (button == 0 && mx >= left && mx < left + span && my >= y + PLATE_TOP && my < y + PLATE_TOP + PLATE_HEIGHT) {
            dragging = true;
            return true;
        }
        return super.mouseClicked(mx, my, button);
    }

    @Override public boolean mouseDragged(double mx, double my, int button, double dx, double dy) {
        if (!dragging || button != 0) return super.mouseDragged(mx, my, button, dx, dy);
        yaw += (float) dx * 1.25f;
        if (exploded) layerPitch = MathHelper.clamp(layerPitch + (float) dy, 0, 90);
        else pitch = MathHelper.clamp(pitch + (float) dy, 0, 90);
        return true;
    }

    @Override public boolean mouseReleased(double mx, double my, int button) {
        if (button == 0) dragging = false;
        return super.mouseReleased(mx, my, button);
    }

    @Override public void render(DrawContext g, int mx, int my, float delta) {
        long now = Util.getMeasuringTimeMs();
        long elapsed = Math.clamp(now - lastFrame, 0, 200);
        lastFrame = now;
        spread = MathHelper.stepTowards(spread, exploded ? 1 : 0, elapsed / 260f);
        if (playing && !dragging) {
            progress = Math.min(1, progress + elapsed / (float) STEP_MS);
            if (progress == 1) {
                if (index + 1 == lesson.steps.length) toggle();
                else advance(1);
            }
        }
        super.render(g, mx, my, delta);
        var hovered = itemAt(mx, my);
        if (!hovered.isEmpty()) {
            var page = link(hovered);
            if (page == null) g.drawTooltip(textRenderer, hovered.getName(), mx, my);
            else g.drawTooltip(textRenderer, List.of(hovered.getName(),
                    label("link", page.step().title()).formatted(net.minecraft.util.Formatting.AQUA),
                    label("return").formatted(net.minecraft.util.Formatting.GRAY)), mx, my);
        }
    }

    @Override public void renderBackground(DrawContext g, int mx, int my, float delta) {
        super.renderBackground(g, mx, my, delta);
        var a = new FieldIllustrations(g, textRenderer);
        int top = y + PLATE_TOP;
        g.drawBorder(left - 1, top - 1, span + 2, PLATE_HEIGHT + 2, 0xff8e744d);
        g.drawTexture(PLATE, left, top, span, PLATE_HEIGHT, 0, 0, 176, PLATE_HEIGHT, 176, PLATE_HEIGHT);
        new WorkshopModel(g, step(), progress, spread).draw(left, top, span, PLATE_HEIGHT, yaw,
                MathHelper.lerp(spread, pitch, layerPitch));
        a.text(label("rotate"), left + span / 4, y + 204, span / 2 - 3, INK, true);
        a.text(step().title().copy().styled(s -> s.withBold(true)), right + 2, y + 44, span - 40, TEAL, false);
        a.text(Text.literal((index + 1) + " / " + lesson.steps.length), right + span - 17, y + 44, 34, RUST, true);
        g.fill(right, y + 59, right + span, y + 107, 0xfff0dfb8);
        g.drawBorder(right, y + 59, span, 48, LINE);
        if (step().recipe == null) {
            int n = icons.size();
            for (int i = 0; i < n - 1; i++) {
                int join = right + (i + 1) * span / n;
                if (step() == WorkshopStep.PLAN || step() == WorkshopStep.BED || step() == WorkshopStep.ALIGN)
                    a.text(Text.literal("+"), join, y + 79, 9, RUST, true);
                else a.arrow(join, y + 83, RUST, 1);
            }
        } else if (!result.isEmpty()) {
            int cx = right + span / 2;
            for (int i = 0; i < 4; i++) {
                int x = icons.get(i).cx, cy = icons.get(i).cy;
                g.fill(x - 9, cy - 9, x + 9, cy + 9, PAPER);
                g.drawBorder(x - 10, cy - 10, 20, 20, LINE);
            }
            a.arrow(cx + 9, y + 83, RUST, 1);
        } else a.text(label("missing"), right + span / 2, y + 79, span - 6, RUST, true);
        for (var icon : icons) slot(g, icon, mx, my);

        int t = y + 113, spacing = Math.min(13, 60 / Math.max(1, paragraph.size()));
        for (var line : paragraph) {
            g.drawText(textRenderer, line, right + 2, t, INK, false);
            t += spacing;
        }
        g.fill(right, y + 184, right + span, y + 186, LINE);
        int filled = (int) (span * (index + progress) / lesson.steps.length);
        g.fill(right, y + 184, right + filled, y + 186, TEAL);
    }

    private void slot(DrawContext g, Icon icon, int mx, int my) {
        var stack = icon.stack;
        int cx = icon.cx, cy = icon.cy, size = icon.size;
        if (stack.isEmpty()) return;
        int half = size / 2;
        if (icon.contains(mx, my)) {
            g.fill(cx - half, cy - half, cx + half, cy + half, 0x45407869);
        }
        var matrices = g.getMatrices();
        matrices.push();
        matrices.translate(cx - half, cy - half, 0);
        matrices.scale(size / 16f, size / 16f, 1);
        g.drawItem(stack, 0, 0);
        matrices.pop();
        if (stack.getCount() > 1) {
            matrices.push();
            matrices.translate(0, 0, 220);
            String count = Integer.toString(stack.getCount());
            int x = cx + half - textRenderer.getWidth(count), y = cy + half - 7;
            g.fill(x - 2, y - 1, cx + half + 1, y + 9, TEAL);
            g.drawText(textRenderer, count, x, y, PAPER, false);
            matrices.pop();
        }
    }
}
