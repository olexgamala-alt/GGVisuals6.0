import java.awt.*;
import java.awt.font.*;
import java.awt.image.BufferedImage;
import java.io.*;
import java.nio.charset.StandardCharsets;
import javax.imageio.ImageIO;

/** java tools/AtlasGen.java Inter-Regular.otf Inter-SemiBold.otf outDir */
public class AtlasGen {
    public static void main(String[] args) throws Exception {
        int size = 40, pad = 6, spread = 5, up = 4, aw = 1024, ah = 1024;
        int cell = (int) Math.ceil(size * 1.25) + pad * 2;
        StringBuilder chars = new StringBuilder();
        for (char c = 32; c < 127; c++) chars.append(c);
        for (char c = 0x410; c <= 0x44F; c++) chars.append(c);
        chars.append("ЁёЄєІіЇїҐґ’•—–…×№«»°✓∞‹›");
        BufferedImage atlas = new BufferedImage(aw, ah, BufferedImage.TYPE_BYTE_GRAY);
        StringBuilder meta = new StringBuilder();
        int x = 0, y = 0;
        for (int bold = 0; bold < 2; bold++) {
            java.awt.Font f = java.awt.Font.createFont(java.awt.Font.TRUETYPE_FONT, new File(args[bold])).deriveFont((float) size * up);
            FontRenderContext frc = new FontRenderContext(null, true, true);
            float ascent = f.getLineMetrics("A", frc).getAscent() / up;
            for (char c : chars.toString().toCharArray()) {
                GlyphVector gv = f.createGlyphVector(frc, new char[]{c});
                float adv = gv.getGlyphMetrics(0).getAdvanceX() / up;
                int w = c == ' ' ? 0 : (int) Math.ceil(adv) + pad * 2, h = c == ' ' ? 0 : cell;
                if (x + w > aw) { x = 0; y += cell; }
                if (y + cell > ah) throw new IllegalStateException("atlas overflow");
                meta.append((int) c).append(' ').append(bold).append(' ').append(x).append(' ').append(y).append(' ')
                    .append(w).append(' ').append(h).append(' ').append(adv).append('\n');
                if (w == 0) continue;
                BufferedImage big = new BufferedImage(w * up, h * up, BufferedImage.TYPE_BYTE_GRAY);
                Graphics2D g = big.createGraphics();
                g.setColor(Color.WHITE);
                g.fill(gv.getOutline(pad * up, (pad + ascent) * up));
                g.dispose();
                boolean[] in = new boolean[w * up * h * up];
                for (int j = 0; j < h * up; j++)
                    for (int i = 0; i < w * up; i++) in[j * w * up + i] = big.getRaster().getSample(i, j, 0) > 127;
                int r = spread * up;
                for (int j = 0; j < h; j++) for (int i = 0; i < w; i++) {
                    int cx = i * up + up / 2, cy = j * up + up / 2;
                    boolean me = in[cy * w * up + cx];
                    double best = r;
                    for (int dy = -r; dy <= r; dy++) for (int dx = -r; dx <= r; dx++) {
                        int qx = cx + dx, qy = cy + dy;
                        boolean other = qx >= 0 && qy >= 0 && qx < w * up && qy < h * up && in[qy * w * up + qx];
                        if (other != me) best = Math.min(best, Math.hypot(dx, dy));
                    }
                    double d = (me ? best : -best) / r;
                    atlas.getRaster().setSample(x + i, y + j, 0, (int) Math.round(Math.max(0, Math.min(1, 0.5 + d / 2)) * 255));
                }
                x += w;
            }
        }
        ImageIO.write(atlas, "png", new File(args[2], "font.png"));
        try (Writer out = new OutputStreamWriter(new FileOutputStream(new File(args[2], "font.txt")), StandardCharsets.UTF_8)) {
            out.write(meta.toString());
        }
    }
}
