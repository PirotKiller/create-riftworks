import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.BufferedInputStream;
import java.io.DataInputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.ZipFile;

/**
 * Draws a .blocks file saved by the world test as a small 3D model with the blocks' real textures and a
 * transparent background, seen from the south-east.
 *
 * <p>java -cp gson.jar tools/StructureShots.java OUT.png IN.blocks RADIUS BELOW ABOVE CAVE_CUT PX jars...
 * RADIUS, BELOW and ABOVE say how much around the origin to keep. CAVE_CUT is the height above the
 * origin from which cave rock is left out, or -1. PX is half a block's width in pixels.
 */
public class StructureShots {
    static final List<ZipFile> JARS = new ArrayList<>();
    static boolean[] plant;
    static final Map<String, BufferedImage> TEXTURES = new HashMap<>();

    record Look(BufferedImage top, BufferedImage left, BufferedImage right, boolean cube, boolean water) {}

    public static void main(String[] a) throws Exception {
        int radius = Integer.parseInt(a[2]), below = Integer.parseInt(a[3]), above = Integer.parseInt(a[4]);
        int cut = Integer.parseInt(a[5]), px = Integer.parseInt(a[6]);
        for (int i = 7; i < a.length; i++) JARS.add(new ZipFile(a[i]));
        try (DataInputStream in = new DataInputStream(new BufferedInputStream(new FileInputStream(a[1])))) {
            int w = in.readInt(), h = in.readInt(), l = in.readInt(), ox = in.readInt(), oy = in.readInt(), oz = in.readInt(), n = in.readInt();
            Look[] looks = new Look[n];
            boolean[] rock = new boolean[n];
            boolean[] solid = new boolean[n];
            boolean[] leafy = new boolean[n];
            plant = new boolean[n];
            for (int i = 0; i < n; i++) {
                String state = in.readUTF();
                boolean air = in.readBoolean();
                solid[i] = in.readBoolean();
                if (!air) looks[i] = look(state, solid[i]);
                leafy[i] = state.contains("_leaves") || state.contains("_log") || state.contains("steamcap");
                plant[i] = state.matches(".*(grass|cogbloom|kettle_shroom|steam_reed|cloudbell|thistle|bramble|sapling).*");
                rock[i] = state.contains("boiler_stone") || state.contains("ashen_basalt") || state.contains("pressure_crystal_ore") || state.contains("bedrock");
            }
            int[] blocks = new int[w * h * l];
            for (int i = 0; i < blocks.length; i++) blocks[i] = in.readShort();
            if (oy < 0) { // open country: find the spot with the most trees around it
                int layer = w * l, best = -1, bx = ox, by = 0, bz = oz;
                for (int z = radius; z < l - radius; z += 5) for (int x = radius; x < w - radius; x += 5) {
                    int column = z * w + x, y;
                    if (cut < 0) for (y = h - 1; y > 0 && !(solid[blocks[(y - 1) * layer + column]] && !leafy[blocks[(y - 1) * layer + column]]); ) y--;
                    else for (y = 4; y < h - 6 && !(solid[blocks[(y - 1) * layer + column]] && !leafy[blocks[(y - 1) * layer + column]]
                            && looks[blocks[y * layer + column]] == null && looks[blocks[(y + 4) * layer + column]] == null); ) y++;
                    if (y < 5 || y >= h - 6) continue;
                    int count = 0;
                    for (int j = Math.max(0, y - below); j < Math.min(h, y + above - 6); j++) for (int dz = -radius; dz <= radius; dz++) for (int dx = -radius; dx <= radius; dx++) {
                        int b = blocks[(j * l + z + dz) * w + x + dx];
                        if (leafy[b]) count += 3;
                        else if (j < y && j >= y - 3 && solid[b]) count++; // and with land under them
                    }
                    if (count > best) { best = count; bx = x; by = y; bz = z; }
                }
                ox = bx; oy = by; oz = bz;
            }
            for (int y = 0; y < h; y++) for (int z = 0; z < l; z++) for (int x = 0; x < w; x++) {
                int i = (y * l + z) * w + x;
                double d = Math.hypot(x - ox, z - oz);
                int dy = y - oy;
                boolean gone = d > radius + 0.3 || dy < -below || dy > above || cut >= 0 && dy >= cut && rock[blocks[i]];
                if (gone) blocks[i] = -1;
            }
            tidy(blocks, w, h, l, solid, leafy, looks);
            int size = 2 * radius + 3;
            int width = 2 * size * px, height = size * px + (below + above + 3) * (px * 9 / 8) + 2 * px;
            BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
            int cx = width / 2, cy = height - size * px / 2 - (below + 1) * (px * 9 / 8);
            for (int y = Math.max(0, oy - below); y <= Math.min(h - 1, oy + above); y++) {
                for (int s = 0; s < w + l; s++) for (int x = Math.max(0, s - l + 1); x <= Math.min(w - 1, s); x++) {
                    int z = s - x;
                    int b = blocks[(y * l + z) * w + x];
                    if (b < 0 || looks[b] == null) continue;
                    int sx = cx + ((x - ox) - (z - oz)) * px;
                    int sy = cy + ((x - ox) + (z - oz)) * px / 2 - (y - oy) * (px * 9 / 8);
                    boolean up = covered(blocks, solid, w, h, l, x, y + 1, z), south = covered(blocks, solid, w, h, l, x, y, z + 1), east = covered(blocks, solid, w, h, l, x + 1, y, z);
                    draw(image, looks[b], sx, sy, px, !up, !south, !east, y >= oy - 1 ? 1 : 1 - 0.05 * (oy - 1 - y));
                }
            }
            ImageIO.write(trim(image), "png", new File(a[0]));
        }
    }

    /** Leaves out trees whose trunk was cut away, and plants with nothing under them. */
    static void tidy(int[] blocks, int w, int h, int l, boolean[] solid, boolean[] leafy, Look[] looks) {
        boolean[] rooted = new boolean[blocks.length];
        java.util.ArrayDeque<Integer> queue = new java.util.ArrayDeque<>();
        for (int i = w * l; i < blocks.length; i++) {
            int b = blocks[i], under = blocks[i - w * l];
            if (b >= 0 && leafy[b] && under >= 0 && solid[under] && !leafy[under]) { rooted[i] = true; queue.add(i); }
        }
        while (!queue.isEmpty()) {
            int i = queue.poll(), x = i % w, z = i / w % l, y = i / w / l;
            for (int dy = -1; dy <= 1; dy++) for (int dz = -1; dz <= 1; dz++) for (int dx = -1; dx <= 1; dx++) {
                int nx = x + dx, ny = y + dy, nz = z + dz;
                if (nx < 0 || ny < 0 || nz < 0 || nx >= w || ny >= h || nz >= l) continue;
                int j = (ny * l + nz) * w + nx;
                if (!rooted[j] && blocks[j] >= 0 && leafy[blocks[j]]) { rooted[j] = true; queue.add(j); }
            }
        }
        for (int i = 0; i < blocks.length; i++) {
            int b = blocks[i];
            if (b < 0 || looks[b] == null) continue;
            if (leafy[b] && !rooted[i]) blocks[i] = -1;
            boolean bare = i < w * l || blocks[i - w * l] < 0 || looks[blocks[i - w * l]] == null;
            if (!looks[b].cube && bare && plant[b]) blocks[i] = -1;
        }
    }

    static boolean covered(int[] blocks, boolean[] solid, int w, int h, int l, int x, int y, int z) {
        if (x >= w || y >= h || z >= l) return false;
        int b = blocks[(y * l + z) * w + x];
        return b >= 0 && solid[b];
    }

    /** One block, its top corner nearest the viewer's back at (sx, sy - px / 2). */
    static void draw(BufferedImage image, Look look, int sx, int sy, int px, boolean up, boolean south, boolean east, double light) {
        int tall = px * 9 / 8;
        if (!look.cube) {
            // Plants, ladders, chains: the texture on a card facing the viewer.
            for (int i = 0; i < 2 * px; i++) for (int j = 0; j < px * 7 / 4; j++) {
                put(image, sx - px + i, sy + px / 2 + tall - px / 4 - px * 7 / 4 + j, look.left, (i + 0.5) / (2 * px), (j + 0.5) / (px * 1.75), light, false);
            }
            return;
        }
        for (int i = -px; i < px; i++) {
            double across = (i + 0.5) / px;
            if (up) for (int j = -px / 2; j < px / 2; j++) {
                double down = (j + 0.5) / (px / 2.0);
                double u = (across + down + 1) / 2, v = (down - across + 1) / 2;
                if (u >= 0 && u < 1 && v >= 0 && v < 1) put(image, sx + i, sy + j, look.top, u, v, light, look.water);
            }
            // The two side faces hang from the lower edges of the top.
            int edge = sy + (int) Math.round(px / 2.0 * (1 - Math.abs(across)));
            boolean left = i < 0;
            if (left ? !south : !east) continue;
            for (int j = 0; j < tall; j++) {
                double u = left ? across + 1 : across;
                put(image, sx + i, edge + j, left ? look.left : look.right, u, (j + 0.5) / tall, light * (left ? 0.8 : 0.62), look.water);
            }
        }
    }

    static void put(BufferedImage image, int x, int y, BufferedImage tex, double u, double v, double light, boolean water) {
        if (x < 0 || y < 0 || x >= image.getWidth() || y >= image.getHeight()) return;
        int c = tex.getRGB(Math.min(15, (int) (u * 16)) * tex.getWidth() / 16, Math.min(15, (int) (v * 16)) * tex.getWidth() / 16);
        if ((c >>> 24) < 40) return;
        int r = (int) Math.min(255, (c >> 16 & 255) * light), g = (int) Math.min(255, (c >> 8 & 255) * light), b = (int) Math.min(255, (c & 255) * light);
        if (water) {
            double grey = (r + g + b) / 3.0 / 255;
            r = (int) (70 * grey + 30); g = (int) (140 * grey + 60); b = (int) (150 * grey + 105);
        }
        image.setRGB(x, y, 0xFF000000 | r << 16 | g << 8 | b);
    }

    static BufferedImage trim(BufferedImage image) {
        int x0 = image.getWidth(), y0 = image.getHeight(), x1 = 0, y1 = 0;
        for (int y = 0; y < image.getHeight(); y++) for (int x = 0; x < image.getWidth(); x++) if (image.getRGB(x, y) != 0) {
            x0 = Math.min(x0, x); x1 = Math.max(x1, x); y0 = Math.min(y0, y); y1 = Math.max(y1, y);
        }
        BufferedImage out = new BufferedImage(x1 - x0 + 1, y1 - y0 + 1, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < out.getHeight(); y++) for (int x = 0; x < out.getWidth(); x++) out.setRGB(x, y, image.getRGB(x + x0, y + y0));
        return out;
    }

    // ---- finding a block's textures

    static InputStream open(String path) throws IOException {
        for (ZipFile jar : JARS) if (jar.getEntry(path) != null) return jar.getInputStream(jar.getEntry(path));
        return null;
    }

    static JsonObject json(String path) throws IOException {
        InputStream in = open(path);
        return in == null ? null : JsonParser.parseReader(new InputStreamReader(in, "UTF-8")).getAsJsonObject();
    }

    static String[] split(String id) {
        return id.contains(":") ? id.split(":", 2) : new String[]{"minecraft", id};
    }

    static Look look(String state, boolean solid) throws IOException {
        String name = state.replaceAll("\\[.*", "");
        List<String> properties = state.contains("[") ? Arrays.asList(state.replaceAll(".*\\[|]", "").split(",")) : List.of();
        if (name.equals("minecraft:water")) {
            BufferedImage still = texture("minecraft:block/water_still");
            return new Look(still, still, still, true, true);
        }
        if (name.equals("minecraft:chest")) {
            BufferedImage wood = texture("minecraft:block/barrel_side");
            return new Look(texture("minecraft:block/barrel_top"), wood, wood, true, false);
        }
        String[] id = split(name);
        JsonObject file = json("assets/" + id[0] + "/blockstates/" + id[1] + ".json");
        JsonElement model = null;
        if (file != null && file.has("variants")) {
            for (var variant : file.getAsJsonObject("variants").entrySet()) {
                boolean fits = variant.getKey().isEmpty() || properties.containsAll(Arrays.asList(variant.getKey().split(",")));
                if (model == null || fits) model = variant.getValue();
                if (fits) break;
            }
        } else if (file != null && file.has("multipart")) {
            model = file.getAsJsonArray("multipart").get(0).getAsJsonObject().get("apply");
        }
        if (model != null && model.isJsonArray()) model = model.getAsJsonArray().get(0);
        Map<String, String> textures = new HashMap<>();
        for (String next = model == null ? null : model.getAsJsonObject().get("model").getAsString(); next != null; ) {
            String[] m = split(next);
            JsonObject parent = json("assets/" + m[0] + "/models/" + m[1] + ".json");
            if (parent == null) break;
            if (parent.has("textures")) for (var t : parent.getAsJsonObject("textures").entrySet()) {
                if (t.getValue().isJsonPrimitive()) textures.putIfAbsent(t.getKey(), t.getValue().getAsString());
            }
            next = parent.has("parent") ? parent.get("parent").getAsString() : null;
        }
        BufferedImage side = pick(textures, "side", "all", "south", "north", "cross", "texture", "0", "1", "particle", "end");
        BufferedImage top = pick(textures, "up", "top", "end", "all", "side", "0", "particle", "cross", "texture");
        BufferedImage front = textures.containsKey("front") ? pick(textures, "front") : side;
        boolean cube = solid || name.matches(".*(casing|stairs|slab|glass|ice|grate|hay_block|core)$");
        return new Look(top, front, side, cube, false);
    }

    static BufferedImage pick(Map<String, String> textures, String... keys) throws IOException {
        for (String key : keys) {
            String value = textures.get(key);
            for (int i = 0; value != null && value.startsWith("#") && i < 8; i++) value = textures.get(value.substring(1));
            if (value != null && !value.startsWith("#")) return texture(value);
        }
        return texture("minecraft:block/stone");
    }

    static BufferedImage texture(String id) throws IOException {
        BufferedImage image = TEXTURES.get(id);
        if (image != null) return image;
        String[] t = split(id);
        InputStream in = open("assets/" + t[0] + "/textures/" + t[1] + ".png");
        if (in == null) {
            System.out.println("no texture " + id);
            return texture("minecraft:block/stone");
        }
        image = ImageIO.read(in);
        TEXTURES.put(id, image);
        return image;
    }
}
