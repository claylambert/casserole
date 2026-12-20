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

package org.casserole.app.ui.ssh;

import static org.junit.jupiter.api.Assertions.assertEquals;

import javax.swing.UIManager;

import org.junit.jupiter.api.Test;

/**
 * The class checks the thumb length in {@link AppleScrollBar}.
 * The handle is forty percent of the pane span.
 * The test does not open a window.
 *
 * @author clayl (2026-11-06)
 */
class AppleScrollBarTest {

    /**
     * The method arranges no objects.
     * The method calls {@link AppleScrollBar#thumbSpan} and reads {@link AppleScrollBar#THUMB_SHARE}.
     * A track of {@code 0} returns {@code 0}.
     * A track of {@code -8} returns {@code 0}.
     * A track of {@code 1} returns {@code 1}.
     * A track of {@code 2} returns {@code 1}.
     * A track of {@code 10} returns {@code 4}.
     * A track of {@code 100} returns {@code 40}.
     * A track of {@code 1000} returns {@code 400}.
     * {@link AppleScrollBar#THUMB_SHARE} equals {@code 0.40f}.
     *
     * @return The method returns nothing.
     */
    @Test
    void theHandleIsFortyPercentOfThePane() {
        assertEquals(0, AppleScrollBar.thumbSpan(0));
        assertEquals(0, AppleScrollBar.thumbSpan(-8));
        assertEquals(1, AppleScrollBar.thumbSpan(1));
        assertEquals(1, AppleScrollBar.thumbSpan(2));
        assertEquals(4, AppleScrollBar.thumbSpan(10));
        assertEquals(40, AppleScrollBar.thumbSpan(100));
        assertEquals(400, AppleScrollBar.thumbSpan(1000));
        assertEquals(0.40f, AppleScrollBar.THUMB_SHARE);
    }

    /**
     * The method reads {@link AppleScrollBar#widePx()} and then calls {@link AppleScrollBar#setWidePx(int)}.
     * The live width starts at {@link AppleScrollBar#BAR_PX}.
     * A width of {@code 22} is stored as {@code 22}.
     * The UI manager key {@code ScrollBar.width} is {@code 22} after that call.
     * A width of {@code 0} is stored as {@code 1}.
     * A width of {@code -3} is stored as {@code 1}.
     * The prior live width is restored when the method ends.
     * The prior UI manager value is restored when the method ends.
     * No window is opened.
     *
     * @return The method returns nothing.
     */
    @Test
    void theWideBarStartsAtThePresentWidth() {
        int prior = AppleScrollBar.widePx();
        Object priorKey = UIManager.get("ScrollBar.width");
        try {
            assertEquals(AppleScrollBar.BAR_PX, prior);
            AppleScrollBar.setWidePx(22);
            assertEquals(22, AppleScrollBar.widePx());
            assertEquals(22, UIManager.getInt("ScrollBar.width"));
            AppleScrollBar.setWidePx(0);
            assertEquals(1, AppleScrollBar.widePx());
            AppleScrollBar.setWidePx(-3);
            assertEquals(1, AppleScrollBar.widePx());
        } finally {
            AppleScrollBar.setWidePx(prior < 1 ? AppleScrollBar.BAR_PX : prior);
            UIManager.put("ScrollBar.width", priorKey);
        }
    }
}
/*****************************************************************************************
 * End of Class: AppleScrollBarTest.java 122026
 ****************************************************************************************/
