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

package org.casserole.format.markdown;

import org.casserole.format.FormatDetector;
import org.commonmark.node.BlockQuote;
import org.commonmark.node.BulletList;
import org.commonmark.node.Code;
import org.commonmark.node.Emphasis;
import org.commonmark.node.FencedCodeBlock;
import org.commonmark.node.Heading;
import org.commonmark.node.HtmlBlock;
import org.commonmark.node.HtmlInline;
import org.commonmark.node.Image;
import org.commonmark.node.IndentedCodeBlock;
import org.commonmark.node.Link;
import org.commonmark.node.Node;
import org.commonmark.node.OrderedList;
import org.commonmark.node.StrongEmphasis;
import org.commonmark.node.ThematicBreak;
import org.commonmark.parser.Parser;

// @aa-sdd L40 aetheris-stage-2-finessing.001.md
/**
 * The {@code MarkdownDetector} type matches a CommonMark reply that carries structure.
 * CommonMark is the markdown dialect this detector parses.
 * A heading, a list, a quote, a fence, a thematic break, an HTML block, emphasis, a code span, a link, or an image is structure.
 * A reply of only plain paragraphs returns {@code false}.
 *
 * @author clayl (2026-08-25)
 */
public class MarkdownDetector implements FormatDetector {

    private final Parser parser;

    /**
     * The constructor builds the default CommonMark parser.
     */
    public MarkdownDetector() {
        this.parser = Parser.builder().build();
    }

    /**
     * The {@code matches} method parses the reply and walks every node.
     * A {@code null} reply or a blank reply returns {@code false}.
     * One structured node returns {@code true}.
     * A document of only paragraphs of text and soft breaks returns {@code false}.
     *
     * @param raw The full assistant text.
     * @return {@code true} when the reply has CommonMark structure this renderer paints.
     */
    @Override
    public boolean matches(String raw) {
        if (raw == null || raw.trim().length() == 0) {
            return false;
        }
        Node doc = parser.parse(raw);
        return containsStructure(doc);
    }

    /**
     * The {@code containsStructure} method walks one node and its descendants.
     * The node itself is tested, then each child.
     *
     * @param node The node to walk.
     * @return {@code true} when a structured node is found.
     */
    private boolean containsStructure(Node node) {
        if (isStructure(node)) {
            return true;
        }
        Node child = node.getFirstChild();
        while (child != null) {
            if (containsStructure(child)) {
                return true;
            }
            child = child.getNext();
        }
        return false;
    }

    /**
     * The {@code isStructure} method reports whether one node is CommonMark structure.
     * A heading, a fence, an indented code block, a quote, a list, a thematic break, an HTML block, raw HTML, emphasis, strong emphasis, a code span, a link, or an image returns {@code true}.
     * Any other node returns {@code false}.
     *
     * @param node The node to test.
     * @return {@code true} when the node is structure.
     */
    private boolean isStructure(Node node) {
        return node instanceof Heading
                || node instanceof FencedCodeBlock
                || node instanceof IndentedCodeBlock
                || node instanceof BlockQuote
                || node instanceof BulletList
                || node instanceof OrderedList
                || node instanceof ThematicBreak
                || node instanceof HtmlBlock
                || node instanceof HtmlInline
                || node instanceof Emphasis
                || node instanceof StrongEmphasis
                || node instanceof Code
                || node instanceof Link
                || node instanceof Image;
    }
}
/*****************************************************************************************
 * End of Class: MarkdownDetector.java 082526
 ****************************************************************************************/
