package net.thenotfish.alkimicraft.client.gui;

import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.OrderedText;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

import java.text.BreakIterator;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import static net.thenotfish.alkimicraft.client.gui.FieldEntry.*;
import static net.thenotfish.alkimicraft.client.gui.FieldIllustrations.*;

abstract class FieldBookScreen extends Screen {
    private static final int HEIGHT = 234;
    private static final Identifier VOLUME = art("volume");
    static final int GOLD = 0xffe2bb70;
    private int x, bookWidth;
    int y, left, right, span;

    FieldBookScreen(Text title) { super(title); }

    @Override protected void init() {
        bookWidth = Math.min(width - 4, 400) & ~1;
        x = (width - bookWidth) / 2;
        y = (height - HEIGHT) / 2;
        left = x + 13;
        right = x + bookWidth / 2 + 11;
        span = bookWidth / 2 - 24;
        button(right + span - 15, 3, 15, 21, label("close"), this::close, (a, b) -> {
            var g = b.graphics;
            int l = b.getX();
            g.fill(l, y + 3, l + 15, y + 20, b.isSelected() ? RUST : 0xffa34a30);
            for (int i = 0; i < 5; i++) {
                g.fill(l, y + 20 + i, l + 6 - i, y + 21 + i, 0xffa34a30);
                g.fill(l + 9 + i, y + 20 + i, l + 15, y + 21 + i, 0xffa34a30);
            }
            a.text(Text.literal("×"), l + 7, y + 9, 13, PAPER, true);
        });
    }

    @Override public void renderBackground(DrawContext g, int mx, int my, float delta) {
        super.renderBackground(g, mx, my, delta);
        g.fill(x + 4, y + 6, x + bookWidth - 2, y + HEIGHT + 2, 0x77402319);
        g.drawTexture(VOLUME, x, y, bookWidth, HEIGHT, 0, 0, 400, HEIGHT, 400, HEIGHT);
    }

    static List<OrderedText> wrapParagraph(TextRenderer font, Text text, int width) {
        String value = text.getString();
        if (value.codePoints().noneMatch(c -> Character.UnicodeScript.of(c) == Character.UnicodeScript.HAN))
            return font.wrapLines(text, width);

        // Keep closing punctuation with the preceding character. Lay out once per page.
        var breaks = BreakIterator.getLineInstance(Locale.CHINESE);
        breaks.setText(value);
        var lines = new ArrayList<OrderedText>();
        for (int start = 0; start < value.length();) {
            int end = start + font.trimToWidth(value.substring(start), width).length();
            if (end < value.length()) {
                // Leave a few characters for the final line instead of a single orphan.
                if (end - start >= 4) end = Math.min(end, value.length() - 4);
                end = breaks.preceding(end + 1);
                if (end <= start) return font.wrapLines(text, width);
            }
            lines.add(Text.literal(value.substring(start, end)).asOrderedText());
            start = end;
        }
        return lines;
    }

    InkButton button(int l, int t, int w, int h, Text caption, Runnable action, Painter painter) {
        return addDrawableChild(new InkButton(l, y + t, w, h, caption, action, painter));
    }

    @FunctionalInterface
    interface Painter {
        void draw(FieldIllustrations art, InkButton button);
    }

    final class InkButton extends ButtonWidget {
        private final Painter painter;
        DrawContext graphics;

        InkButton(int l, int t, int w, int h, Text caption, Runnable action, Painter painter) {
            super(l, t, w, h, caption, button -> action.run(), DEFAULT_NARRATION_SUPPLIER);
            this.painter = painter;
        }

        @Override protected void renderWidget(DrawContext g, int mx, int my, float delta) {
            graphics = g;
            painter.draw(new FieldIllustrations(g, textRenderer), this);
            graphics = null;
        }

        void center(FieldIllustrations a, Text text, int color) {
            a.text(text, getX() + getWidth() / 2, getY() + (getHeight() - 9) / 2, getWidth() - 6, color, true);
        }

        void highlight() {
            graphics.fill(getX() + 1, getY(), getRight() - 1, getBottom(), isSelected() ? 0x58528e75 : 0x30407869);
        }

        void solid(int color) {
            int l = getX(), r = getRight(), t = getY(), b = getBottom();
            graphics.fill(l + 1, t + 2, r - 1, b + 1, 0xff825f3d);
            graphics.fill(l, t + 1, r, b - 1, active ? color : 0xff928570);
            graphics.fill(l + 1, t, r - 1, b, active ? color : 0xff928570);
            graphics.fill(l + 1, t + 1, r - 1, t + 2, 0x46fff4d8);
            if (isSelected() && active) graphics.drawBorder(l + 1, t + 1, getWidth() - 2, getHeight() - 2, GOLD);
        }
    }
}
