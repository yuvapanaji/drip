// Draws the Play Store graphics for Drip (no downloads, plain Java 17).
// Run from the Drip folder:  %USERPROFILE%\Android\jdk17\bin\java store\art\StoreArt.java
// The icon is read from the app's own launcher icon files (res/drawable/ic_launcher_*.xml),
// so the Play icon and the phone icon always match. Optional: --preview <file.png> draws masked previews.
import java.awt.*;
import java.awt.font.TextLayout;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.ArrayList;
import java.util.List;
import javax.imageio.ImageIO;
import javax.xml.parsers.DocumentBuilderFactory;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;

public class StoreArt {
    static final File RES = new File("app/src/main/res/drawable");
    static final Color VIOLET_A = new Color(0x4B3CF0);
    static final Color VIOLET_B = new Color(0xA43FE6);

    public static void main(String[] args) throws Exception {
        List<Op> bg = load(new File(RES, "ic_launcher_background.xml"));
        List<Op> fg = load(new File(RES, "ic_launcher_foreground.xml"));
        if (args.length == 2 && args[0].equals("--preview")) {
            preview(new File(args[1]), bg, fg, load(new File(RES, "ic_launcher_monochrome.xml")));
            System.out.println("Wrote " + args[1]);
            return;
        }
        File out = new File("store/art");
        out.mkdirs();
        Font fredoka = Font.createFont(Font.TRUETYPE_FONT, new File("app/src/main/res/font/fredoka.ttf"));
        icon(new File(out, "icon-512.png"), bg, fg);
        feature(new File(out, "feature-graphic.png"), fredoka, fg);
        System.out.println("Wrote store/art/icon-512.png and store/art/feature-graphic.png");
    }

    // ---------- A tiny Android vector-drawable renderer (absolute M L C Q Z paths, solid or linear-gradient fills, strokes).

    record Op(Shape shape, Paint fill, float fillAlpha, Color stroke, float strokeWidth, float strokeAlpha) {}

    static List<Op> load(File xml) throws Exception {
        Element root = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(xml).getDocumentElement();
        List<Op> ops = new ArrayList<>();
        NodeList paths = root.getElementsByTagName("path");
        for (int i = 0; i < paths.getLength(); i++) {
            Element p = (Element) paths.item(i);
            Path2D shape = parsePath(attr(p, "pathData"));
            if ("evenOdd".equals(attr(p, "fillType"))) shape.setWindingRule(Path2D.WIND_EVEN_ODD);
            Paint fill = color(attr(p, "fillColor"));
            Element grad = gradientOf(p);
            if (grad != null) fill = gradient(grad);
            ops.add(new Op(shape, fill, num(attr(p, "fillAlpha"), 1f), color(attr(p, "strokeColor")),
                num(attr(p, "strokeWidth"), 0f), num(attr(p, "strokeAlpha"), 1f)));
        }
        return ops;
    }

    static String attr(Element e, String name) {
        String v = e.getAttribute("android:" + name);
        return v.isEmpty() ? null : v;
    }

    static float num(String s, float d) { return s == null ? d : Float.parseFloat(s); }

    static Color color(String s) {
        if (s == null) return null;
        long v = Long.parseLong(s.substring(1), 16);
        if (s.length() == 7) v |= 0xFF000000L;
        return new Color((int) v, true);
    }

    static Element gradientOf(Element path) {
        NodeList kids = path.getChildNodes();
        for (int i = 0; i < kids.getLength(); i++) {
            Node n = kids.item(i);
            if (n instanceof Element a && "aapt:attr".equals(a.getTagName())) {
                NodeList g = a.getElementsByTagName("gradient");
                if (g.getLength() > 0) return (Element) g.item(0);
            }
        }
        return null;
    }

    static Paint gradient(Element g) {
        NodeList items = g.getElementsByTagName("item");
        float[] fr = new float[items.getLength()];
        Color[] cs = new Color[items.getLength()];
        for (int i = 0; i < fr.length; i++) {
            Element it = (Element) items.item(i);
            fr[i] = num(attr(it, "offset"), 0f);
            cs[i] = color(attr(it, "color"));
        }
        return new LinearGradientPaint(num(attr(g, "startX"), 0), num(attr(g, "startY"), 0),
            num(attr(g, "endX"), 0), num(attr(g, "endY"), 0), fr, cs);
    }

    static Path2D parsePath(String d) {
        Path2D p = new Path2D.Double();
        String[] t = d.replace(",", " ").replaceAll("([MLCQZmlcqz])", " $1 ").trim().split("\\s+");
        int i = 0;
        char cmd = 'M';
        while (i < t.length) {
            if (Character.isLetter(t[i].charAt(0))) cmd = t[i++].charAt(0);
            switch (cmd) {
                case 'M' -> { p.moveTo(d(t[i]), d(t[i + 1])); i += 2; cmd = 'L'; }
                case 'L' -> { p.lineTo(d(t[i]), d(t[i + 1])); i += 2; }
                case 'Q' -> { p.quadTo(d(t[i]), d(t[i + 1]), d(t[i + 2]), d(t[i + 3])); i += 4; }
                case 'C' -> { p.curveTo(d(t[i]), d(t[i + 1]), d(t[i + 2]), d(t[i + 3]), d(t[i + 4]), d(t[i + 5])); i += 6; }
                case 'Z', 'z' -> p.closePath();
                default -> throw new IllegalArgumentException("Unsupported path command " + cmd + " (use absolute M L C Q Z)");
            }
        }
        return p;
    }

    static double d(String s) { return Double.parseDouble(s); }

    static void draw(Graphics2D g, List<Op> ops) {
        for (Op op : ops) {
            if (op.fill() != null && (!(op.fill() instanceof Color c) || c.getAlpha() > 0)) {
                g.setComposite(AlphaComposite.SrcOver.derive(op.fillAlpha()));
                g.setPaint(op.fill());
                g.fill(op.shape());
            }
            if (op.stroke() != null && op.strokeWidth() > 0) {
                g.setComposite(AlphaComposite.SrcOver.derive(op.strokeAlpha()));
                g.setPaint(op.stroke());
                g.setStroke(new BasicStroke(op.strokeWidth(), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g.draw(op.shape());
            }
        }
        g.setComposite(AlphaComposite.SrcOver);
    }

    static Graphics2D smooth(BufferedImage img) {
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        return g;
    }

    // ---------- Play Store icon: the 72-unit visible part of the 108-unit adaptive icon, full-bleed (Play rounds the corners).

    static void icon(File f, List<Op> bg, List<Op> fg) throws Exception {
        BufferedImage img = new BufferedImage(512, 512, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = smooth(img);
        g.scale(512.0 / 72.0, 512.0 / 72.0);
        g.translate(-18, -18);
        draw(g, bg);
        draw(g, fg);
        g.dispose();
        ImageIO.write(img, "png", f);
    }

    // ---------- Feature graphic 1024x500.

    static void feature(File f, Font fredoka, List<Op> fg) throws Exception {
        int w = 1024, h = 500;
        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = smooth(img);
        g.setPaint(new GradientPaint(0, 0, VIOLET_A, w, h, VIOLET_B));
        g.fillRect(0, 0, w, h);
        g.setColor(new Color(255, 255, 255, 22));
        g.fill(new Ellipse2D.Double(560, 10, 470, 470));
        g.setColor(new Color(255, 255, 255, 12));
        g.fill(new Ellipse2D.Double(-120, 300, 360, 360));

        // Paint blobs drifting around.
        Color[] blobs = {new Color(0xFF3B30), new Color(0xFFE600), new Color(0x2A6FD6), Color.WHITE, new Color(0x2EC4A6)};
        int[][] pos = {{548, 92, 24}, {972, 300, 30}, {600, 420, 18}, {960, 78, 14}, {470, 440, 12}};
        for (int i = 0; i < blobs.length; i++) {
            int[] p = pos[i];
            g.setColor(blobs[i]);
            g.fill(new Ellipse2D.Double(p[0] - p[2], p[1] - p[2], p[2] * 2, p[2] * 2));
            g.setColor(new Color(255, 255, 255, 150));
            g.fill(new Ellipse2D.Double(p[0] - p[2] * 0.55, p[1] - p[2] * 0.6, p[2] * 0.45, p[2] * 0.3));
        }

        // Dot, big, on the right (same art as the launcher icon).
        Graphics2D d = (Graphics2D) g.create();
        double s = 6.0;
        d.translate(790 - 54 * s, 250 - 54 * s);
        d.scale(s, s);
        draw(d, fg);
        d.dispose();

        // Title and tagline (Fredoka is a variable font; a matching outline thickens it to bold).
        text(g, fredoka.deriveFont(176f), "Drip", 64, 244, Color.WHITE, 15f);
        text(g, fredoka.deriveFont(46f), "Mix paint. Make it vanish.", 70, 348, Color.WHITE, 3.4f);
        text(g, fredoka.deriveFont(30f), "A cheerful daily color puzzle", 72, 400, new Color(255, 255, 255, 225), 1.6f);
        g.dispose();
        ImageIO.write(img, "png", f);
    }

    static void text(Graphics2D g, Font font, String s, float x, float y, Color c, float weight) {
        Shape outline = new TextLayout(s, font, g.getFontRenderContext()).getOutline(AffineTransform.getTranslateInstance(x, y));
        g.setColor(c);
        g.fill(outline);
        g.setStroke(new BasicStroke(weight, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(outline);
    }

    // ---------- Preview: the launcher icon in circle and rounded-square masks at several sizes, plus the themed icon.

    static void preview(File f, List<Op> bg, List<Op> fg, List<Op> mono) throws Exception {
        int[] sizes = {192, 120, 72, 48};
        BufferedImage img = new BufferedImage(1000, 470, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = smooth(img);
        g.setColor(new Color(0x3A3F4B));
        g.fillRect(0, 0, 500, 470);
        g.setColor(new Color(0xEDE7DD));
        g.fillRect(500, 0, 500, 470);
        for (int half = 0; half < 2; half++) {
            int x = 20 + half * 500;
            for (int row = 0; row < 2; row++) {
                int cx = x;
                for (int sz : sizes) {
                    int y = 20 + row * 230;
                    Shape mask = row == 0 ? new Ellipse2D.Double(cx, y, sz, sz) : new RoundRectangle2D.Double(cx, y, sz, sz, sz * 0.45, sz * 0.45);
                    Graphics2D m = (Graphics2D) g.create();
                    m.clip(mask);
                    m.translate(cx, y);
                    m.scale(sz / 72.0, sz / 72.0);
                    m.translate(-18, -18);
                    if (half == 0 || row == 0) {
                        draw(m, bg);
                        draw(m, fg);
                    } else {
                        m.setColor(new Color(0x1F3B2E));
                        m.fillRect(0, 0, 108, 108);
                        List<Op> tinted = new ArrayList<>();
                        for (Op op : mono) tinted.add(new Op(op.shape(), new Color(0xB8F0C8), 1f, null, 0, 1));
                        draw(m, tinted);
                    }
                    m.dispose();
                    cx += sz + 16;
                }
            }
        }
        g.dispose();
        ImageIO.write(img, "png", f);
    }
}
