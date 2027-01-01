import java.awt.Rectangle;
import java.awt.image.BufferedImage;
import java.util.Arrays;

final class BadgeMatte {
    private static final int[] FOOT_X = {26, 38, 51, 64, 76, 88, 100, 112, 124, 136, 149, 162, 174};
    private static final int[] EDGE_WEIGHTS = {1, 4, 6, 4, 1};
    private static final int SHADOW_RGB = 0x39271f;

    record Cutout(BufferedImage image, Rectangle medal) {}

    private final int width;
    private final int height;
    private final int[] pixels;

    BadgeMatte(BufferedImage source) {
        width = source.getWidth();
        height = source.getHeight();
        pixels = source.getRGB(0, 0, width, height, null, 0, width);
    }

    Cutout isolate(int[] footGuide) {
        boolean[] raw = new boolean[pixels.length];
        for (int i = 0; i < pixels.length; i++) {
            int r = red(pixels[i]);
            int g = green(pixels[i]);
            int b = blue(pixels[i]);
            raw[i] = r - g >= 24 || g - b >= 25 || b - g >= 3 || r < 206
                    || (r - g <= 5 && r < 242) || (g - b <= 4 && g < 235);
        }

        boolean[] closed = close(raw, 3);
        boolean[] medal = fillHoles(largestComponent(closed));
        medal = close(morph(morph(medal, false, 2), true, 2), 2);
        Rectangle rawBounds = bounds(medal);
        if (rawBounds.width < 260 || rawBounds.height < 270) {
            throw new IllegalStateException("The selected source component is too small: " + rawBounds);
        }

        // The guide follows the lower rim, where the flattened cast shadow touches the medal.
        double scale = Math.min(176.0 / rawBounds.width, 170.0 / rawBounds.height);
        double offsetX = (200 - rawBounds.width * scale) / 2 - rawBounds.x * scale;
        double offsetY = 8 + (170 - rawBounds.height * scale) / 2 - rawBounds.y * scale;
        double[] lowerRim = new double[width];
        for (int x = 0; x < width; x++) {
            lowerRim[x] = (footAt(footGuide, x * scale + offsetX) - offsetY) / scale;
            for (int y = Math.max(0, (int) Math.ceil(lowerRim[x])); y < height; y++) {
                medal[y * width + x] = false;
            }
        }

        Rectangle body = bounds(medal);
        boolean[] core = morph(medal, false, 2);
        int[] edge = softenMask(medal);
        int[] background = estimatePaper();
        BufferedImage result = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                int index = y * width + x;
                int a = edge[index];
                int shadow = shadowOpacity(index, x, y, body, lowerRim[x], background[y]);
                int pixel = 0;
                if (a == 255) {
                    // Opaque interior pixels retain their original sRGB byte values.
                    pixel = pixels[index] | 0xff000000;
                } else if (a > 0) {
                    int inward = inwardColor(core, x, y);
                    pixel = overShadow(edgeColor(pixels[index], inward, a), a, shadow);
                } else if (shadow > 0) {
                    pixel = shadow << 24 | SHADOW_RGB;
                }
                result.setRGB(x, y, pixel);
            }
        }
        return new Cutout(result, body);
    }

    private boolean[] close(boolean[] field, int count) {
        return morph(morph(field, true, count), false, count);
    }

    private boolean[] morph(boolean[] field, boolean expand, int steps) {
        boolean[] current = field;
        for (int step = 0; step < steps; step++) {
            boolean[] next = new boolean[field.length];
            for (int y = 1; y < height - 1; y++) {
                for (int x = 1; x < width - 1; x++) {
                    int i = y * width + x;
                    boolean center = current[i];
                    boolean left = current[i - 1];
                    boolean right = current[i + 1];
                    boolean up = current[i - width];
                    boolean down = current[i + width];
                    next[i] = expand
                            ? center || left || right || up || down
                            : center && left && right && up && down;
                }
            }
            current = next;
        }
        return current;
    }

    private boolean[] largestComponent(boolean[] field) {
        int[] queue = new int[field.length];
        boolean[] visited = new boolean[field.length];
        int[] largest = new int[0];
        for (int i = 0; i < field.length; i++) {
            if (field[i] && !visited[i]) {
                int size = visit(field, true, visited, queue, i);
                if (size > largest.length) {
                    largest = Arrays.copyOf(queue, size);
                }
            }
        }
        boolean[] result = new boolean[field.length];
        for (int index : largest) {
            result[index] = true;
        }
        return result;
    }

    private boolean[] fillHoles(boolean[] field) {
        boolean[] outside = new boolean[field.length];
        int[] queue = new int[field.length];
        visit(field, false, outside, queue, 0);
        for (int i = 0; i < field.length; i++) {
            field[i] = !outside[i];
        }
        return field;
    }

    private int visit(boolean[] field, boolean target, boolean[] visited, int[] queue, int first) {
        visited[first] = true;
        queue[0] = first;
        int tail = 1;
        for (int head = 0; head < tail; head++) {
            int i = queue[head];
            if (i % width > 0) {
                tail = enqueue(field, target, visited, queue, tail, i - 1);
            }
            if (i % width < width - 1) {
                tail = enqueue(field, target, visited, queue, tail, i + 1);
            }
            if (i >= width) {
                tail = enqueue(field, target, visited, queue, tail, i - width);
            }
            if (i + width < field.length) {
                tail = enqueue(field, target, visited, queue, tail, i + width);
            }
        }
        return tail;
    }

    private static int enqueue(
            boolean[] field, boolean target, boolean[] visited, int[] queue, int tail, int i) {
        if (field[i] == target && !visited[i]) {
            visited[i] = true;
            queue[tail++] = i;
        }
        return tail;
    }

    private Rectangle bounds(boolean[] shape) {
        int left = width;
        int right = 0;
        int top = height;
        int bottom = 0;
        for (int i = 0; i < shape.length; i++) {
            if (shape[i]) {
                int x = i % width;
                int y = i / width;
                left = Math.min(left, x);
                right = Math.max(right, x + 1);
                top = Math.min(top, y);
                bottom = Math.max(bottom, y + 1);
            }
        }
        return new Rectangle(left, top, right - left, bottom - top);
    }

    private static double footAt(int[] guide, double x) {
        double left = 0;
        double top = 135;
        for (int i = 0; i < FOOT_X.length; i++) {
            if (x <= FOOT_X[i]) {
                return top + (guide[i] - top) * (x - left) / (FOOT_X[i] - left);
            }
            left = FOOT_X[i];
            top = guide[i];
        }
        return top + (135 - top) * (x - left) / (200 - left);
    }

    private int[] softenMask(boolean[] field) {
        int[] horizontal = new int[field.length];
        int[] alpha = new int[field.length];
        for (int y = 0; y < height; y++) {
            for (int x = 2; x < width - 2; x++) {
                int i = y * width + x;
                for (int d = -2; d <= 2; d++) {
                    if (field[i + d]) {
                        horizontal[i] += EDGE_WEIGHTS[d + 2];
                    }
                }
            }
        }
        for (int y = 2; y < height - 2; y++) {
            for (int x = 2; x < width - 2; x++) {
                int i = y * width + x;
                int sum = 0;
                for (int d = -2; d <= 2; d++) {
                    sum += EDGE_WEIGHTS[d + 2] * horizontal[i + d * width];
                }
                alpha[i] = (255 * sum + 128) / 256;
            }
        }
        return alpha;
    }

    private int[] estimatePaper() {
        int[] result = new int[height];
        int[] edgeLuma = new int[18];
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < 9; x++) {
                edgeLuma[x] = luma(pixels[y * width + x]);
                edgeLuma[9 + x] = luma(pixels[y * width + width - 1 - x]);
            }
            Arrays.sort(edgeLuma);
            result[y] = edgeLuma[14];
        }
        return result;
    }

    private int shadowOpacity(int i, int x, int y, Rectangle body, double rim, int paper) {
        if (y < body.y + body.height * .85 || y < rim - 3) {
            return 0;
        }
        double center = body.getCenterX();
        double edgeX = Math.abs(x - center) / (body.width * .53);
        double outerFade = unit((1 - edgeX) * 5);
        double bottomFade = unit((height - 1 - y) / 13.0);
        double darkness = Math.max(0, paper - luma(pixels[i]) - 5);
        double opacity = Math.min(.38, darkness / Math.max(1, paper - luma(SHADOW_RGB)));
        return (int) Math.round(255 * opacity * outerFade * bottomFade);
    }

    private int inwardColor(boolean[] core, int x, int y) {
        int nearest = 99999;
        int match = pixels[y * width + x];
        for (int row = Math.max(0, y - 6); row <= Math.min(height - 1, y + 6); row++) {
            for (int col = Math.max(0, x - 6); col <= Math.min(width - 1, x + 6); col++) {
                int index = row * width + col;
                int dx = col - x;
                int dy = row - y;
                int distance = dx * dx + dy * dy;
                if (core[index] && distance < nearest) {
                    nearest = distance;
                    match = pixels[index];
                }
            }
        }
        return match;
    }

    private static int edgeColor(int original, int inward, int alpha) {
        // Use the nearby medal hue in the outer feather so bright paper is never the edge color.
        double weight = unit((alpha - 90) / 165.0);
        return (mix(red(inward), red(original), weight) << 16)
                | (mix(green(inward), green(original), weight) << 8)
                | mix(blue(inward), blue(original), weight);
    }

    private static int overShadow(int rgb, int a, int shadow) {
        int under = (shadow * (255 - a) + 127) / 255;
        int combined = a + under;
        double ratio = a / (double) combined;
        return combined << 24
                | mix(red(SHADOW_RGB), red(rgb), ratio) << 16
                | mix(green(SHADOW_RGB), green(rgb), ratio) << 8
                | mix(blue(SHADOW_RGB), blue(rgb), ratio);
    }

    private static int mix(int a, int b, double weight) {
        return (int) Math.round(a + (b - a) * weight);
    }

    private static double unit(double value) {
        return Math.max(0, Math.min(1, value));
    }

    private static int luma(int p) {
        return (54 * red(p) + 183 * green(p) + 19 * blue(p) + 128) >> 8;
    }

    private static int red(int p) { return p >> 16 & 255; }

    private static int green(int p) { return p >> 8 & 255; }

    private static int blue(int p) { return p & 255; }
}
