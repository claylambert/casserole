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

    /**
     * House and bird are joined by supports and seated 480 apart in an 800 by 500 picture.
     * The screen width of the edge is 2.
     * A paint at the current zoom covers between 1.6 and 2.8 pixels at the midpoint.
     * Zoom 200 keeps the screen width at 2 and the new paint stays in that same cover range.
     * The window stayed closed.
     */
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
     * House supports bird across 480 pixels in an 800 by 500 picture.
     * The intent color and the relation well are different inks.
     * The nearest pixel on the painted midpoint is closer to the intent color than to the well.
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
     * House sits at 80, 60 and bird sits at 560, 260, and the screen width stays 2.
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
     * House is picked, the supports edge stays at a screen width of 2, and the picture is 800 by 500.
     * The painted house body is present, and the selection run just outside it is two screen pixels.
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
        assertEquals(2, band[1], "selection band " + band[1] + " " + outside(image, picture));
    }

    /**
     * The method multiplies the edge stroke by the zoom and divides by the zoom basis.
     * It does not paint.
     *
     * @param picture The picture supplies the stroke and the zoom.
     * @return The width in screen pixels.
     */
    private static float screenWidth(GraphPicture picture) {
        return picture.edgeStrokeWidth() * picture.zoomPercent() / GraphPicture.ZOOM_BASIS;
    }

    /**
     * The method paints the plate at the picture size and copies that buffer into a new RGB image.
     * It does not change the zoom.
     *
     * @param picture The picture is painted.
     * @return The copied image.
     */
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

    /**
     * The method reads the private plate buffer.
     * It does not paint.
     * Reflection that fails is thrown as an illegal state.
     *
     * @param picture The picture owns the buffer.
     * @return The plate image.
     */
    private static BufferedImage plate(GraphPicture picture) {
        try {
            java.lang.reflect.Field field = GraphPicture.class.getDeclaredField("plate");
            field.setAccessible(true);
            return (BufferedImage) field.get(picture);
        } catch (ReflectiveOperationException ex) {
            throw new IllegalStateException(ex);
        }
    }

    /**
     * The method sums a vertical strip at the midpoint of house and bird, scaled by the zoom.
     * The field red is 18.
     * Each row from eight above the midpoint to eight below adds the ink fraction above that field, and one row counts at most 1.
     * A row outside the image, or an ink span under 1, adds nothing.
     * The method does not search sideways.
     *
     * @param image The image is the painted picture.
     * @param picture The picture supplies the spots and the zoom.
     * @param ink The ink is the intent color.
     * @return The summed cover.
     */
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

    /**
     * The method searches four rows above and below the midpoint of house and bird.
     * It returns the pixel closest to the intent color, starting from the field color 121212 hex.
     * A row outside the image is skipped.
     * The method does not change the image.
     *
     * @param image The image is the painted picture.
     * @param picture The picture supplies the spots and the zoom.
     * @param intent The intent color is the color to approach.
     * @return The nearest pixel.
     */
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

    /**
     * The method returns the squared gap of red, green, and blue.
     * The alpha byte is ignored.
     *
     * @param rgb The rgb is the pixel.
     * @param ink The ink is the color to compare.
     * @return The squared distance.
     */
    private static int distance(int rgb, Color ink) {
        int red = ((rgb >> 16) & 0xFF) - ink.getRed();
        int green = ((rgb >> 8) & 0xFF) - ink.getGreen();
        int blue = (rgb & 0xFF) - ink.getBlue();
        return red * red + green * green + blue * blue;
    }

    /**
     * The method returns the low 24 bits of the pixel as hex text.
     * It does not add a leading mark.
     *
     * @param rgb The rgb is the pixel.
     * @return The hex text.
     */
    private static String hex(int rgb) {
        return Integer.toHexString(rgb & 0xFFFFFF);
    }

    /**
     * The method walks seventeen steps across the diagonal from house to bird, centered on the midpoint.
     * It counts a pixel whose channel sits strictly between field red 18 and the intent channel.
     * It also keeps the pixel closest to the intent color.
     * A point outside the image is skipped.
     * The method returns the blend count and then that closest pixel.
     *
     * @param image The image is the painted picture.
     * @param picture The picture supplies the spots and the zoom.
     * @param intent The intent color is the stroke color.
     * @return The blend count and the closest pixel.
     */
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

    /**
     * The method looks along the house centerline for a pixel with a channel above 32 and marks the body when it finds one.
     * It then measures the longest run, just outside the house radius, of pixels with red under 40, green over 140, and blue over 180.
     * The method returns the body flag and that run.
     * It does not read the edge stroke between house and bird.
     *
     * @param image The image is the painted picture.
     * @param picture The picture supplies the house spot, the width, and the zoom.
     * @return The body flag and the selection run.
     */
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

    /**
     * The method writes the nine pixels just outside the house radius as red, green, and blue.
     * It does not assert.
     *
     * @param image The image is the painted picture.
     * @param picture The picture supplies the house spot, the width, and the zoom.
     * @return The pixel text.
     */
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

    /**
     * The method writes the midpoint column from four rows above to four rows below, plus the ink channels.
     * It does not assert.
     *
     * @param image The image is the painted picture.
     * @param picture The picture supplies the spots and the zoom.
     * @param ink The ink is the intent color.
     * @return The column text.
     */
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
     * House is painted at scale 1 in an 800 by 500 plate.
     * The eight-ray silhouette spread is at most 2.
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
     * House and bird share a referent, roof and peak are seated apart, and the plate is painted at zoom 200.
     * The tip run is from 1 through 4 pixels, and the body six rows lower is at least six pixels wider.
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
     * The round house plate is painted at scale 1.25, and the buffer is the user size times the scale.
     * The silhouette spread at that scale is at most 2.5.
     * A supports edge keeps a screen width of 2, and the device cover of that edge is from 1.8 through 3.6.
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

    /**
     * The method builds a picture with one intent, house, seated at 80, 200, and sized 800 by 500.
     * It does not paint and it does not set a zoom.
     *
     * @return The picture.
     */
    private static GraphPicture roundPicture() {
        GraphModel model = new GraphModel("glyph-round");
        model.addIntent("house");
        GraphPane pane = new GraphPane(model);
        pane.forceLayout().seat("house", 80, 200);
        GraphPicture picture = pane.picture();
        picture.setSize(800, 500);
        return picture;
    }

    /**
     * The method samples eight rays around the node, out to half the width plus eight, at the zoom times the device scale.
     * It returns the gap between the farthest and nearest ray that hits ink.
     * It returns -1 when no ray hits ink.
     * It does not paint.
     *
     * @param image The image is the painted plate.
     * @param picture The picture supplies the spot, the width, and the zoom.
     * @param id The id is the node to measure.
     * @param device The device is the extra plate scale.
     * @return The spread, or -1 when the node is missing.
     */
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

    /**
     * The method walks inward from the limit along the angle and returns the distance of the first pixel whose ink kind is above zero.
     * A point outside the image is skipped.
     * It returns 0 when no pixel hits.
     *
     * @param image The image is the painted plate.
     * @param cx The cx is the center x.
     * @param cy The cy is the center y.
     * @param angle The angle is the ray direction in radians.
     * @param limit The limit is the farthest step.
     * @return The radius, or 0 when the ray misses.
     */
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

    /**
     * The method classifies one pixel against field 18, 18, 18.
     * It returns 0 when the channel gap from that field sums to less than 18.
     * It returns 2 when the strongest channel is over 70, and 1 otherwise.
     * It does not read a neighbor.
     *
     * @param rgb The rgb is the pixel.
     * @return The kind.
     */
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

    /**
     * The method returns 0 when the seed is outside the image width or its ink kind is 0.
     * Otherwise it walks left and right while the kind stays above 0 and returns that run.
     * It does not wrap past the image edge.
     *
     * @param image The image is the painted plate.
     * @param y The y is the row.
     * @param around The around value is the seed x.
     * @return The run length.
     */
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

    /**
     * The method sums the same vertical strip as the screen cover, with the zoom multiplied by the device scale.
     * The field red is 18, and each row counts at most 1.
     * A row outside the image, or an ink span under 1, adds nothing.
     *
     * @param image The image is the device plate.
     * @param picture The picture supplies the spots and the zoom.
     * @param ink The ink is the intent color.
     * @param device The device is the extra plate scale.
     * @return The summed cover.
     */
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
/*****************************************************************************************
 * End of Class: GraphEdgeWidthTest.java 122026
 ****************************************************************************************/
