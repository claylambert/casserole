/*
 * Copyright (c) 2026 Clay Lambert <the.sovereign.systems.architect@gmail.com>
 * All rights reserved.
 *
 * Author: Clay Lambert
 *
 * Licensed under the MIT License.
 * If you use or modify this source, you must include this copyright notice
 * and the MIT License permission notice in all copies or substantial portions
 * of the software, including modifications.
 */

package org.aetheris.lcarsgraph;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.Color;
import java.awt.Graphics;
import java.awt.image.BufferedImage;

import org.junit.jupiter.api.Test;

/**
 * A graph edge is 2 screen pixels.
 * The node layer scales by zoom / 200, and the stroke widens so the line stays that width.
 * The window stayed closed.
 *
 * @author clayl (2026-12-08)
 */
class GraphEdgeWidthTest {

    @Test
    void theGraphEdgesAreTwoPixels() {
        GraphModel model = new GraphModel("edge-width");
        model.addIntent("house");
        model.addIntent("bird");
        model.relate("supports", "house", "bird");
        GraphPane pane = new GraphPane(model);
        pane.forceLayout().seat("house", 0, 0);
        pane.forceLayout().seat("bird", 480, 0);
        GraphPicture picture = pane.picture();
        picture.setSize(800, 500);
        assertEquals(2f, screenWidth(picture), 0.01f);
        Color ink = picture.intentColor("house");
        BufferedImage hundred = paint(picture);
        float hundredCover = cover(hundred, picture, ink);
        assertTrue(hundredCover >= 1.6f && hundredCover <= 2.8f,
                strip(hundred, picture, ink) + " cover " + hundredCover);
        picture.seatZoom(200);
        assertEquals(2f, screenWidth(picture), 0.01f);
        BufferedImage full = paint(picture);
        float fullCover = cover(full, picture, ink);
        assertTrue(fullCover >= 1.6f && fullCover <= 2.8f,
                strip(full, picture, ink) + " cover " + fullCover);
    }

    /**
     * An edge wears the color of the intent that owns it.
     * The relation well stays a different ink.
     * The window stayed closed.
     */
    // @aa-sdd L40 aetheris-plan-f-396.001.md FINESSE:f-396
    @Test
    void anEdgeWearsTheIntentColor() {
        GraphModel model = new GraphModel("edge-color");
        model.addIntent("house");
        model.addIntent("bird");
        model.relate("supports", "house", "bird");
        GraphPane pane = new GraphPane(model);
        pane.forceLayout().seat("house", 0, 0);
        pane.forceLayout().seat("bird", 480, 0);
        GraphPicture picture = pane.picture();
        picture.setSize(800, 500);
        Color intent = picture.intentColor("house");
        Color well = picture.relationInk("supports");
        assertTrue(!intent.equals(well));
        BufferedImage image = paint(picture);
        int rgb = nearest(image, picture, intent);
        assertTrue(distance(rgb, intent) < 48, hex(rgb) + " vs " + hex(intent.getRGB()));
        assertTrue(distance(rgb, intent) < distance(rgb, well), hex(rgb));
    }

    /**
     * A diagonal edge follows the true line.
     * The side of that stroke is a mix of the ink and the field.
     * The core of the stroke stays the intent color.
     * The window stayed closed.
     */
    // @aa-sdd L40 aetheris-plan-f-398.001.md FINESSE:f-398
    @Test
    void aDiagonalEdgeFollowsTheTrueLine() {
        GraphModel model = new GraphModel("edge-diagonal");
        model.addIntent("house");
        model.addIntent("bird");
        model.relate("supports", "house", "bird");
        GraphPane pane = new GraphPane(model);
        pane.forceLayout().seat("house", 80, 60);
        pane.forceLayout().seat("bird", 560, 260);
        GraphPicture picture = pane.picture();
        picture.setSize(800, 500);
        assertEquals(2f, screenWidth(picture), 0.01f);
        Color intent = picture.intentColor("house");
        BufferedImage image = paint(picture);
        int[] sample = diagonalSample(image, picture, intent);
        assertTrue(sample[0] > 0, "the side of the stroke stayed hard");
        assertTrue(distance(sample[1], intent) < 48, hex(sample[1]) + " vs " + hex(intent.getRGB()));
    }

    /**
     * A glyph keeps a hairline.
     * The edge stroke stays on the edge.
     * The edge hint stays on the edge.
     * The window stayed closed.
     */
    // @aa-sdd L40 aetheris-plan-f-407.001.md FINESSE:f-407
    @Test
    void aGlyphKeepsAHairline() {
        GraphModel model = new GraphModel("glyph-stroke");
        model.addIntent("house");
        model.addIntent("bird");
        model.relate("supports", "house", "bird");
        GraphPane pane = new GraphPane(model);
        pane.forceLayout().seat("house", 80, 200);
        pane.forceLayout().seat("bird", 560, 200);
        pane.pick("house", false);
        GraphPicture picture = pane.picture();
        picture.setSize(800, 500);
        assertEquals(2f, screenWidth(picture), 0.01f);
        BufferedImage image = paint(picture);
        int[] band = selectionBand(image, picture);
        assertTrue(band[0] > 0, "the glyph did not paint");
        assertTrue(band[1] <= 1, "selection band " + band[1] + " " + outside(image, picture));
    }

    private static float screenWidth(GraphPicture picture) {
        return picture.edgeStrokeWidth() * picture.zoomPercent() / GraphPicture.ZOOM_BASIS;
    }

    private static BufferedImage paint(GraphPicture picture) {
        int wide = picture.getWidth();
        int high = picture.getHeight();
        picture.paintPlate(wide, high);
        BufferedImage image = new BufferedImage(wide, high, BufferedImage.TYPE_INT_RGB);
        Graphics graphics = image.createGraphics();
        try {
            graphics.drawImage(plate(picture), 0, 0, null);
        } finally {
            graphics.dispose();
        }
        return image;
    }

    private static BufferedImage plate(GraphPicture picture) {
        try {
            java.lang.reflect.Field field = GraphPicture.class.getDeclaredField("plate");
            field.setAccessible(true);
            return (BufferedImage) field.get(picture);
        } catch (ReflectiveOperationException ex) {
            throw new IllegalStateException(ex);
        }
    }

    private static float cover(BufferedImage image, GraphPicture picture, Color ink) {
        int midX = (picture.spotX("house") + picture.spotX("bird")) / 2;
        int midY = picture.spotY("house");
        int x = Math.round(midX * picture.zoomPercent() / (float) GraphPicture.ZOOM_BASIS);
        int y = Math.round(midY * picture.zoomPercent() / (float) GraphPicture.ZOOM_BASIS);
        int field = 0x12;
        float span = ink.getRed() - field;
        float sum = 0f;
        for (int row = Math.max(0, y - 8); row <= Math.min(image.getHeight() - 1, y + 8); row++) {
            if (x < 0 || x >= image.getWidth() || span < 1f) {
                continue;
            }
            float part = (((image.getRGB(x, row) >> 16) & 0xFF) - field) / span;
            if (part > 0f) {
                sum += Math.min(1f, part);
            }
        }
        return sum;
    }

    private static int nearest(BufferedImage image, GraphPicture picture, Color intent) {
        int midX = (picture.spotX("house") + picture.spotX("bird")) / 2;
        int midY = picture.spotY("house");
        int x = Math.round(midX * picture.zoomPercent() / (float) GraphPicture.ZOOM_BASIS);
        int y = Math.round(midY * picture.zoomPercent() / (float) GraphPicture.ZOOM_BASIS);
        int best = 0x121212;
        int bestDistance = Integer.MAX_VALUE;
        for (int row = y - 4; row <= y + 4; row++) {
            if (row < 0 || row >= image.getHeight() || x < 0 || x >= image.getWidth()) {
                continue;
            }
            int rgb = image.getRGB(x, row);
            int gap = distance(rgb, intent);
            if (gap < bestDistance) {
                bestDistance = gap;
                best = rgb;
            }
        }
        return best;
    }

    private static int distance(int rgb, Color ink) {
        int red = ((rgb >> 16) & 0xFF) - ink.getRed();
        int green = ((rgb >> 8) & 0xFF) - ink.getGreen();
        int blue = (rgb & 0xFF) - ink.getBlue();
        return red * red + green * green + blue * blue;
    }

    private static String hex(int rgb) {
        return Integer.toHexString(rgb & 0xFFFFFF);
    }

    private static int[] diagonalSample(BufferedImage image, GraphPicture picture, Color intent) {
        double scale = picture.zoomPercent() / (double) GraphPicture.ZOOM_BASIS;
        double x1 = picture.spotX("house") * scale;
        double y1 = picture.spotY("house") * scale;
        double x2 = picture.spotX("bird") * scale;
        double y2 = picture.spotY("bird") * scale;
        double dx = x2 - x1;
        double dy = y2 - y1;
        double len = Math.hypot(dx, dy);
        double px = -dy / len;
        double py = dx / len;
        double mx = (x1 + x2) / 2d;
        double my = (y1 + y2) / 2d;
        int blends = 0;
        int best = 0x121212;
        int bestDistance = Integer.MAX_VALUE;
        int field = 0x12;
        for (int step = -8; step <= 8; step++) {
            int x = (int) Math.round(mx + px * step);
            int y = (int) Math.round(my + py * step);
            if (x < 0 || y < 0 || x >= image.getWidth() || y >= image.getHeight()) {
                continue;
            }
            int rgb = image.getRGB(x, y);
            int red = (rgb >> 16) & 0xFF;
            int green = (rgb >> 8) & 0xFF;
            int blue = rgb & 0xFF;
            boolean between = (red > field && red < intent.getRed())
                    || (green > field && green < intent.getGreen())
                    || (blue > field && blue < intent.getBlue());
            if (between) {
                blends++;
            }
            int gap = distance(rgb, intent);
            if (gap < bestDistance) {
                bestDistance = gap;
                best = rgb;
            }
        }
        return new int[] {blends, best};
    }

    private static int[] selectionBand(BufferedImage image, GraphPicture picture) {
        double scale = picture.zoomPercent() / (double) GraphPicture.ZOOM_BASIS;
        int cx = (int) Math.round(picture.spotX("house") * scale);
        int cy = (int) Math.round(picture.spotY("house") * scale);
        int radius = (int) Math.round(picture.width("house") * scale / 2d);
        int body = 0;
        for (int step = 0; step <= radius; step++) {
            int x = cx + step;
            if (x < 0 || cy < 0 || x >= image.getWidth() || cy >= image.getHeight()) {
                continue;
            }
            int rgb = image.getRGB(x, cy);
            int red = (rgb >> 16) & 0xFF;
            int green = (rgb >> 8) & 0xFF;
            int blue = rgb & 0xFF;
            if (red > 0x20 || green > 0x20 || blue > 0x20) {
                body = 1;
                break;
            }
        }
        int thick = 0;
        int run = 0;
        for (int step = 0; step <= 8; step++) {
            int x = cx + radius + step;
            if (x < 0 || cy < 0 || x >= image.getWidth() || cy >= image.getHeight()) {
                continue;
            }
            int rgb = image.getRGB(x, cy);
            int red = (rgb >> 16) & 0xFF;
            int green = (rgb >> 8) & 0xFF;
            int blue = rgb & 0xFF;
            boolean select = red < 40 && green > 140 && blue > 180;
            if (select) {
                run++;
                if (run > thick) {
                    thick = run;
                }
            } else {
                run = 0;
            }
        }
        return new int[] {body, thick};
    }

    private static String outside(BufferedImage image, GraphPicture picture) {
        double scale = picture.zoomPercent() / (double) GraphPicture.ZOOM_BASIS;
        int cx = (int) Math.round(picture.spotX("house") * scale);
        int cy = (int) Math.round(picture.spotY("house") * scale);
        int radius = (int) Math.round(picture.width("house") * scale / 2d);
        StringBuilder text = new StringBuilder();
        for (int step = 0; step <= 8; step++) {
            int x = cx + radius + step;
            int rgb = image.getRGB(x, cy);
            text.append(' ').append((rgb >> 16) & 0xFF).append(',')
                    .append((rgb >> 8) & 0xFF).append(',').append(rgb & 0xFF);
        }
        return text.toString();
    }

    private static String strip(BufferedImage image, GraphPicture picture, Color ink) {
        int midX = (picture.spotX("house") + picture.spotX("bird")) / 2;
        int midY = picture.spotY("house");
        int x = Math.round(midX * picture.zoomPercent() / (float) GraphPicture.ZOOM_BASIS);
        int y = Math.round(midY * picture.zoomPercent() / (float) GraphPicture.ZOOM_BASIS);
        StringBuilder text = new StringBuilder();
        text.append("x ").append(x).append(" y ").append(y);
        text.append(" ink ").append(ink.getRed()).append(',').append(ink.getGreen()).append(',').append(ink.getBlue());
        for (int row = y - 4; row <= y + 4; row++) {
            int rgb = image.getRGB(x, row);
            text.append(" | ").append(row).append('=')
                    .append((rgb >> 16) & 0xFF).append(',')
                    .append((rgb >> 8) & 0xFF).append(',')
                    .append(rgb & 0xFF);
        }
        return text.toString();
    }
    /**
     * A round glyph keeps one radius.
     * The shadow may lean. The colored rim stays a circle.
     * The window stayed closed.
     */
    // @aa-sdd L40 aetheris-plan-f-408.001.md FINESSE:f-408
    @Test
    void aRoundGlyphStaysRound() {
        GraphPicture picture = roundPicture();
        picture.paintPlate(800, 500, 1d);
        BufferedImage image = plate(picture);
        double spread = silhouetteSpread(image, picture, "house", 1d);
        assertTrue(spread <= 2d, "round spread " + spread);
    }

    /**
     * A diamond keeps a point.
     * The tip is narrow. The body widens under it.
     * The window stayed closed.
     */
    // @aa-sdd L40 aetheris-plan-f-408.001.md FINESSE:f-408
    @Test
    void aDiamondKeepsItsPoint() {
        GraphModel model = new GraphModel("glyph-diamond");
        model.addIntent("house");
        model.addIntent("bird");
        model.referent("shared", "house", "roof", "peak");
        GraphPane pane = new GraphPane(model);
        pane.forceLayout().seat("house", 40, 40);
        pane.forceLayout().seat("bird", 40, 40);
        pane.forceLayout().seat("roof", 80, 200);
        pane.forceLayout().seat("peak", 560, 200);
        GraphPicture picture = pane.picture();
        picture.setSize(800, 500);
        picture.seatZoom(200);
        picture.paintPlate(800, 500, 1d);
        BufferedImage image = plate(picture);
        double scale = 200d / GraphPicture.ZOOM_BASIS;
        int cx = (int) Math.round(picture.spotX("roof") * scale);
        int cy = (int) Math.round(picture.spotY("roof") * scale);
        int top = Math.max(0, cy - 40);
        while (top < cy && inkKind(image.getRGB(cx, top)) == 0) {
            top++;
        }
        int tip = runTouching(image, top, cx);
        int body = runTouching(image, Math.min(image.getHeight() - 1, top + 6), cx);
        assertTrue(tip > 0 && tip <= 4, "tip " + tip);
        assertTrue(body >= tip + 6, "body " + body + " tip " + tip);
    }

    /**
     * A device plate keeps the curve.
     * The buffer is the user size times the scale.
     * The edge stays two user pixels.
     * The window stayed closed.
     */
    // @aa-sdd L40 aetheris-plan-f-408.001.md FINESSE:f-408
    @Test
    void aDevicePlateKeepsTheCurve() {
        GraphPicture round = roundPicture();
        round.paintPlate(800, 500, 1.25d);
        BufferedImage roundImage = plate(round);
        assertEquals((int) Math.ceil(800 * 1.25d), roundImage.getWidth());
        assertEquals((int) Math.ceil(500 * 1.25d), roundImage.getHeight());
        double spread = silhouetteSpread(roundImage, round, "house", 1.25d);
        assertTrue(spread <= 2.5d, "device spread " + spread);
        GraphModel model = new GraphModel("glyph-device");
        model.addIntent("house");
        model.addIntent("bird");
        model.relate("supports", "house", "bird");
        GraphPane pane = new GraphPane(model);
        pane.forceLayout().seat("house", 80, 60);
        pane.forceLayout().seat("bird", 560, 60);
        GraphPicture picture = pane.picture();
        picture.setSize(800, 500);
        assertEquals(2f, screenWidth(picture), 0.01f);
        picture.paintPlate(800, 500, 1.25d);
        float width = deviceCover(plate(picture), picture, picture.intentColor("house"), 1.25d);
        assertTrue(width >= 1.8f && width <= 3.6f, "device edge " + width);
    }

    private static GraphPicture roundPicture() {
        GraphModel model = new GraphModel("glyph-round");
        model.addIntent("house");
        GraphPane pane = new GraphPane(model);
        pane.forceLayout().seat("house", 80, 200);
        GraphPicture picture = pane.picture();
        picture.setSize(800, 500);
        return picture;
    }

    private static double silhouetteSpread(BufferedImage image, GraphPicture picture, String id, double device) {
        double scale = picture.zoomPercent() / (double) GraphPicture.ZOOM_BASIS * device;
        double cx = picture.spotX(id) * scale;
        double cy = picture.spotY(id) * scale;
        int limit = (int) Math.round(picture.width(id) * scale / 2d) + 8;
        double min = Double.MAX_VALUE;
        double max = 0d;
        for (int step = 0; step < 8; step++) {
            double radius = silhouette(image, cx, cy, step * Math.PI / 4d, limit);
            if (radius > 0d) {
                min = Math.min(min, radius);
                max = Math.max(max, radius);
            }
        }
        if (max <= 0d) {
            return -1d;
        }
        return max - min;
    }

    private static double silhouette(BufferedImage image, double cx, double cy, double angle, int limit) {
        double dx = Math.cos(angle);
        double dy = Math.sin(angle);
        for (int step = limit; step >= 0; step--) {
            int x = (int) Math.round(cx + dx * step);
            int y = (int) Math.round(cy + dy * step);
            if (x < 0 || y < 0 || x >= image.getWidth() || y >= image.getHeight()) {
                continue;
            }
            if (inkKind(image.getRGB(x, y)) > 0) {
                return Math.hypot(x - cx, y - cy);
            }
        }
        return 0d;
    }

    private static int inkKind(int rgb) {
        int red = (rgb >> 16) & 0xFF;
        int green = (rgb >> 8) & 0xFF;
        int blue = rgb & 0xFF;
        int field = Math.abs(red - 0x12) + Math.abs(green - 0x12) + Math.abs(blue - 0x12);
        if (field < 18) {
            return 0;
        }
        int peak = Math.max(red, Math.max(green, blue));
        if (peak > 70) {
            return 2;
        }
        return 1;
    }

    private static int runTouching(BufferedImage image, int y, int around) {
        if (around < 0 || around >= image.getWidth() || inkKind(image.getRGB(around, y)) == 0) {
            return 0;
        }
        int left = around;
        int right = around;
        while (left > 0 && inkKind(image.getRGB(left - 1, y)) > 0) {
            left--;
        }
        while (right + 1 < image.getWidth() && inkKind(image.getRGB(right + 1, y)) > 0) {
            right++;
        }
        return right - left + 1;
    }

    private static float deviceCover(BufferedImage image, GraphPicture picture, Color ink, double device) {
        int midX = (picture.spotX("house") + picture.spotX("bird")) / 2;
        int midY = picture.spotY("house");
        float zoom = picture.zoomPercent() / (float) GraphPicture.ZOOM_BASIS * (float) device;
        int x = Math.round(midX * zoom);
        int y = Math.round(midY * zoom);
        int field = 0x12;
        float span = ink.getRed() - field;
        float sum = 0f;
        for (int row = Math.max(0, y - 8); row <= Math.min(image.getHeight() - 1, y + 8); row++) {
            if (x < 0 || x >= image.getWidth() || span < 1f) {
                continue;
            }
            float part = (((image.getRGB(x, row) >> 16) & 0xFF) - field) / span;
            if (part > 0f) {
                sum += Math.min(1f, part);
            }
        }
        return sum;
    }
}
