package net.thenotfish.alkimicraft.client.gui;

import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.item.Item;
import net.minecraft.item.Items;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.thenotfish.alkimicraft.blocks.MatConnections;
import net.thenotfish.alkimicraft.init.ItemInit;

import static net.thenotfish.alkimicraft.client.gui.FieldEntry.*;

/** Pixel illustrations drawn with the current resource pack's plant sprites.
 * Each plate uses its own diagram. Distances and percentages are also in the notes. */
final class FieldIllustrations {
    static final int INK = 0xff3e3226, TEAL = 0xff224f46, RUST = 0xff904125;
    static final int LINE = 0xffc8ae7a, FAINT = 0xffe3cfa2, PAPER = 0xfffff0cd;
    private static final int BLUE = 0xff397579, WATER = 0xff67a9ac, DIRTY = 0xff8c7e37;
    private static final Identifier[] ASH_LAYERS = {
            block("ash_block"), block("ash_block_clean_1"), block("ash_block_clean_2"), block("ash_block_clean_3")
    };

    private final DrawContext g;
    private final TextRenderer font;

    FieldIllustrations(DrawContext g, TextRenderer font) {
        this.g = g;
        this.font = font;
    }

    void text(Text label, int x, int y, int maxWidth, int color, boolean centered) {
        int width = font.getWidth(label);
        if (width == 0) return;
        float scale = Math.min(1, (float) maxWidth / width);
        int left = centered ? x - (int) (width * scale / 2) : x;
        if (scale == 1) {
            g.drawText(font, label, left, y, color, false);
        } else {
            g.getMatrices().push();
            g.getMatrices().translate(left, y + (1 - scale) * 4, 0);
            g.getMatrices().scale(scale, scale, 1);
            g.drawText(font, label, 0, 0, color, false);
            g.getMatrices().pop();
        }
    }

    void item(Item item, int cx, int cy, int size) {
        var matrices = g.getMatrices();
        matrices.push();
        matrices.translate(cx - size / 2, cy - size / 2, 0);
        matrices.scale(size / 16f, size / 16f, 1);
        g.drawItem(item.getDefaultStack(), 0, 0);
        matrices.pop();
    }

    void sprite(Identifier id, int x, int y, int w, int h) {
        g.drawTexture(id, x, y, w, h, 0, 0, 16, 16, 16, 16);
    }

    void sample(Sample frame, int cx, int bottom, int size) {
        if (frame.item() != null) {
            item(frame.item(), cx, bottom - size / 2, size);
            return;
        }
        if (frame.layers() == 1) {
            sprite(frame.sprite(), cx - size / 2, bottom - size, size, size);
            if (frame.overlay() != null) sprite(frame.overlay(), cx - size / 2, bottom - size, size, size);
        } else {
            int h = size / frame.layers();
            int w = Math.min(size, h * 3 / 2);
            for (int i = 1; i <= frame.layers(); i++)
                sprite(frame.sprite(), cx - w / 2, bottom - i * h, w, h);
        }
    }

    private void frame(int x, int y, int w, int h) {
        g.drawBorder(x - 1, y - 1, w + 2, h + 2, 0xff8e744d);
        for (int xx : new int[]{x - 1, x + w - 1}) {
            for (int yy : new int[]{y - 1, y + h - 1}) g.fill(xx, yy, xx + 2, yy + 2, 0xffbe985e);
        }
    }

    void indexPicture(boolean soil, int x, int y, int w) {
        int h = 56;
        g.drawTexture(soil ? GROVE : EMBER.habitat, x, y, w, h, 0, 0, 176, 88, 176, 88);
        if (!soil) {
            sample(EMBER.full(), x + w - 29, y + 51, 40);
            sample(PLUME.full(), x + w - 58, y + 49, 23);
            sample(MOSS.full(), x + w - 47, y + 53, 10);
        } else {
            sample(POPLAR.full(), x + w - 32, y + 50, 41);
            sample(BEANS.full(), x + w - 56, y + 50, 22);
        }
        g.fill(x, y + 36, x + w, y + h, 0x43221516);
        g.drawTextWithShadow(font, label(soil ? "earth" : "chapter").copy().styled(s -> s.withBold(true)),
                x + 7, y + 40, PAPER);
        frame(x, y, w, h);
    }

    private static final Identifier GROVE = art("grove");
    private static final Identifier ASH_LENS = art("lens_ash");
    private static final Identifier SAND_LENS = art("lens_sand");
    private static final Identifier ROCK_LENS = art("lens_rock");

    // The upper right patch touches only a corner. The lower group includes a
    // two-by-two square so the player can see young runners close up as they grow.
    private static final String[] BED = {"..##.#", ".####.", "##.##."};
    private static final int[][] BED_MASKS = previewMasks();
    private static final Identifier ASH_BED = art("bed_ash");
    private static final Identifier ROCK_BED = art("bed_rock");
    private static final Identifier SAND_BED = art("bed_sand");

    private static int[][] previewMasks() {
        int[][] masks = new int[4][18];
        for (int phase = 0; phase < 4; phase++) {
            for (int i = 0; i < 18; i++) {
                int col = i % 6, row = i / 6, width = phase + 1;
                if (BED[row].charAt(col) == '.') continue;
                masks[phase][i] = MatConnections.pattern((u, v) -> {
                    int x = col + u, y = row + v;
                    return x >= 0 && x < 6 && y >= 0 && y < 3 && BED[y].charAt(x) == '#' ? width : 0;
                });
            }
        }
        return masks;
    }

    void colony(FieldEntry entry, int phase, int x, int y, int w) {
        var bed = entry == MOSS ? ASH_BED : entry == LICHEN ? ROCK_BED : SAND_BED;
        g.drawTexture(bed, x, y, w, 88, 0, 0, 176, 88, 176, 88);
        int half = Math.min(11, (w - 4) / 12);
        for (int i = 0; i < 18; i++) {
            int col = i % 6, row = i / 6;
            if (BED[row].charAt(col) == '.') continue;
            int cx = x + w / 2 + (2 * col - 5) * half, cy = y + 37 + (row - 1) * 2 * half;
            int links = BED_MASKS[phase][i];
            for (int q = 0; q < 4; q++) {
                int tile = MatConnections.tile(links, q);
                if (tile == 0) continue;
                int k = tile + 32 * ((i + q) & 3);
                int dx = q & 1, dy = q >> 1;
                int u = 8 * ((k & 15) + 1 - dx), v = 8 * ((k >> 4) + 1 - dy);
                g.drawTexture(entry.runners, cx + (dx - 1) * half, cy + (dy - 1) * half,
                        half, half, u, v, dx == 0 ? -8 : 8, dy == 0 ? -8 : 8, 128, 64);
            }
            var m = g.getMatrices();
            m.push();
            m.translate(cx, cy, 0);
            m.multiply(net.minecraft.util.math.RotationAxis.POSITIVE_Z.rotationDegrees(90 * ((i * 7 + row) & 3)));
            sample(entry.samples[phase], 0, half, half * 2);
            m.pop();
        }
        g.fill(x, y + 73, x + w, y + 88, 0xbf33281e);
        text(label("edgeNote"), x + w / 2, y + 76, w - 4, PAPER, true);
        frame(x, y, w, 88);
    }

    void specimen(FieldEntry entry, int phase, int x, int y, int w) {
        final int h = 88, cx = x + w / 2;
        g.drawTexture(entry.habitat, x, y, w, h, 0, 0, 176, 88, 176, 88);
        Sample selected = entry.samples[phase];
        if (entry.isMat()) {
            var lens = entry == MOSS ? ASH_LENS : entry == CRUST ? SAND_LENS : ROCK_LENS;
            g.drawTexture(lens, cx - 35, y + 9, 0, 0, 71, 71, 71, 71);
            sample(selected, cx, y + 68, 48);
        } else {
            int bottom = y + (entry == REED ? 70 : 77);
            int r = phase == 0 ? 11 : 23;
            g.fill(cx - r, bottom - 3, cx + r, bottom + 1, 0x68201d1c);
            g.fill(cx - r + 5, bottom - 4, cx + r - 5, bottom + 2, 0x42201d1c);
            if (entry == REED) {
                // Stems add one segment at a time, with the bottom fixed below water.
                for (int i = 0; i <= phase; i++) sprite(selected.sprite(), cx - 14, bottom - 21 * (i + 1), 28, 21);
                g.fill(cx - 20, bottom - 3, cx + 20, bottom, phase == 2 ? 0xac72b0ad : 0xb59c8b4d);
            } else {
                sample(selected, cx, bottom, selected.item() == null ? 68 : 52);
            }
        }
        frame(x, y, w, h);
    }

    void arrow(int cx, int cy, int color, int dir) {
        g.fill(cx - 5, cy, cx + 6, cy + 1, color);
        for (int i = 0; i < 4; i++) {
            int x = cx + dir * (5 - i);
            g.fill(x, cy - i, x + 1, cy + i + 1, color);
        }
    }

    private void earth(int x, int y, int w, int color) {
        g.fill(x, y, x + w, y + 10, color);
        g.fill(x, y, x + w, y + 1, 0x48ffffff);
        for (int i = 1; i < w - 2; i += 5) {
            int top = y + 2 + (i * 7) % 6;
            g.fill(x + i, top, x + i + 2, top + 1, (i % 3 == 0) ? 0x552b1a11 : 0x56ffe2a9);
        }
    }

    private void flow(int x, int y, int length) {
        g.fill(x, y, x + length, y + 1, BLUE);
        for (int i = 1; i <= 2; i++)
            g.fill(x + length - 1 - i, y - i, x + length - i, y + i + 1, BLUE);
    }

    private void tub(int cx, int y, int color) {
        earth(cx - 17, y + 6, 34, 0xffc59a62);
        g.fill(cx - 17, y - 2, cx + 17, y + 7, 0xffb58b5a);
        g.fill(cx - 12, y, cx + 12, y + 10, color);
        g.fill(cx - 12, y, cx + 12, y + 2, 0x57ffffff);
        g.fill(cx - 7, y + 4, cx - 1, y + 5, 0x66ffffff);
    }

    private void trio(int x, int y, int w, Sample left, Sample middle, Sample right) {
        int s = Math.min(32, w / 4);
        sample(left, x + w / 6, y + 26 + s / 2, s);
        sample(middle, x + w / 2, y + 26 + s / 2, s);
        sample(right, x + w * 5 / 6, y + 26 + s / 2, s);
        arrow(x + w / 3, y + 26, RUST, 1);
        arrow(x + w * 2 / 3, y + 26, RUST, 1);
    }

    private void wind(boolean bud, int x, int y, int w) {
        int cx = x + w / 2;
        earth(x + 6, y + 39, w - 12, bud ? 0xff4a4244 : 0xffc7a26b);
        for (int j = 0; j < 3; j++) {
            flow(x + 9 + (j % 2) * 6, y + 11 + j * 6, w / 4);
            flow(cx + 18 + (j % 2) * 3, y + 14 + j * 5, w / 8 + j * 2);
        }
        sample(bud ? EMBER.full() : PLUME.full(), cx, y + 40, bud ? 39 : 37);
        if (bud) {
            for (int d : new int[]{-1, 1}) sprite(MOSS.full().sprite(), cx + d * (w / 3) - 9, y + 34, 18, 7);
        } else {
            sample(BELL.samples[1], x + w - 19, y + 40, 20);
        }
    }

    private void clean(int x, int y, int w) {
        int step = (w - 10) / 5;
        for (int i = 0; i < 5; i++) {
            int left = x + 5 + i * step;
            if (i < 4) {
                sprite(ASH_LAYERS[i], left, y + 13, step - 1, 24);
            } else {
                earth(left, y + 13, step, 0xffebd79d);
                earth(left, y + 23, step, 0xffebd79d);
                g.fill(left, y + 33, left + step, y + 37, 0xffdeca94);
            }
            // Gold capsules only appear when the last ash is gone.
            sprite(MOSS.samples[i == 4 ? 3 : Math.min(2, i)].sprite(), left, y + 6, step - 1, 12);
            text(Text.literal(i * 25 + "%"), left + step / 2, y + 39, step - 1, INK, true);
        }
    }

    void basin(int x, int y, int w) {
        int cx = x + w / 2;
        // Cross-section: fresh plant cover, open sky and one empty block over sand.
        g.fill(x + 1, y + 1, x + w - 1, y + 34, 0xffb0c4bc);
        for (int i = 0; i < 3; i++) {
            int dx = cx - 35 + 15 * i;
            g.fill(dx, y + 7 - i * 2, dx + 34, y + 12 + i, 0xff827c7a);
            g.fill(dx - 5, y + 9, dx + 36, y + 14, 0xff5d5c63);
        }
        for (int i = 0; i < 9; i++) {
            int dx = cx - 26 + i * 7, top = y + 16 + i * 3 % 7;
            g.fill(dx, top, dx + 1, top + 4, BLUE);
            g.fill(dx - 1, top + 3, dx, top + 6, BLUE);
        }
        int r = 12;
        earth(x + 1, y + 28, w - 2, 0xffc29868);
        earth(x + 1, y + 37, w - 2, 0xffb18251);
        earth(x + 1, y + 44, w - 2, 0xff856450);
        earth(cx - r, y + 44, r * 2, 0xfff0d092);
        g.fill(cx - r, y + 28, cx + r, y + 44, 0xffb0c4bc);
        g.fill(cx - r, y + 33, cx + r, y + 44, DIRTY);
        g.fill(cx - r, y + 33, cx + r, y + 35, 0xffc9bb72);
        g.fill(cx - 8, y + 37, cx + 1, y + 38, 0xffb4a057);
        sample(PLUME.full(), x + 21, y + 29, 27);
        sample(ARTEMISIA.full(), x + w - 26, y + 29, 24);
        sample(PLUME.samples[1], x + w - 43, y + 29, 18);
        // Plan view of the four retaining blocks.
        for (int i = 0; i < 5; i++) {
            int xx = x + 21 + (i == 1 ? -7 : i == 2 ? 7 : 0);
            int yy = y + 41 + (i == 3 ? -7 : i == 4 ? 7 : 0);
            g.fill(xx - 3, yy - 3, xx + 4, yy + 4, 0xff755938);
            g.fill(xx - 2, yy - 2, xx + 3, yy + 3, i == 0 ? DIRTY : 0xffefd292);
        }
    }

    void purify(int x, int y, int w) {
        for (int i = 0; i < 3; i++) {
            int cx = x + (2 * i + 1) * w / 6;
            tub(cx, y + 32, i == 2 ? WATER : DIRTY);
            for (int j = 0; j <= i; j++) sprite(REED.full().sprite(), cx - 10, y + 36 - (j + 1) * 11, 20, 11);
        }
        arrow(x + w / 3, y + 24, RUST, 1);
        arrow(x + 2 * w / 3, y + 24, RUST, 1);
    }

    private void roots(int x, int y, int w) {
        int cx = x + w / 2;
        earth(x + 6, y + 29, w - 12, 0xffcfb47d);
        earth(x + 6, y + 39, w - 12, 0xffbea06a);
        earth(cx - 26, y + 29, 52, 0xffa97b4b);
        earth(cx - 12, y + 39, 24, 0xff936440);
        sample(POPLAR.full(), cx, y + 29, 30);
        for (int i = 0; i < 20; i++) {
            g.fill(cx - 1, y + 28 + i, cx + 2, y + 29 + i, INK);
            for (int sign : new int[]{-1, 1}) {
                int bx = cx + sign * i, by = y + 30 + i / 3;
                g.fill(bx, by, bx + 1, by + 2, INK);
            }
        }
        arrow(cx - 38, y + 22, TEAL, -1);
        arrow(cx + 38, y + 22, TEAL, 1);
    }

    void captions(Text caption, int x, int top, int w) {
        String[] words = caption.getString().split("[|]");
        for (int i = 0; i < words.length; i++)
            text(Text.literal(words[i]), x + (2 * i + 1) * w / (2 * words.length), top, w / words.length - 3, TEAL, true);
    }

    void diagram(FieldEntry entry, int x, int y, int w) {
        g.fill(x, y, x + w, y + 68, 0xfff1dfb5);
        g.drawBorder(x, y, w, 68, LINE);
        int cx = x + w / 2;
        switch (entry) {
            case EMBER, PLUME -> wind(entry == EMBER, x, y, w);
            case MOSS -> clean(x, y, w);
            case REED -> purify(x, y, w);
            case POPLAR -> roots(x, y, w);
            case BELL -> {
                sample(BELL.full(), x + w / 6, y + 42, 33);
                for (int j = 0; j < 4; j++) item(ItemInit.DEWDROP, cx - 8 + (j % 2) * 16, y + 17 + (j / 2) * 15, 22);
                tub(x + w * 5 / 6, y + 24, WATER);
                arrow(x + w / 3, y + 26, RUST, 1);
                arrow(x + w * 2 / 3, y + 26, RUST, 1);
            }
            case LICHEN -> trio(x, y, w, FieldEntry.item(Items.STONE), LICHEN.full(), FieldEntry.item(Items.GRAVEL));
            case ROSETTE -> trio(x, y, w, FieldEntry.item(Items.GRAVEL), ROSETTE.full(), FieldEntry.item(Items.SAND));
            case ARTEMISIA -> trio(x, y, w, FieldEntry.item(Items.SAND), ARTEMISIA.full(), FieldEntry.item(ItemInit.LOAMY_SAND));
            case CRUST -> {
                trio(x, y, w, FieldEntry.item(Items.GRAVEL), CRUST.full(), FieldEntry.item(ItemInit.LOAMY_SAND));
                item(Items.SAND, x + w / 6 + 8, y + 37, 17);
            }
            case BUCKTHORN -> trio(x, y, w, BUCKTHORN.full(), FieldEntry.item(ItemInit.SEA_BUCKTHORN_FRUITS), BUCKTHORN.samples[2]);
            case BEANS -> trio(x, y, w, FieldEntry.item(ItemInit.SANDY_LOAM), BEANS.full(), FieldEntry.item(ItemInit.BARREN_LOAM));
            case GRASS -> {
                item(ItemInit.BARREN_LOAM, x + w / 6, y + 15, 23);
                item(Items.DIRT, x + w / 6, y + 39, 23);
                item(ItemInit.GRASS_SEEDS, cx, y + 26, 30);
                for (int j = 0; j < 2; j++) {
                    arrow(x + w / 3, y + 15 + 24 * j, RUST, 1);
                    arrow(x + w * 2 / 3, y + 15 + 24 * j, RUST, 1);
                }
                item(ItemInit.SPARSE_GRASS_BLOCK, x + w * 5 / 6, y + 15, 23);
                item(Items.GRASS_BLOCK, x + w * 5 / 6, y + 39, 23);
            }
            case GLASSWORT -> {
                trio(x, y, w, FieldEntry.item(ItemInit.SALINE_SAND), GLASSWORT.full(), FieldEntry.item(Items.SAND));
                item(ItemInit.WATER_WOODEN_BUCKET, cx + 9, y + 38, 15);
            }
            case RESURRECTION -> {
                earth(x + 6, y + 39, w - 12, 0xffb78954);
                tub(x + w / 6 + 1, y + 33, WATER);
                sample(RESURRECTION.full(), cx, y + 40, 35);
                sample(BUCKTHORN.full(), x + w * 5 / 6, y + 40, 30);
                arrow(x + w / 3, y + 20, BLUE, 1);
                arrow(x + w * 2 / 3, y + 20, TEAL, -1);
            }
            case PENCIL -> trio(x, y, w, FieldEntry.item(ItemInit.PENCIL_PLANT_PLANKS), FieldEntry.item(ItemInit.WOODEN_BARREL),
                    FieldEntry.item(ItemInit.DETOXIFIED_PENCIL_PLANT_PLANKS));
            case JUJUBE -> trio(x, y, w, FieldEntry.item(ItemInit.JUJUBE), JUJUBE.full(), FieldEntry.item(ItemInit.JUJUBE_LEAVES));
            case COPPER -> trio(x, y, w, FieldEntry.item(Items.GRAVEL), COPPER.full(), FieldEntry.item(ItemInit.COPPOISE_IN_BAG));
            case LAUREL -> {
                sample(LAUREL.samples[2], x + w / 6, y + 40, 31);
                for (int i = 0; i < 2; i++) {
                    int cy = y + 15 + i * 23;
                    arrow(x + w / 3, cy, RUST, 1);
                    text(Text.literal(i == 0 ? "20%" : "80%"), cx, cy - 4, 29, INK, true);
                    sample(i == 0 ? LAUREL.full() : FieldEntry.sample("snow_lantern_plant"), x + w * 5 / 6, cy + 11, 22);
                }
            }
            case IRON -> trio(x, y, w, FieldEntry.item(Items.COBBLESTONE), FieldEntry.item(ItemInit.ITEM_POROUS_STONE),
                    FieldEntry.item(ItemInit.ITEM_IRON_COBBLESTONE));
        }
        captions(entry.caption("diagram"), x, y + 54, w);
    }
}
