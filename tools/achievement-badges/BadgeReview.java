import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

final class BadgeReview {
    private static final Color CREAM = new Color(0xfff8ef);
    private static final Color LAVENDER = new Color(0xe9dbf8);
    private static final Color DARK = new Color(0x30243a);
    private static final Color LIGHT = new Color(0xfff8ef);
    private static final int[] SIZES = {48, 56, 88, 96};

    static void write(Path output, List<BadgeExport.Export> badges) throws IOException {
        writeSizes(output.resolve("sizes-cream.png"), badges, CREAM, DARK, "Kremowe · #FFF8EF");
        writeSizes(output.resolve("sizes-lavender.png"), badges, LAVENDER, DARK, "Lawendowe · #E9DBF8");
        writeSizes(output.resolve("sizes-dark.png"), badges, DARK, LIGHT, "Ciemne · #30243A");
        List<String> boards = badges.stream().map(b -> b.recipe().board()).distinct().sorted().toList();
        for (String board : boards) {
            List<BadgeExport.Export> fromBoard = badges.stream()
                    .filter(badge -> badge.recipe().board().equals(board))
                    .sorted(Comparator.comparingInt((BadgeExport.Export b) -> b.recipe().row())
                            .thenComparingInt(b -> b.recipe().column()))
                    .toList();
            writeComparison(output.resolve("compare-" + board.substring(0, 2) + ".png"), fromBoard);
        }

        long png = badges.stream().mapToLong(BadgeExport.Export::pngBytes).sum();
        long webp = badges.stream().mapToLong(BadgeExport.Export::webpBytes).sum();
        long masters = badges.stream().mapToLong(BadgeExport.Export::masterBytes).sum();
        long minMargin = badges.stream().mapToLong(b -> BadgeExport.minMargin(b.androidAlpha(), 384)).min().orElseThrow();
        int lib = com.google.webp.libwebp.WebPGetEncoderVersion();
        Files.writeString(output.resolve("format-comparison.md"), """
                # Porównanie formatów · JIV-121

                | Zestaw 23 plików | Bajty |
                | --- | ---: |
                | PNG RGBA 512 × 512 (master) | %d |
                | PNG RGBA 384 × 384 (porównanie) | %d |
                | Lossless WebP RGBA 384 × 384 (Android) | %d |
                | Oszczędność WebP przy tej samej rozdzielczości | %d (%.1f%%) |

                Każdy WebP ma bitstream VP8L. libwebp %d.%d.%d z Android Studio po dekodowaniu
                odtwarza wszystkie 23 bufory RGBA z identyczną alfą i kolorem każdego widocznego piksela.
                Porównanie zeruje niewidoczne kanały RGB przy A=0.
                Oba formaty porównawcze korzystają z tego samego bufora 384 × 384.
                Sumy oznaczają rozmiar samych plików, przed pakowaniem APK.

                Minimalny zmierzony margines całej odznaki z cieniem: %d px w pliku 384 × 384.
                Pole bezpieczne zawiera wszystkie piksele o niezerowej alfie. Dokładne marginesy
                i skróty SHA-256 dla wszystkich plików znajdują się w [manifeście](manifest.tsv).
                """.formatted(masters, png, webp, png - webp, 100.0 * (png - webp) / png,
                        lib >> 16, lib >> 8 & 255, lib & 255, minMargin));
    }

    private static void writeSizes(
            Path path, List<BadgeExport.Export> badges, Color background, Color foreground, String title)
            throws IOException {
        int rows = (badges.size() + 1) / 2;
        int columnWidth = 443;
        int rowHeight = 127;
        int pageWidth = 950;
        int pageHeight = 112 + rows * rowHeight + 20;
        BufferedImage page = new BufferedImage(pageWidth, pageHeight, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = graphics(page, background, foreground);
        text(g, title, 26, 34, 24, true);
        text(g, "Eksport Android · 1 px obrazu na 1 dp (mdpi) · otwórz PNG w 100%", 26, 61, 14, false);
        int[] columns = {58, 158, 271, 390};
        List<List<BufferedImage>> previews = new ArrayList<>();
        for (BadgeExport.Export badge : badges) {
            List<BufferedImage> row = new ArrayList<>();
            for (int size : SIZES) {
                row.add(areaSample(badge.android(), size));
            }
            previews.add(row);
        }
        for (int col = 0; col < 2; col++) {
            for (int i = 0; i < SIZES.length; i++) {
                centered(g, SIZES[i] + " dp", 26 + col * (columnWidth + 18) + columns[i], 95, 13);
            }
        }
        for (int i = 0; i < badges.size(); i++) {
            BadgeExport.Export badge = badges.get(i);
            int x = 26 + (i / rows) * (columnWidth + 18);
            int y = 110 + (i % rows) * rowHeight;
            g.setColor(new Color(foreground.getRed(), foreground.getGreen(), foreground.getBlue(), 38));
            g.drawLine(x, y, x + columnWidth, y);
            g.setColor(foreground);
            text(g, badge.recipe().pl(), x + 5, y + 23, 15, true);
            text(g, badge.recipe().en(), x + 5, y + 42, 12, false);
            for (int j = 0; j < SIZES.length; j++) {
                int size = SIZES[j];
                g.drawImage(previews.get(i).get(j), x + columns[j] - size / 2, y + 78 - size / 2, null);
            }
        }
        g.dispose();
        Files.write(path, BadgeExport.png(page));
    }

    private static void writeComparison(Path path, List<BadgeExport.Export> badges) throws IOException {
        int columns = 3;
        int cellWidth = 333;
        int cellHeight = 207;
        int rows = (badges.size() + columns - 1) / columns;
        BufferedImage page = new BufferedImage(1049, 91 + rows * cellHeight, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = graphics(page, CREAM, DARK);
        text(g, "Plansza " + badges.getFirst().recipe().board().substring(0, 2) + " · oryginał → eksport", 26, 36, 24, true);
        text(g, "Kadr z zatwierdzonej planszy po lewej · medal Android na ciemnym tle po prawej", 26, 62, 14, false);
        for (int i = 0; i < badges.size(); i++) {
            BadgeExport.Export badge = badges.get(i);
            int x = 25 + i % columns * cellWidth;
            int y = 82 + i / columns * cellHeight;
            text(g, badge.recipe().pl(), x, y + 16, 15, true);
            text(g, badge.recipe().id(), x, y + 34, 11, false);
            g.setColor(DARK);
            g.fillRect(x + 156, y + 49, 146, 146);
            drawFit(g, badge.original(), x, y + 49, 146);
            g.drawImage(areaSample(badge.android(), 146), x + 156, y + 49, null);
        }
        g.dispose();
        Files.write(path, BadgeExport.png(page));
    }

    private static Graphics2D graphics(BufferedImage page, Color background, Color foreground) {
        Graphics2D g = page.createGraphics();
        g.setColor(background);
        g.fillRect(0, 0, page.getWidth(), page.getHeight());
        g.setColor(foreground);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        return g;
    }

    // Area sampling in premultiplied alpha keeps the 48–56 dp proof from aliasing fine metal detail.
    private static BufferedImage areaSample(BufferedImage source, int size) {
        double step = source.getWidth() / (double) size;
        BufferedImage result = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < size; y++) {
            double top = y * step;
            double bottom = Math.min(source.getHeight(), (y + 1) * step);
            for (int x = 0; x < size; x++) {
                double left = x * step;
                double right = Math.min(source.getWidth(), (x + 1) * step);
                double alpha = 0, red = 0, green = 0, blue = 0;
                for (int sy = (int) top; sy < bottom; sy++) {
                    double height = Math.min(sy + 1, bottom) - Math.max(sy, top);
                    for (int sx = (int) left; sx < right; sx++) {
                        double area = height * (Math.min(sx + 1, right) - Math.max(sx, left));
                        int p = source.getRGB(sx, sy);
                        double weight = area * (p >>> 24);
                        alpha += weight;
                        red += weight * (p >> 16 & 255);
                        green += weight * (p >> 8 & 255);
                        blue += weight * (p & 255);
                    }
                }
                int a = (int) Math.round(alpha / ((right - left) * (bottom - top)));
                if (a > 0) {
                    result.setRGB(x, y, a << 24 | (int) Math.round(red / alpha) << 16
                            | (int) Math.round(green / alpha) << 8 | (int) Math.round(blue / alpha));
                }
            }
        }
        return result;
    }

    private static void drawFit(Graphics2D g, BufferedImage image, int x, int y, int side) {
        double scale = (double) side / Math.max(image.getWidth(), image.getHeight());
        int width = (int) Math.round(scale * image.getWidth());
        int height = (int) Math.round(scale * image.getHeight());
        g.drawImage(image, x + (side - width) / 2, y + (side - height) / 2, width, height, null);
    }

    private static void text(Graphics2D g, String title, int x, int y, int size, boolean bold) {
        g.setFont(new Font(Font.SANS_SERIF, bold ? Font.BOLD : Font.PLAIN, size));
        g.drawString(title, x, y);
    }

    private static void centered(Graphics2D g, String title, int x, int y, int size) {
        g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, size));
        g.drawString(title, x - g.getFontMetrics().stringWidth(title) / 2, y);
    }

    private BadgeReview() {}
}
