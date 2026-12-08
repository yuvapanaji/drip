// Draws the Play Store graphics for Drip (no downloads, plain Java 17).
// Run from the Drip folder:  %USERPROFILE%\Android\jdk17\bin\java store\art\StoreArt.java
import java.awt.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;

public class StoreArt {
    static final Color PAPER = new Color(0xF6F1E7);
    static final Color INK = new Color(0x15161C);

    public static void main(String[] args) throws Exception {
        File out = new File("store/art");
        out.mkdirs();
        Font fredoka = Font.createFont(Font.TRUETYPE_FONT, new File("app/src/main/res/font/fredoka.ttf"));
        icon(new File(out, "icon-512.png"));
        feature(new File(out, "feature-graphic.png"), fredoka);
        System.out.println("Wrote store/art/icon-512.png and store/art/feature-graphic.png");
    }

    static Graphics2D smooth(BufferedImage img) {
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        return g;
    }

    /** The launcher drop with its color swirl, in the 108-unit space of the adaptive icon. */
    static void drawDrop(Graphics2D g) {
        Path2D drop = new Path2D.Double();
        drop.moveTo(54, 24);
        drop.curveTo(54, 24, 34, 45, 34, 62);
        drop.append(new Arc2D.Double(34, 42, 40, 40, 180, 180, Arc2D.OPEN), true);
        drop.curveTo(74, 45, 54, 24, 54, 24);
        drop.closePath();
        g.setPaint(new GradientPaint(40, 30, new Color(0x3FA9F5), 70, 82, new Color(0x2A4FD6)));
        g.fill(drop);

        g.setStroke(new BasicStroke(5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.setColor(new Color(0xFFC83D));
        Path2D s1 = new Path2D.Double();
        s1.moveTo(42, 60);
        s1.curveTo(45, 50, 58, 52, 56, 61);
        s1.curveTo(54, 70, 66, 73, 68, 63);
        g.draw(s1);
        g.setStroke(new BasicStroke(4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.setColor(new Color(0xF2557A));
        Path2D s2 = new Path2D.Double();
        s2.moveTo(45, 72);
        s2.curveTo(51, 78, 60, 77, 64, 71);
        g.draw(s2);
        g.setColor(new Color(255, 255, 255, 110));
        g.fill(new Ellipse2D.Double(42, 44, 5, 8));
    }

    static void icon(File f) throws Exception {
        BufferedImage img = new BufferedImage(512, 512, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = smooth(img);
        g.setColor(PAPER);
        g.fillRect(0, 0, 512, 512);
        // Scale the 108-unit icon so the drop fills the square nicely, centered on the drop.
        double s = 512.0 / 70.0;
        g.translate(256 - 54 * s, 256 - 53 * s);
        g.scale(s, s);
        drawDrop(g);
        g.dispose();
        ImageIO.write(img, "png", f);
    }

    static void feature(File f, Font fredoka) throws Exception {
        int w = 1024, h = 500;
        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = smooth(img);
        Color target = new Color(0x73B5A3); // a soft teal straight from the game's paint mixer
        g.setColor(target);
        g.fillRect(0, 0, w, h);

        // Floating paint blobs.
        Color[] blobs = {new Color(0xFF3B30), new Color(0xFFE600), new Color(0x2A5F99), Color.WHITE};
        int[][] pos = {{612, 92, 46}, {930, 120, 34}, {880, 400, 40}, {640, 410, 28}};
        for (int i = 0; i < blobs.length; i++) {
            int[] p = pos[i];
            g.setColor(new Color(0, 0, 0, 35));
            g.fill(new Ellipse2D.Double(p[0] - p[2] * 0.8, p[1] + p[2] * 0.85, p[2] * 1.6, p[2] * 0.35));
            g.setColor(blobs[i]);
            g.fill(new Ellipse2D.Double(p[0] - p[2], p[1] - p[2], p[2] * 2, p[2] * 2));
            g.setColor(new Color(255, 255, 255, 140));
            g.fill(new Ellipse2D.Double(p[0] - p[2] * 0.55, p[1] - p[2] * 0.6, p[2] * 0.45, p[2] * 0.3));
        }

        // The "vanishing" glass: liquid exactly the background color, only a faint outline.
        double gx = 770, gy = 150, gw = 170, gh = 230;
        Path2D glass = new Path2D.Double();
        glass.moveTo(gx - gw / 2, gy);
        glass.lineTo(gx - gw * 0.41, gy + gh - 34);
        glass.quadTo(gx - gw * 0.41, gy + gh, gx - gw * 0.41 + 34, gy + gh);
        glass.lineTo(gx + gw * 0.41 - 34, gy + gh);
        glass.quadTo(gx + gw * 0.41, gy + gh, gx + gw * 0.41, gy + gh - 34);
        glass.lineTo(gx + gw / 2, gy);
        g.setColor(new Color(21, 22, 28, 70));
        g.setStroke(new BasicStroke(3f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(glass);
        g.draw(new Ellipse2D.Double(gx - gw / 2, gy - 9, gw, 18));
        g.setColor(new Color(255, 255, 255, 90));
        g.draw(new Line2D.Double(gx - gw * 0.36, gy + 30, gx - gw * 0.31, gy + 120));

        // Title and tagline.
        g.setColor(INK);
        g.setFont(fredoka.deriveFont(Font.BOLD, 150f));
        g.drawString("Drip", 70, 260);
        g.setFont(fredoka.deriveFont(Font.PLAIN, 40f));
        g.drawString("Mix paint. Make it vanish.", 76, 330);
        g.setFont(fredoka.deriveFont(Font.PLAIN, 26f));
        g.setColor(new Color(21, 22, 28, 190));
        g.drawString("A calm daily color puzzle", 78, 378);
        g.dispose();
        ImageIO.write(img, "png", f);
    }
}
