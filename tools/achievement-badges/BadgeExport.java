import com.google.webp.libwebp;

import java.awt.AlphaComposite;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HexFormat;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import javax.imageio.ImageIO;
import javax.imageio.ImageWriteParam;
import javax.imageio.IIOImage;
import javax.imageio.stream.MemoryCacheImageOutputStream;

public final class BadgeExport {
    private static final String PRODUCT_DOCS = "docs/product/";
    private static final String REFERENCES =
            PRODUCT_DOCS + "design-references/achievements-mockups/approved/";
    private static final String OUTPUT = PRODUCT_DOCS + "design-references/achievement-badges/";
    private static final String ANDROID = "app/src/main/res/drawable-nodpi/";
    private static final int MASTER_SIZE = 512;
    private static final int ANDROID_SIZE = 384;
    private static final int MEDAL_SPAN = 324;

    record Recipe(String id, String pl, String en, String board, int row, int column,
                  Rectangle crop, int[] foot) {
        String stem() { return "achievement_" + id; }
    }

    record Export(Recipe recipe, BufferedImage original, BufferedImage android, int pngBytes,
                  int webpBytes, int masterBytes, Rectangle androidMedal, Rectangle androidAlpha) {}

    private record Master(BufferedImage image, Rectangle medal) {}

    public static void main(String[] args) throws Exception {
        if (args.length != 2) {
            throw new IllegalArgumentException("Usage: BadgeExport <repository root> <libwebp JNI library>");
        }
        Path root = Path.of(args[0]).toAbsolutePath().normalize();
        System.load(Path.of(args[1]).toAbsolutePath().toString());
        require(libwebp.WebPGetEncoderVersion() != 0, "Encoder not available");
        export(root);
    }

    private static void export(Path root) throws Exception {
        List<Recipe> recipes = readRecipes(root);
        validateIds(root, recipes);
        Path output = root.resolve(OUTPUT);
        Path masters = Files.createDirectories(output.resolve("masters"));
        Path resources = Files.createDirectories(root.resolve(ANDROID));
        MapOfBoards boards = new MapOfBoards(root);
        List<Export> reviews = new ArrayList<>();
        StringBuilder manifest = new StringBuilder(
                "achievement_id\tandroid_file\tsource_board\tsource_row\tsource_col\tsource_crop_xyxy"
                + "\tsource_board_sha256\tsource_and_rights\tmaster_file\tmaster_format\tmaster_dimensions"
                + "\tmaster_bytes\tmaster_sha256\tmaster_alpha_margins_ltrb\tandroid_format\tandroid_dimensions"
                + "\tandroid_bytes\tandroid_sha256\tandroid_png_equivalent_bytes"
                + "\tandroid_alpha_margins_ltrb\tandroid_medal_margins_ltrb\tandroid_safe_margin_min"
                + "\tquality_control\n");
        for (Recipe recipe : recipes) {
            BufferedImage board = boards.get(recipe.board());
            Rectangle crop = recipe.crop();
            require(new Rectangle(board.getWidth(), board.getHeight()).contains(crop), recipe.id() + " crop");
            BufferedImage reference = board.getSubimage(crop.x, crop.y, crop.width, crop.height);
            BadgeMatte.Cutout cutout = new BadgeMatte(reference).isolate(recipe.foot());
            Master master = nativeMaster(cutout);
            BufferedImage android = normalized(master);
            Rectangle masterAlpha = visibleBounds(master.image(), 1);
            Rectangle androidAlpha = visibleBounds(android, 1);
            Rectangle androidMedal = visibleBounds(android, 220);
            validateAlpha(recipe, master.image(), masterAlpha, 5);
            validateAlpha(recipe, android, androidAlpha, 11);
            require(Math.abs(Math.max(androidMedal.width, androidMedal.height) - MEDAL_SPAN) <= 4,
                    recipe.id() + " optical span: " + androidMedal);

            byte[] masterPng = png(master.image());
            byte[] equivalentPng = png(android);
            byte[] rgba = rgba(android);
            byte[] webp = libwebp.WebPEncodeLosslessRGBA(rgba, ANDROID_SIZE, ANDROID_SIZE, ANDROID_SIZE * 4);
            require(webp != null && webp.length > 12
                    && new String(webp, 12, 4, java.nio.charset.StandardCharsets.US_ASCII).equals("VP8L"),
                    recipe.id() + " lossless WebP header");
            int[] width = {0};
            int[] height = {0};
            byte[] decoded = libwebp.WebPDecodeRGBA(webp, webp.length, width, height);
            require(decoded != null && decoded.length == rgba.length, recipe.id() + " WebP decoded byte count");
            clearInvisibleRgb(decoded);
            require(width[0] == ANDROID_SIZE && height[0] == ANDROID_SIZE && Arrays.equals(rgba, decoded),
                    recipe.id() + " exact WebP RGBA round trip");

            String masterPath = "masters/" + recipe.stem() + ".png";
            String androidName = recipe.stem() + ".webp";
            Files.write(masters.resolve(recipe.stem() + ".png"), masterPng);
            Files.write(resources.resolve(androidName), webp);
            manifest.append(String.join("\t", recipe.id(), androidName, recipe.board(),
                    number(recipe.row()), number(recipe.column()), xyxy(crop), boards.digest(recipe.board()),
                    "Plansza Jivana zatwierdzona w JIV-120; źródło dostarczone przez właściciela, brak odrębnej licencji w pakiecie",
                    masterPath, "PNG RGBA8", MASTER_SIZE + "x" + MASTER_SIZE, number(masterPng.length),
                    sha256(masterPng), margins(masterAlpha, MASTER_SIZE),
                    "lossless WebP VP8L RGBA8", ANDROID_SIZE + "x" + ANDROID_SIZE, number(webp.length),
                    sha256(webp), number(equivalentPng.length), margins(androidAlpha, ANDROID_SIZE),
                    margins(androidMedal, ANDROID_SIZE), number(minMargin(androidAlpha, ANDROID_SIZE)),
                    "PASS: alfa i pole bezpieczne; RGBA WebP = PNG po zerowaniu RGB przy A=0; kontrola wizualna w galerii; akceptacja właściciela oczekuje"))
                    .append('\n');
            reviews.add(new Export(recipe, reference, android, equivalentPng.length, webp.length,
                    masterPng.length, androidMedal, androidAlpha));
        }
        Files.writeString(output.resolve("manifest.tsv"), manifest);
        BadgeReview.write(output, reviews);
        System.out.printf("PASS: %d assets, source PNG %,d bytes, Android WebP %,d bytes, equivalent PNG %,d bytes%n",
                reviews.size(), reviews.stream().mapToLong(Export::masterBytes).sum(),
                reviews.stream().mapToLong(Export::webpBytes).sum(),
                reviews.stream().mapToLong(Export::pngBytes).sum());
    }

    private static List<Recipe> readRecipes(Path root) throws IOException {
        List<Recipe> recipes = new ArrayList<>();
        for (String line : Files.readAllLines(root.resolve("tools/achievement-badges/recipes.tsv")).stream().skip(1).toList()) {
            if (line.isBlank()) {
                continue;
            }
            String[] fields = line.split("\t");
            int[] c = integers(fields[6]);
            int[] foot = integers(fields[7]);
            require(c.length == 4 && foot.length == 13, fields[0] + " recipe");
            recipes.add(new Recipe(fields[0], fields[1], fields[2], fields[3], Integer.parseInt(fields[4]),
                    Integer.parseInt(fields[5]), new Rectangle(c[0], c[1], c[2] - c[0], c[3] - c[1]), foot));
        }
        return recipes;
    }

    private static void validateIds(Path root, List<Recipe> recipes) throws IOException {
        String spec = Files.readString(root.resolve(PRODUCT_DOCS + "ACHIEVEMENTS_SPEC.md"));
        Set<String> approved = Pattern.compile("^\\| `([a-z0-9_]+)` ·", Pattern.MULTILINE)
                .matcher(spec).results().map(row -> row.group(1)).collect(Collectors.toSet());
        Set<String> exportIds = recipes.stream().map(Recipe::id).collect(Collectors.toSet());
        require(recipes.size() == 23 && exportIds.size() == 23 && approved.equals(exportIds),
                "Recipe IDs must match the 23 definitions in ACHIEVEMENTS_SPEC.md");
    }

    private static Master nativeMaster(BadgeMatte.Cutout cutout) {
        BufferedImage master = new BufferedImage(MASTER_SIZE, MASTER_SIZE, BufferedImage.TYPE_INT_ARGB);
        Rectangle b = cutout.medal();
        int x = (int) Math.round(MASTER_SIZE / 2.0 - b.getCenterX());
        int y = (int) Math.round(MASTER_SIZE / 2.0 - 8 - b.getCenterY());
        Graphics2D g = master.createGraphics();
        g.setComposite(AlphaComposite.Src);
        g.drawImage(cutout.image(), x, y, null);
        g.dispose();
        Rectangle translated = new Rectangle(b);
        translated.translate(x, y);
        return new Master(master, translated);
    }

    private static BufferedImage normalized(Master master) {
        Rectangle body = master.medal();
        double scale = MEDAL_SPAN / (double) Math.max(body.width, body.height);
        require(scale <= 1.01, "Unexpected upscaling for " + body);
        double x = ANDROID_SIZE / 2.0 - body.getCenterX() * scale;
        double y = ANDROID_SIZE / 2.0 - 6 - body.getCenterY() * scale;
        BufferedImage scaled = new BufferedImage(ANDROID_SIZE, ANDROID_SIZE, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = scaled.createGraphics();
        g.setComposite(AlphaComposite.Src);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        g.translate(x, y);
        g.scale(scale, scale);
        g.drawImage(master.image(), 0, 0, null);
        g.dispose();
        return scaled;
    }

    private static void validateAlpha(Recipe recipe, BufferedImage image, Rectangle visible, int requiredMargin) {
        int n = image.getWidth();
        require(image.getColorModel().hasAlpha() && n == image.getHeight(), recipe.id() + " RGBA square");
        require(minMargin(visible, n) >= requiredMargin, recipe.id() + " safe margin: " + margins(visible, n));
        int opaque = 0;
        int shadow = 0;
        Rectangle body = visibleBounds(image, 220);
        int bodyBottom = body.y + body.height;
        for (int y = 0; y < n; y++) {
            for (int x = 0; x < n; x++) {
                int p = image.getRGB(x, y);
                int a = p >>> 24;
                if (a == 255) {
                    opaque++;
                }
                if (y >= bodyBottom && a > 0 && a < 100) {
                    shadow++;
                }
            }
        }
        require(opaque > n * n / 5 && shadow >= 55, recipe.id() + " opaque body and soft shadow");
    }

    static Rectangle visibleBounds(BufferedImage image, int minAlpha) {
        int left = image.getWidth();
        int top = image.getHeight();
        int right = 0;
        int bottom = 0;
        for (int y = 0; y < image.getHeight(); y++) {
            for (int x = 0; x < image.getWidth(); x++) {
                if ((image.getRGB(x, y) >>> 24) >= minAlpha) {
                    left = Math.min(left, x);
                    right = Math.max(right, x + 1);
                    top = Math.min(top, y);
                    bottom = Math.max(bottom, y + 1);
                }
            }
        }
        return new Rectangle(left, top, right - left, bottom - top);
    }

    private static byte[] rgba(BufferedImage image) {
        int w = image.getWidth();
        int h = image.getHeight();
        byte[] bytes = new byte[w * h * 4];
        int i = 0;
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int pixel = image.getRGB(x, y);
                int a = pixel >>> 24;
                if (a == 0) {
                    pixel = 0;
                }
                bytes[i++] = (byte) (pixel >> 16);
                bytes[i++] = (byte) (pixel >> 8);
                bytes[i++] = (byte) pixel;
                bytes[i++] = (byte) a;
            }
        }
        return bytes;
    }

    private static void clearInvisibleRgb(byte[] pixels) {
        // Lossless WebP may choose arbitrary RGB beneath zero alpha. Those samples are invisible.
        for (int i = 0; i < pixels.length; i += 4) {
            if (pixels[i + 3] == 0) {
                pixels[i] = 0;
                pixels[i + 1] = 0;
                pixels[i + 2] = 0;
            }
        }
    }

    static byte[] png(BufferedImage image) throws IOException {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        var writer = ImageIO.getImageWritersByFormatName("png").next();
        try (var output = new MemoryCacheImageOutputStream(bytes)) {
            writer.setOutput(output);
            ImageWriteParam options = writer.getDefaultWriteParam();
            options.setCompressionMode(ImageWriteParam.MODE_EXPLICIT);
            options.setCompressionQuality(0f);
            writer.write(null, new IIOImage(image, null, null), options);
        } finally {
            writer.dispose();
        }
        return bytes.toByteArray();
    }

    private static String margins(Rectangle b, int n) {
        return b.x + "," + b.y + "," + (n - b.x - b.width) + "," + (n - b.y - b.height);
    }

    static int minMargin(Rectangle b, int n) {
        return Math.min(Math.min(b.x, b.y), Math.min(n - b.x - b.width, n - b.y - b.height));
    }

    private static String xyxy(Rectangle r) {
        return r.x + "," + r.y + "," + (r.x + r.width) + "," + (r.y + r.height);
    }

    private static int[] integers(String s) {
        return Arrays.stream(s.split(",")).mapToInt(Integer::parseInt).toArray();
    }

    private static String number(long value) { return Long.toString(value); }

    private static void require(boolean valid, String message) {
        if (!valid) {
            throw new IllegalStateException(message);
        }
    }

    private static String sha256(byte[] bytes) throws Exception {
        return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
    }

    private static final class MapOfBoards {
        private final Path root;
        private final HashMap<String, BufferedImage> images = new HashMap<>();
        private final HashMap<String, String> hashes = new HashMap<>();

        MapOfBoards(Path root) {
            this.root = root;
        }

        BufferedImage get(String name) throws Exception {
            require(name.matches("0[1-4]-[a-z-]+\\.png"), "Unexpected source board: " + name);
            if (!images.containsKey(name)) {
                Path file = root.resolve(REFERENCES).resolve(name);
                images.put(name, ImageIO.read(file.toFile()));
                hashes.put(name, sha256(Files.readAllBytes(file)));
            }
            return images.get(name);
        }

        String digest(String name) {
            return hashes.get(name);
        }
    }
}
