package markflow.view;

import java.awt.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import javax.swing.Icon;

public final class Icons {
    private Icons() {}

    public static BufferedImage logo(int size) {
        BufferedImage image = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = image.createGraphics();
        smooth(g);
        g.scale(size / 64.0, size / 64.0);
        g.setPaint(new GradientPaint(0, 0, new Color(0x8275FF), 55, 65, new Color(0x4939E3)));
        g.fillRoundRect(0, 0, 64, 64, 19, 19);
        g.setColor(Color.WHITE);
        Path2D page = new Path2D.Double();
        page.moveTo(15, 12);
        page.lineTo(32, 12);
        page.lineTo(43, 23);
        page.lineTo(43, 27);
        page.lineTo(26, 27);
        page.curveTo(20, 27, 19, 36, 25, 37);
        page.lineTo(33, 37);
        page.lineTo(33, 42);
        page.lineTo(15, 42);
        page.quadTo(12, 42, 12, 39);
        page.lineTo(12, 15);
        page.quadTo(12, 12, 15, 12);
        g.fill(page);
        g.setColor(new Color(0xC6BFFF));
        g.fill(new Polygon(new int[]{32, 32, 43}, new int[]{12, 23, 23}, 3));
        g.setColor(Color.WHITE);
        g.fillRoundRect(25, 30, 27, 5, 5, 5);
        g.fillRoundRect(36, 39, 16, 5, 5, 5);
        g.fillRoundRect(22, 48, 30, 5, 5, 5);
        g.dispose();
        return image;
    }

    static void smooth(Graphics2D g) {
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
    }

    enum Glyph {
        CONVERT, HISTORY, SETTINGS, UPLOAD, FOLDER, PLUS, CLOSE, ARROW, COPY, SAVE, SEARCH, BACK, CHECK,
        SHIELD, SPARK, DOCUMENT, SUN, MOON, DOWN, NEXT, PREVIOUS, DELETE, OPEN, STOP, WAVE, VIDEO, PLAY
    }

    static Icon icon(Glyph glyph, int size, Color tint) {
        return new Icon() {
            public int getIconHeight() { return size; }
            public int getIconWidth() { return size; }
            public void paintIcon(Component c, Graphics graphics, int x, int y) {
                Graphics2D g = (Graphics2D) graphics.create();
                smooth(g);
                g.translate(x, y);
                g.scale(size / 24.0, size / 24.0);
                g.setColor(tint == null ? c.getForeground() : tint);
                g.setStroke(new BasicStroke(1.8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                draw(g, glyph);
                g.dispose();
            }
        };
    }

    private static void line(Graphics2D g, int... coords) {
        Path2D shape = new Path2D.Double();
        shape.moveTo(coords[0], coords[1]);
        for (int i = 2; i < coords.length; i += 2) shape.lineTo(coords[i], coords[i + 1]);
        g.draw(shape);
    }

    private static void draw(Graphics2D g, Glyph glyph) {
        switch (glyph) {
            case WAVE -> {
                line(g, 2, 10, 2, 14);
                line(g, 6, 6, 6, 18);
                line(g, 10, 3, 10, 21);
                line(g, 14, 8, 14, 16);
                line(g, 18, 5, 18, 19);
                line(g, 22, 10, 22, 14);
            }
            case VIDEO -> {
                g.drawRoundRect(2, 5, 14, 14, 4, 4);
                line(g, 16, 10, 22, 7, 22, 17, 16, 14);
            }
            case PLAY -> g.fillPolygon(new int[]{6, 20, 6}, new int[]{3, 12, 21}, 3);
            case CONVERT -> {
                line(g, 3, 7, 20, 7, 16, 3);
                line(g, 20, 7, 16, 11);
                line(g, 21, 17, 4, 17, 8, 13);
                line(g, 4, 17, 8, 21);
            }
            case HISTORY -> {
                g.drawArc(3, 3, 18, 18, 160, -310);
                line(g, 2, 3, 2, 9, 8, 9);
                line(g, 12, 7, 12, 12, 16, 14);
            }
            case SETTINGS -> {
                g.drawOval(8, 8, 8, 8);
                Path2D gear = new Path2D.Double();
                for (int i = 0; i < 32; i++) {
                    double angle = Math.PI * (i - 1.5) / 16;
                    double radius = i % 4 < 2 ? 10 : 8;
                    double x = 12 + radius * Math.cos(angle);
                    double y = 12 + radius * Math.sin(angle);
                    if (i == 0) gear.moveTo(x, y);
                    else gear.lineTo(x, y);
                }
                gear.closePath();
                g.draw(gear);
            }
            case UPLOAD -> {
                line(g, 12, 15, 12, 3, 7, 8);
                line(g, 12, 3, 17, 8);
                line(g, 3, 14, 3, 20, 21, 20, 21, 14);
            }
            case FOLDER -> line(g, 2, 19, 2, 5, 9, 5, 12, 8, 22, 8, 22, 19, 2, 19);
            case PLUS -> { line(g, 12, 4, 12, 20); line(g, 4, 12, 20, 12); }
            case CLOSE -> { line(g, 6, 6, 18, 18); line(g, 6, 18, 18, 6); }
            case ARROW -> { line(g, 3, 12, 21, 12); line(g, 14, 5, 21, 12, 14, 19); }
            case BACK -> { line(g, 21, 12, 3, 12); line(g, 10, 5, 3, 12, 10, 19); }
            case COPY -> {
                g.drawRoundRect(8, 8, 13, 13, 4, 4);
                line(g, 4, 16, 3, 16, 3, 3, 16, 3, 16, 4);
            }
            case SAVE -> { line(g, 12, 3, 12, 15, 7, 10); line(g, 12, 15, 17, 10); line(g, 3, 15, 3, 20, 21, 20, 21, 15); }
            case SEARCH -> { g.drawOval(3, 3, 13, 13); line(g, 14, 14, 21, 21); }
            case CHECK -> line(g, 4, 12, 10, 18, 20, 6);
            case SHIELD -> { line(g, 12, 2, 3, 6, 4, 14, 8, 19, 12, 22, 16, 19, 20, 14, 21, 6, 12, 2); line(g, 8, 11, 11, 14, 16, 9); }
            case SPARK -> { line(g, 10, 4, 12, 11, 19, 13, 12, 15, 10, 22, 8, 15, 1, 13, 8, 11, 10, 4); line(g, 19, 2, 19, 8); line(g, 16, 5, 22, 5); }
            case DOCUMENT -> { line(g, 5, 2, 14, 2, 19, 7, 19, 22, 5, 22, 5, 2); line(g, 14, 2, 14, 7, 19, 7); line(g, 9, 12, 15, 12); line(g, 9, 16, 15, 16); }
            case SUN -> {
                g.drawOval(7, 7, 10, 10);
                for (int i = 0; i < 8; i++) {
                    line(g, 12, 2, 12, 4);
                    g.rotate(Math.PI / 4, 12, 12);
                }
            }
            case MOON -> { g.drawArc(3, 3, 18, 18, 100, 250); g.drawArc(10, -3, 18, 18, 182, 88); }
            case DOWN -> line(g, 6, 9, 12, 15, 18, 9);
            case NEXT -> line(g, 9, 6, 15, 12, 9, 18);
            case PREVIOUS -> line(g, 15, 6, 9, 12, 15, 18);
            case DELETE -> { line(g, 3, 6, 21, 6); line(g, 9, 6, 9, 3, 15, 3, 15, 6); line(g, 5, 6, 7, 21, 17, 21, 19, 6); }
            case OPEN -> { line(g, 12, 4, 20, 4, 20, 12); line(g, 20, 4, 10, 14); line(g, 8, 5, 4, 5, 4, 20, 19, 20, 19, 16); }
            case STOP -> g.fillRoundRect(5, 5, 14, 14, 4, 4);
        }
    }
}
