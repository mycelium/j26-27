package org.example;

import java.awt.image.BufferedImage;


public final class DigitPreprocessor {

    public static final int SIZE = 28;
    private static final int BOX = 20;
    private static final float THRESHOLD = 0.25f;

    private DigitPreprocessor() {
    }

    public static float[] process(BufferedImage image) {
        int h = image.getHeight();
        int w = image.getWidth();

        float[][] gray = new float[h][w];
        double sum = 0;
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int argb = image.getRGB(x, y);
                float a = ((argb >>> 24) & 0xFF) / 255f;
                float r = ((argb >> 16) & 0xFF) / 255f;
                float g = ((argb >> 8) & 0xFF) / 255f;
                float b = (argb & 0xFF) / 255f;
                float lum = 0.299f * r + 0.587f * g + 0.114f * b;
                gray[y][x] = lum * a + (1 - a);
                sum += gray[y][x];
            }
        }


        boolean invert = sum / ((double) w * h) > 0.5;
        float min = Float.MAX_VALUE;
        float max = -Float.MAX_VALUE;
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                if (invert) {
                    gray[y][x] = 1f - gray[y][x];
                }
                min = Math.min(min, gray[y][x]);
                max = Math.max(max, gray[y][x]);
            }
        }
        if (max - min < 0.1f) {
            throw new IllegalArgumentException("На изображении не найдена цифра (нет контраста)");
        }


        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                gray[y][x] = (gray[y][x] - min) / (max - min);
            }
        }

        int minX = w, maxX = -1, minY = h, maxY = -1;
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                if (gray[y][x] > THRESHOLD) {
                    minX = Math.min(minX, x);
                    maxX = Math.max(maxX, x);
                    minY = Math.min(minY, y);
                    maxY = Math.max(maxY, y);
                }
            }
        }
        if (maxX < 0) {
            throw new IllegalArgumentException("На изображении не найдена цифра");
        }
        int cw = maxX - minX + 1;
        int ch = maxY - minY + 1;
        float[][] crop = new float[ch][cw];
        for (int y = 0; y < ch; y++) {
            System.arraycopy(gray[minY + y], minX, crop[y], 0, cw);
        }

        double scale = (double) BOX / Math.max(cw, ch);
        int tw = Math.max(1, (int) Math.round(cw * scale));
        int th = Math.max(1, (int) Math.round(ch * scale));
        float[][] small = resizeArea(crop, tw, th);


        double mass = 0, cx = 0, cy = 0;
        for (int y = 0; y < th; y++) {
            for (int x = 0; x < tw; x++) {
                mass += small[y][x];
                cx += small[y][x] * x;
                cy += small[y][x] * y;
            }
        }
        cx /= mass;
        cy /= mass;
        int ox = clamp((int) Math.round(SIZE / 2.0 - 0.5 - cx), 0, SIZE - tw);
        int oy = clamp((int) Math.round(SIZE / 2.0 - 0.5 - cy), 0, SIZE - th);

        float[] out = new float[SIZE * SIZE];
        for (int y = 0; y < th; y++) {
            for (int x = 0; x < tw; x++) {
                out[(oy + y) * SIZE + (ox + x)] = small[y][x];
            }
        }
        return out;
    }


    static float[][] resizeArea(float[][] src, int tw, int th) {
        int sh = src.length;
        int sw = src[0].length;
        double sx = (double) sw / tw;
        double sy = (double) sh / th;
        float[][] dst = new float[th][tw];
        for (int ty = 0; ty < th; ty++) {
            double y0 = ty * sy;
            double y1 = (ty + 1) * sy;
            for (int tx = 0; tx < tw; tx++) {
                double x0 = tx * sx;
                double x1 = (tx + 1) * sx;
                double acc = 0;
                double weights = 0;
                for (int y = (int) Math.floor(y0); y < Math.ceil(y1) && y < sh; y++) {
                    double wy = Math.min(y + 1, y1) - Math.max(y, y0);
                    for (int x = (int) Math.floor(x0); x < Math.ceil(x1) && x < sw; x++) {
                        double wx = Math.min(x + 1, x1) - Math.max(x, x0);
                        acc += src[y][x] * wx * wy;
                        weights += wx * wy;
                    }
                }
                dst[ty][tx] = (float) (acc / weights);
            }
        }
        return dst;
    }

    private static int clamp(int v, int lo, int hi) {
        return Math.max(lo, Math.min(hi, v));
    }
}
