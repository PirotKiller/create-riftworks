import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import javax.imageio.ImageIO;

/** Run from the project root with java tools/TextureGen.java. */
public class TextureGen {
    static final Path ROOT = Path.of("src/main/resources/assets/create_riftworks/textures");
    static final int INK = 0x30212a, RECESS = 0x51312d, COPPER = 0x964e32, BRASS = 0xcb803a,
            GOLD = 0xf2b84f, EDGE = 0xffe396, STEEL = 0x596072, SILVER = 0x9fa6a5;
    static final String[] REALMS = {"clockwork", "steam", "sky", "rust"};
    static final int[][] PALETTES = {
        {0x772335, 0xde5523, 0xffac1a, 0xffdf58, 0xfff8b1},
        {0x3b4255, 0x758592, 0xbfc9c7, 0xe4e5da, 0xffffff},
        {0x283b96, 0x0988c8, 0x21d9f5, 0x91ffff, 0xf6ffff},
        {0x173339, 0x31938a, 0x9d352e, 0xee582a, 0xffb055}
    };
    static BufferedImage img;

    static void save(String name) throws IOException {
        Path file = ROOT.resolve(name + ".png");
        Files.createDirectories(file.getParent());
        ImageIO.write(img, "png", file.toFile());
    }

    static void rect(int x, int y, int w, int h, int rgb) {
        for (int j = y; j < y + h; j++)
            for (int i = x; i < x + w; i++) img.setRGB(i, j, 0xff000000 | rgb);
    }

    static void bevel(int x, int y, int w, int h, int light, int mid, int shadow) {
        rect(x, y, w, h, shadow);
        rect(x, y, w - 1, h - 1, light);
        rect(x + 1, y + 1, w - 2, h - 2, mid);
    }

    static void plate(boolean frame) {
        img = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
        bevel(0, 0, 16, 16, BRASS, RECESS, INK);
        bevel(2, 2, 12, 12, INK, COPPER, GOLD);
        bevel(3, 3, 10, 10, EDGE, BRASS, RECESS);
        for (int y = 4; y < 12; y++) {
            for (int x = 4; x < 12; x++) {
                int sheen = (x + y < 13 ? 1 : 0) + ((x * 7 + y * 13) % 5 == 0 ? 1 : 0);
                rect(x, y, 1, 1, BRASS + 0x0d1006 * sheen);
            }
        }
        for (int i = 0; i < 2; i++) {
            for (int j = 0; j < 2; j++) {
                int x = 1 + i * 12, y = 1 + j * 12;
                rect(x, y, 2, 2, INK);
                rect(x, y, 1, 1, EDGE);
                rect(x + 1, y, 1, 1, COPPER);
            }
        }
        for (int p = 4; p <= 10; p += 3) {
            if (frame) {
                for (int e : new int[]{0, 13}) {
                    rect(e, p, 3, 2, COPPER);
                    rect(e, p, 3, 1, GOLD);
                    rect(p, e, 2, 3, COPPER);
                    rect(p, e, 1, 3, GOLD);
                }
            } else {
                rect(p, 1, 2, 1, STEEL);
                rect(p, 14, 2, 1, STEEL);
            }
        }
    }

    static void blocks() throws IOException {
        plate(true);
        bevel(6, 6, 4, 4, COPPER, GOLD, EDGE);
        rect(7, 7, 2, 2, RECESS);
        save("block/rift_frame");

        plate(false);
        bevel(4, 5, 8, 6, RECESS, INK, GOLD);
        rect(5, 6, 6, 1, STEEL);
        rect(5, 8, 6, 1, SILVER);
        rect(6, 11, 4, 1, COPPER);
        save("block/rift_drive_side");

        plate(false);
        for (int y = 2; y < 14; y++) {
            for (int x = 2; x < 14; x++) {
                double r = Math.hypot(x - 7.5, y - 7.5);
                boolean lit = x + y < 15;
                if (r < 5.6) rect(x, y, 1, 1, r > 4.6 ? INK : r > 3.6 ? (lit ? SILVER : STEEL)
                        : r > 2.8 ? (lit ? COPPER : GOLD) : 0x211923);
            }
        }
        save("block/rift_drive_shaft");

        plate(false);
        String[] dial = {"  ####  ", " #wwwr# ", "#wkwrrw#", "#wwwnww#", "#wwnwwk#", "#wkknww#", " #ddww# ", "  ####  "};
        for (int y = 0; y < 8; y++) for (int x = 0; x < 8; x++) {
            int c = "#wrnkd".indexOf(dial[y].charAt(x));
            if (c >= 0) rect(x + 4, y + 3, 1, 1, new int[]{INK, 0xffefbd, 0xea5028, 0xb41d22, STEEL, 0xbcaa86}[c]);
        }
        rect(7, 11, 2, 2, RECESS);
        save("block/rift_drive_top");
    }

    static void cylinder(int id) throws IOException {
        img = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
        int[] colors = PALETTES[id];
        rect(4, 1, 8, 15, INK);
        rect(2, 2, 12, 13, INK);
        rect(5, 0, 6, 2, INK);
        rect(6, 1, 4, 1, GOLD);
        for (int x = 3; x < 13; x++) {
            int shade = new int[]{0, 2, 3, 2, 1, 1, 1, 0, 0, 1}[x - 3];
            int y = x == 3 || x == 12 ? 2 : 3;
            rect(x, y, 1, 12, new int[]{COPPER, BRASS, GOLD, EDGE}[shade]);
            rect(x, y + 1, 1, 1, GOLD);
            rect(x, y + 2, 1, 7, RECESS);
            rect(x, y + 3, 1, 5, colors[shade + 1]);
            rect(x, y + 10, 1, 1, shade >= 2 ? EDGE : GOLD);
        }
        rect(4, 2, 8, 1, EDGE);
        rect(6, 2, 4, 1, RECESS);
        for (int i = 0; i < 4; i++) {
            int y = 6 + ((id + i * 3) % 4);
            rect(4 + i * 2, y, 1, 2, INK);
            rect(4 + i * 2, y + 2, 1, 1, colors[4]);
        }
        save("item/" + REALMS[id] + "_cylinder");
    }

    static void portal(int id) throws IOException {
        int frames = 32;
        img = new BufferedImage(16, 16 * frames, BufferedImage.TYPE_INT_ARGB);
        // Periodic coordinates keep the eddies continuous across block seams.
        double tau = Math.PI * 2;
        for (int frame = 0; frame < frames; frame++) {
            double t = tau * frame / frames;
            for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) {
                double u = tau * (x + 0.5) / 16, v = tau * (y + 0.5) / 16;
                double a = u + 0.53 * Math.sin(v + t + id);
                double b = v + 0.53 * Math.cos(u - t);
                double angle = Math.atan2(Math.sin(a), Math.sin(b));
                double radius = Math.sqrt(2 + Math.cos(a) + Math.cos(b));
                double swirl = Math.sin(radius * (7 + id) + angle * 2 - 2 * t);
                double ripple = Math.cos(2 * a - b + t + Math.sin(b + t));
                double value = 0.5 + 0.32 * swirl + 0.18 * ripple;
                int band = Math.min(4, (int) (value * 5));
                int alpha = 132 + band * 24;
                img.setRGB(x, frame * 16 + y, alpha << 24 | PALETTES[id][band]);
            }
        }
        String name = "block/rift_portal_" + REALMS[id];
        save(name);
        Files.writeString(ROOT.resolve(name + ".png.mcmeta"), """
                {
                  "animation": {
                    "frametime": 2,
                    "interpolate": true
                  }
                }
                """);
    }

    public static void main(String[] args) throws IOException {
        blocks();
        for (int i = 0; i < REALMS.length; i++) {
            cylinder(i);
            portal(i);
        }
    }
}
