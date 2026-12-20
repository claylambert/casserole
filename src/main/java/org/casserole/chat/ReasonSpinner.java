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

package org.casserole.chat;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;

import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import javax.swing.Timer;

/**
 * One spinner for a wait.
 * The word is thinking on a canvas send and rendering on a graph walk.
 * The layout keeps the glyph and the word on one row, and the row can go wide.
 * The glyph cycles {@code |}, {@code /}, {@code -}, and {@code \} every {@code 120} milliseconds.
 *
 * @author clayl (2026-11-24)
 */
// @aa-sdd PK-1478 docs/specs/java/org/aetheris/lcarsgraph/lcarsgraph.spec.md
public final class ReasonSpinner extends JPanel {

    /**
     * The clock a host already started.
     * A graph walk does not use this. It passes a millisecond to {@link #startAt(long)}.
     */
    public interface Start {
        /**
         * The method returns the millisecond the wait began.
         * Zero means the clock has not started.
         * The spinner reads the value and does not start the clock.
         *
         * @return the millisecond the wait began, or {@code 0} when the clock has not started
         */
        long startedAtMs();
    }

    private static final Color GLYPH_INK = new Color(0x00FF66);
    private static final Color WORD_INK = new Color(0x00D7FF);

    private final JLabel glyph;
    private final JLabel words;
    private final Timer timer;
    private final String word;
    private final String[] frames = new String[] {"|", "/", "-", "\\"};
    private int frame;
    private long ownStartedAtMs;
    private Start follow;

    /**
     * The constructor builds the glyph, the words, and the timer.
     * A null or blank word is stored as thinking. Any other word is trimmed.
     * The glyph starts as a bar. The words start as the word and {@code 0:00}.
     * The glyph ink is green and the word ink is cyan.
     * The glyph sits on the west and the words fill the rest of the row.
     * The row is fitted to that face.
     * The panel stays hidden until a start method runs.
     * The timer ticks every 120 milliseconds and is not started.
     *
     * @param word the word beside the clock. A blank word is thinking.
     */
    public ReasonSpinner(String word) {
        super(new BorderLayout(6, 0));
        this.word = word == null || word.trim().length() == 0 ? "thinking" : word.trim();
        glyph = new JLabel("|");
        words = new JLabel(this.word + " 0:00");
        glyph.setHorizontalAlignment(SwingConstants.CENTER);
        words.setHorizontalAlignment(SwingConstants.LEFT);
        glyph.setForeground(GLYPH_INK);
        words.setForeground(WORD_INK);
        add(glyph, BorderLayout.WEST);
        add(words, BorderLayout.CENTER);
        fit();
        setVisible(false);
        timer = new Timer(120, new ActionListener() {
            /**
             * The method paints the next frame.
             * The event is not read.
             * The timer keeps running.
             *
             * @param event The event is the timer tick.
             */
            @Override
            public void actionPerformed(ActionEvent event) {
                paintFrame();
            }
        });
    }

    /**
     * The method keeps the glyph and the word on one row at the new face.
     * The panel face is set first.
     * A null glyph, a null word label, or a null face returns after that set.
     * Otherwise both labels take the face and the row is fitted.
     * The row can go wide.
     * The timer and the clock stay.
     *
     * @param font the face. A null face is stored on the panel and does not change the labels.
     */
    @Override
    public void setFont(Font font) {
        super.setFont(font);
        if (glyph == null || words == null || font == null) {
            return;
        }
        glyph.setFont(font);
        words.setFont(font);
        fit();
    }

    /**
     * The method returns the glyph label.
     * The same label is returned. It is not copied.
     * The text, the font, and the visibility stay.
     *
     * @return the glyph label, so a host can apply its theme
     */
    public JLabel glyphLabel() {
        return glyph;
    }

    /**
     * The method returns the words label.
     * The same label is returned. It is not copied.
     * The text, the font, and the visibility stay.
     *
     * @return the words label, so a host can apply its theme
     */
    public JLabel wordsLabel() {
        return words;
    }

    /**
     * The method shows the spinner on a clock the host already started.
     * A timer that is already running returns without a reset.
     * Otherwise the followed clock is stored and this spinner's start is cleared.
     * The frame index is set to zero, the panel is shown, and one frame is painted.
     * The timer is started and the panel is revalidated.
     * The stored word stays.
     *
     * @param start the clock. A null clock formats as zero.
     */
    public void startSpin(Start start) {
        if (timer.isRunning()) {
            return;
        }
        follow = start;
        ownStartedAtMs = 0L;
        frame = 0;
        setVisible(true);
        paintFrame();
        timer.start();
        revalidate();
    }

    /**
     * The method shows the spinner on a clock for this wait.
     * The followed clock is cleared and this start is stored.
     * The frame index is set to zero, the panel is shown, and one frame is painted.
     * A timer that is already running keeps running and takes the new start.
     * A timer that is stopped is started.
     * The panel is revalidated.
     * The stored word stays.
     *
     * @param startedAtMs the {@link System#currentTimeMillis()} value for this wait
     */
    public void startAt(long startedAtMs) {
        follow = null;
        ownStartedAtMs = startedAtMs;
        frame = 0;
        setVisible(true);
        paintFrame();
        if (!timer.isRunning()) {
            timer.start();
        }
        revalidate();
    }

    /**
     * The method paints the glyph and the word for this frame.
     * The clock is the followed start, or this spinner's start when nothing is followed.
     * The glyph and the word take their ink.
     * The glyph shows the frame at the current index.
     * The word shows the stored word and the formatted clock.
     * The frame index then advances.
     * The row is fitted and the panel is repainted.
     * The timer and the start clocks stay.
     */
    private void paintFrame() { // @aa-sdd PK-1221 docs/specs/java/org/aetheris/swing/swing.spec.md
        long at = follow == null ? ownStartedAtMs : follow.startedAtMs();
        glyph.setForeground(GLYPH_INK);
        words.setForeground(WORD_INK);
        glyph.setText(frames[frame % frames.length]);
        words.setText(word + " " + ThinkingClock.format(at));
        frame++;
        fit();
        repaint();
    }

    /**
     * The method sizes the glyph and the word to one row of the current face.
     * A null glyph, a null word label, or a null word face returns.
     * An empty word line is measured as the stored word and {@code 0:00}.
     * The word width is the measured text plus 4, and the word can still grow wider.
     * The glyph width is the widest frame, at least the width of M, plus 2.
     * The row height is the face height, and at least 1.
     * The row can go wide. The height stays one line.
     * The painted text stays.
     */
    private void fit() { // @aa-sdd PK-91 docs/specs/java/org/aetheris/swing/swing.spec.md
        if (glyph == null || words == null) {
            return;
        }
        Font font = words.getFont();
        if (font == null) {
            return;
        }
        FontMetrics metrics = words.getFontMetrics(font);
        String shown = words.getText();
        if (shown == null || shown.length() == 0) {
            shown = word + " 0:00";
        }
        int high = metrics.getHeight();
        if (high < 1) {
            high = 1;
        }
        int wordsWide = metrics.stringWidth(shown) + 4;
        if (wordsWide < 1) {
            wordsWide = 1;
        }
        Dimension wordsBox = new Dimension(wordsWide, high);
        words.setPreferredSize(wordsBox);
        words.setMinimumSize(wordsBox);
        words.setMaximumSize(new Dimension(Integer.MAX_VALUE, high));
        Font glyphFont = glyph.getFont() == null ? font : glyph.getFont();
        FontMetrics glyphMetrics = glyph.getFontMetrics(glyphFont);
        int box = glyphMetrics.charWidth('M');
        for (int i = 0; i < frames.length; i++) {
            int wide = glyphMetrics.stringWidth(frames[i]);
            if (wide > box) {
                box = wide;
            }
        }
        Dimension fixed = new Dimension(box + 2, high);
        glyph.setPreferredSize(fixed);
        glyph.setMinimumSize(fixed);
        glyph.setMaximumSize(fixed);
        Dimension self = new Dimension(fixed.width + 6 + wordsWide, high);
        setPreferredSize(self);
        setMinimumSize(self);
        setMaximumSize(new Dimension(Integer.MAX_VALUE, high));
    }

    /**
     * The method hides the spinner and clears its clock.
     * The own start is set to zero and the followed clock is cleared.
     * The timer is stopped.
     * The glyph text and the word text are cleared.
     * The panel is hidden and revalidated.
     * The frame index stays.
     * The stored word stays.
     */
    public void stopSpin() {
        ownStartedAtMs = 0L;
        follow = null;
        timer.stop();
        glyph.setText("");
        words.setText("");
        setVisible(false);
        revalidate();
    }
}
/*****************************************************************************************
 * End of Class: ReasonSpinner.java 122026
 ****************************************************************************************/
