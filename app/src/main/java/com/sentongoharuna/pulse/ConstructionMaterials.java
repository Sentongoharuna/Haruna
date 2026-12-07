package com.sentongoharuna.pulse;

import java.io.BufferedInputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

/** On-device material-region classifier. The input has its long edge scaled to 384 px.
 * Regions represent visible formwork surfaces and cages, not individual boards or rods. */
final class ConstructionMaterials {
    static final int LONG_EDGE = 384, CELL = 6;
    private static final int CHANNELS = 15;
    private static final int[][] WINDOWS = {{1,1},{3,3},{1,5},{5,1}};
    static final int FEATURES = CHANNELS * WINDOWS.length;

    static final class Region {
        final int type, left, top, right, bottom;
        final float score;
        Region(int type, int l, int t, int r, int b, float score) {
            this.type = type; left = l; top = t; right = r; bottom = b; this.score = score;
        }
    }

    /** Area means of color and oriented contrast, computed with cell integral images. */
    static final class Grid {
        final int cols, rows;
        final float[][] features;
        Grid(int[] pixels, int width, int height) {
            cols = width / CELL;
            rows = height / CELL;
            int stride = cols + 1;
            float[][] sums = new float[CHANNELS][stride * (rows + 1)];
            int[] light = new int[width * height];
            for (int i = 0; i < light.length; i++) {
                int p = pixels[i];
                light[i] = ((p >> 16 & 255) + 2 * (p >> 8 & 255) + (p & 255)) >> 2;
            }
            for (int y = 1; y < Math.min(height - 1, rows * CELL); y++) {
                for (int x = 1; x < Math.min(width - 1, cols * CELL); x++) {
                    int i = y * width + x, p = pixels[i], l = light[i];
                    int r = p >> 16 & 255, g = p >> 8 & 255, b = p & 255;
                    int cell = (y / CELL + 1) * stride + x / CELL + 1;
                    sums[0][cell] += l;
                    sums[1][cell] += r - g;
                    sums[2][cell] += g - b;
                    sums[3][cell] += (r - b) * 128f / (l + 32);
                    sums[4][cell] += l < 60 ? 1 : 0;
                    sums[5][cell] += l > 165 ? 1 : 0;
                    int dx = light[i+1] - light[i-1], dy = light[i+width] - light[i-width];
                    int ax = Math.abs(dx), ay = Math.abs(dy);
                    int bin = ax > ay * 2 ? 0 : ay > ax * 2 ? 1 : dx * dy > 0 ? 2 : 3;
                    sums[6 + bin][cell] += Math.min(120, ax + ay);
                    sums[10][cell] += ax + ay > 42 ? 1 : 0;
                    sums[11][cell] += ax + ay < 10 ? 1 : 0;
                    sums[12][cell] += l * l;
                    sums[13][cell] += Math.max(0, Math.min(light[i-1],light[i+1]) - l);
                    sums[14][cell] += Math.max(0, Math.min(light[i-width],light[i+width]) - l);
                }
            }
            for (float[] sum : sums) {
                for (int y = 1; y <= rows; y++) {
                    float rowSum = 0;
                    for (int x = 1; x <= cols; x++) {
                        int i = y * stride + x;
                        rowSum += sum[i];
                        sum[i] = sum[i - stride] + rowSum;
                    }
                }
            }
            features = new float[cols * rows][FEATURES];
            for (int y = 0; y < rows; y++) for (int x = 0; x < cols; x++) {
                float[] out = features[y * cols + x];
                int f = 0;
                for (int[] window : WINDOWS) {
                    int x0 = Math.max(0,x-window[0]), x1 = Math.min(cols,x+window[0]+1);
                    int y0 = Math.max(0,y-window[1]), y1 = Math.min(rows,y+window[1]+1);
                    float count = (x1-x0) * (y1-y0) * CELL * CELL;
                    int first = f;
                    for (float[] s : sums) {
                        out[f++] = (s[y1*stride+x1] - s[y1*stride+x0] - s[y0*stride+x1] + s[y0*stride+x0]) / count;
                    }
                    out[first+12] = (float)Math.sqrt(Math.max(0, out[first+12] - out[first]*out[first]));
                }
            }
        }
    }

    private static final class Tree {
        final int[] feature, left, right;
        final float[] threshold, timber, rebar;
        Tree(DataInputStream in) throws IOException {
            int n = in.readInt();
            if (n < 1 || n > 8192) throw new IOException("Invalid material tree");
            feature = new int[n]; left = new int[n]; right = new int[n];
            threshold = new float[n]; timber = new float[n]; rebar = new float[n];
            for (int i = 0; i < n; i++) {
                feature[i] = in.readShort(); left[i] = in.readShort(); right[i] = in.readShort();
                threshold[i] = in.readFloat(); timber[i] = in.readFloat(); rebar[i] = in.readFloat();
                if (feature[i] >= FEATURES || (feature[i] >= 0 &&
                        (left[i] <= i || right[i] <= i || left[i] >= n || right[i] >= n)))
                    throw new IOException("Invalid material branch");
            }
        }
    }
    private final Tree[] trees;
    ConstructionMaterials(InputStream stream) throws IOException {
        try (DataInputStream in = new DataInputStream(new BufferedInputStream(stream))) {
            if (in.readInt() != 0x444d5231 || in.readInt() != FEATURES) throw new IOException("Unknown material model");
            int count = in.readInt();
            if (count < 1 || count > 128) throw new IOException("Invalid material model size");
            trees = new Tree[count];
            for (int i = 0; i < count; i++) trees[i] = new Tree(in);
        }
    }

    List<Region> detect(int[] pixels, int width, int height) {
        Grid grid = new Grid(pixels,width,height);
        float[][] scores = new float[2][grid.features.length];
        for (int i = 0; i < grid.features.length; i++) {
            float[] sample = grid.features[i];
            for (Tree tree : trees) {
                int node = 0;
                while (tree.feature[node] >= 0) {
                    node = sample[tree.feature[node]] <= tree.threshold[node] ? tree.left[node] : tree.right[node];
                }
                scores[0][i] += tree.timber[node]; scores[1][i] += tree.rebar[node];
            }
            scores[0][i] /= trees.length; scores[1][i] /= trees.length;
        }
        List<Region> result = new ArrayList<>();
        for (int type = 0; type < 2; type++) {
            boolean[] mask = new boolean[grid.features.length];
            for (int i = 0; i < mask.length; i++) mask[i] = scores[type][i] >= (type == 0 ? 0.76f : 0.72f);
            // A rectangle must be supported throughout, so gaps between objects stay clear.
            for (int k = 0; k < 2; k++) {
                int[] best = largest(mask, grid.cols, grid.rows, type);
                if (best == null) break;
                float mean = 0;
                for (int y = best[1]; y < best[3]; y++) for (int x = best[0]; x < best[2]; x++)
                    mean += scores[type][y*grid.cols+x];
                int area = (best[2]-best[0])*(best[3]-best[1]);
                result.add(new Region(type+1,best[0]*CELL,best[1]*CELL,best[2]*CELL,best[3]*CELL,mean/area));
                for (int y = Math.max(0,best[1]-3); y < Math.min(grid.rows,best[3]+3); y++)
                    for (int x = Math.max(0,best[0]-3); x < Math.min(grid.cols,best[2]+3); x++)
                        mask[y*grid.cols+x] = false;
            }
        }
        return result;
    }

    private static int[] largest(boolean[] mask, int cols, int rows, int type) {
        int[] heights = new int[cols+1], stack = new int[cols+1], best = null;
        int bestArea = type == 0 ? 28 : 25;
        for (int y = 0; y < rows; y++) {
            for (int x = 0; x < cols; x++) heights[x] = mask[y*cols+x] ? heights[x]+1 : 0;
            int top = -1;
            for (int x = 0; x <= cols; x++) {
                while (top >= 0 && heights[stack[top]] > heights[x]) {
                    int h = heights[stack[top--]], left = top < 0 ? 0 : stack[top]+1, w = x-left;
                    int minimumSide = type == 0 ? 3 : 2;
                    if (w < minimumSide || h < minimumSide || w*h <= bestArea ||
                            (type == 1 && h < Math.max(9,w))) continue;
                    bestArea = w*h; best = new int[]{left,y+1-h,x,y+1};
                }
                stack[++top] = x;
            }
        }
        return best;
    }
}
