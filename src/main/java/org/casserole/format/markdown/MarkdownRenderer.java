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

import java.util.ArrayList;
import java.util.List;

import org.casserole.format.FormatContext;
import org.casserole.format.FormatRenderer;
import org.casserole.format.FormatResult;
import org.casserole.format.table.TableDetector;
import org.casserole.format.table.TableModel;
import org.commonmark.node.BlockQuote;
import org.commonmark.node.BulletList;
import org.commonmark.node.Code;
import org.commonmark.node.Emphasis;
import org.commonmark.node.FencedCodeBlock;
import org.commonmark.node.HardLineBreak;
import org.commonmark.node.Heading;
import org.commonmark.node.HtmlBlock;
import org.commonmark.node.HtmlInline;
import org.commonmark.node.Image;
import org.commonmark.node.IndentedCodeBlock;
import org.commonmark.node.Link;
import org.commonmark.node.LinkReferenceDefinition;
import org.commonmark.node.ListBlock;
import org.commonmark.node.ListItem;
import org.commonmark.node.Node;
import org.commonmark.node.OrderedList;
import org.commonmark.node.Paragraph;
import org.commonmark.node.SoftLineBreak;
import org.commonmark.node.SourceSpan;
import org.commonmark.node.StrongEmphasis;
import org.commonmark.node.Text;
import org.commonmark.node.ThematicBreak;
import org.commonmark.parser.IncludeSourceSpans;
import org.commonmark.parser.Parser;

// @aa-sdd L40 aetheris-stage-2-finessing.001.md
/**
 * The {@code MarkdownRenderer} type paints a CommonMark reply as VT100 inside one orange box.
 * CommonMark is the markdown dialect this renderer parses.
 * VT100 is the terminal control set the chat shell paints with.
 * The frame is light box-drawing in {@code #FF6600}.
 * A pipe table inside a paragraph is drawn as a sapphire grid.
 * Each column is a share of the view width of this turn.
 * A table that fits keeps its content width. A wider table shrinks to fit, and the cell text wraps at that width.
 * The frame stays {@code #FF6600}. The grid is {@code #2E86FF}.
 * The result is painted once. A later resize does not call this type again.
 * An indented code block wears the same soft gray as a fence.
 * A task box at the start of a list item paints one square. An alert at the start of a quote paints the bare word.
 * A markdown grid reads alignment from the separator. A left column keeps its pad on the right.
 * Body color is off, because the paint carries its own SGR sequences.
 * SGR is the select-graphic-rendition sequence that sets terminal color.
 *
 * @author clayl (2026-08-25)
 */
public class MarkdownRenderer implements FormatRenderer {

    private static final String ORANGE = "\u001B[38;2;255;102;0m";
    private static final String SAPPHIRE = "\u001B[38;2;46;134;255m";
    private static final String YELLOW = "\u001B[93m";
    private static final String RESET = "\u001B[0m";
    private static final String BOLD = "\u001B[1m";
    private static final String ITALIC = "\u001B[3m";
    private static final String BOLD_ITALIC = "\u001B[1;3m";
    private static final String UNDERLINE = "\u001B[4m";
    private static final String DIM = "\u001B[90m";
    private static final String SOFT = "\u001B[38;5;250m";
    private static final String PURPLE = "\u001B[35m";
    private static final String OSC_OPEN = "\u001B]8;;";
    private static final char BEL = 0x07;
    private static final int YELLOW_BIT = 1;
    private static final int BOLD_BIT = 2;
    private static final int ITALIC_BIT = 4;
    private static final int UNDER_BIT = 8;
    private static final int CODE_BIT = 16;
    private static final int DIM_BIT = 32;
    private static final int ALIGN_LEFT = 0;
    private static final int ALIGN_RIGHT = 1;
    private static final int ALIGN_CENTER = 2;

    private final Parser parser;
    private String source;

    /**
     * The constructor builds the CommonMark parser with block source spans.
     * A block source span is the slice of the reply a block was parsed from.
     * Those spans let a paragraph be read again as pipe rows.
     */
    public MarkdownRenderer() {
        this.parser = Parser.builder().includeSourceSpans(IncludeSourceSpans.BLOCKS).build();
        this.source = "";
    }

    /**
     * The {@code render} method parses the reply, paints the blocks, and closes them in one frame.
     * If {@code ctx} is {@code null}, the column width is {@code 80}.
     * Otherwise the column width is {@link FormatContext#getColumns}.
     * The inner width is that column width minus 4, and a value below 8 becomes 8.
     * The returned result has body color off.
     *
     * @param raw The original assistant text.
     * @param ctx The render settings, or {@code null} to paint at {@code 80} columns.
     * @return The framed VT100 text.
     */
    @Override
    public FormatResult render(String raw, FormatContext ctx) {
        int columns = ctx == null ? 80 : ctx.getColumns();
        int inner = columns - 4;
        if (inner < 8) {
            inner = 8;
        }
        String source = raw == null ? "" : raw;
        this.source = source;
        Node doc = parser.parse(source);
        StringBuilder body = new StringBuilder();
        Node child = doc.getFirstChild();
        while (child != null) {
            emitBlock(child, body, inner, 0, 0);
            child = child.getNext();
        }
        return new FormatResult(frame(body.toString(), columns), false);
    }

    /**
     * The {@code emitBlock} method writes one block and a following blank line.
     * A link reference definition writes nothing.
     * A heading, a paragraph, a quote, a list, a fence, an indented code block, an HTML block, or a thematic break writes its paint and then a blank line.
     * A block this method does not name walks its children.
     *
     * @param node The block to write.
     * @param out The destination.
     * @param inner The inner width inside the frame.
     * @param listDepth The number of enclosing lists.
     * @param quoteDepth The number of enclosing quotes.
     */
    private void emitBlock(Node node, StringBuilder out, int inner, int listDepth, int quoteDepth) { // @aa-sdd PK-1408 docs/specs/java/org/casserole/format/markdown/markdown.spec.md
        if (node instanceof LinkReferenceDefinition) {
            return;
        }
        if (node instanceof Heading) {
            emitHeading((Heading) node, out, inner);
            out.append('\n');
            return;
        }
        if (node instanceof Paragraph) {
            emitParagraph(node, out, inner);
            out.append('\n');
            return;
        }
        if (node instanceof ThematicBreak) {
            out.append(DIM);
            out.append(repeat('\u2500', inner));
            out.append(RESET);
            out.append('\n');
            out.append('\n');
            return;
        }
        if (node instanceof FencedCodeBlock) {
            emitFence((FencedCodeBlock) node, out);
            out.append('\n');
            return;
        }
        if (node instanceof IndentedCodeBlock) {
            emitLiteral(((IndentedCodeBlock) node).getLiteral(), out, SOFT);
            out.append('\n');
            return;
        }
        if (node instanceof HtmlBlock) {
            emitLiteral(((HtmlBlock) node).getLiteral(), out, DIM);
            out.append('\n');
            return;
        }
        if (node instanceof BlockQuote) {
            emitQuote((BlockQuote) node, out, inner, listDepth, quoteDepth + 1);
            out.append('\n');
            return;
        }
        if (node instanceof BulletList || node instanceof OrderedList) {
            emitList((ListBlock) node, out, inner, listDepth);
            out.append('\n');
            return;
        }
        Node child = node.getFirstChild();
        while (child != null) {
            emitBlock(child, out, inner, listDepth, quoteDepth);
            child = child.getNext();
        }
    }

    /**
     * The {@code emitParagraph} method writes one paragraph.
     * When the paragraph source is a pipe table, the method draws the grid and does not also wrap the pipes.
     * Otherwise the paragraph keeps the wrapped prose paint.
     * A list item's first paragraph may peel a leading task box into one square.
     * A quote's first paragraph may peel a leading alert into the bare word.
     * The node is not changed.
     *
     * @param node The paragraph.
     * @param out The destination.
     * @param inner The inner width inside the frame.
     */
    private void emitParagraph(Node node, StringBuilder out, int inner) {
        String block = blockSource(node);
        TableModel model = TableDetector.parse(block);
        if (model != null) {
            emitGrid(model, out, inner, block);
            return;
        }
        emitStyled(paragraphPieces(node), out, inner);
    }

    /**
     * The {@code paragraphPieces} method collects one paragraph.
     * A task box is considered only when this paragraph is the first child of a list item.
     * An alert is considered only when this paragraph is the first child of a quote.
     * Any other paragraph keeps the ordinary inline walk.
     *
     * @param node The paragraph.
     * @return The pieces, in order.
     */
    private List<Piece> paragraphPieces(Node node) {
        Node parent = node.getParent();
        if (parent instanceof ListItem && parent.getFirstChild() == node) {
            List<Piece> task = taskPieces(node);
            if (task != null) {
                return task;
            }
        }
        if (parent instanceof BlockQuote && parent.getFirstChild() == node) {
            List<Piece> alert = alertPieces(node);
            if (alert != null) {
                return alert;
            }
        }
        return collectInlines(node, YELLOW_BIT, null);
    }

    /**
     * The {@code taskPieces} method peels a leading {@code [ ]}, {@code [x]}, or {@code [X]}.
     * The first child must be text. The character after the token is a space or the end.
     * An open box is one dim white square. A checked box is one bold bright-yellow black square.
     * A space follows the square when any text remains. The method returns {@code null} when the paragraph does not match.
     *
     * @param paragraph The list item's first paragraph.
     * @return The peeled pieces, or {@code null}.
     */
    private List<Piece> taskPieces(Node paragraph) {
        Node first = paragraph.getFirstChild();
        if (!(first instanceof Text)) {
            return null;
        }
        String literal = ((Text) first).getLiteral();
        int cut = taskCut(literal);
        if (cut == 0) {
            return null;
        }
        char mid = literal.charAt(1);
        boolean checked = mid == 'x' || mid == 'X';
        ArrayList<Piece> pieces = new ArrayList<Piece>();
        if (checked) {
            pieces.add(Piece.word("\u25A0", BOLD + YELLOW, RESET));
        } else {
            pieces.add(Piece.word("\u25A1", DIM, RESET));
        }
        String rest = literal.substring(cut);
        if (rest.length() > 0 || first.getNext() != null) {
            pieces.add(Piece.space(openFor(YELLOW_BIT, null), closeFor(null)));
        }
        if (rest.length() > 0) {
            appendText(rest, pieces, YELLOW_BIT, null);
        }
        pieces.addAll(collectFrom(first.getNext(), YELLOW_BIT, null));
        return pieces;
    }

    /**
     * The {@code taskCut} method measures a leading task token.
     * A match of the token alone returns 3. A match with the following space returns 4.
     * Any other literal returns 0.
     *
     * @param literal The first text of the paragraph.
     * @return The number of characters to peel.
     */
    private int taskCut(String literal) {
        if (literal == null || literal.length() < 3) {
            return 0;
        }
        if (literal.charAt(0) != '[') {
            return 0;
        }
        char mid = literal.charAt(1);
        if (mid != ' ' && mid != 'x' && mid != 'X') {
            return 0;
        }
        if (literal.charAt(2) != ']') {
            return 0;
        }
        if (literal.length() == 3) {
            return 3;
        }
        if (literal.charAt(3) == ' ') {
            return 4;
        }
        return 0;
    }

    /**
     * The {@code alertPieces} method peels a leading GitHub alert token.
     * The five words are NOTE, TIP, IMPORTANT, WARNING, and CAUTION.
     * NOTE, TIP, and IMPORTANT are bold bright yellow. WARNING and CAUTION are bold orange.
     * The method returns {@code null} when the paragraph does not match.
     *
     * @param paragraph The quote's first paragraph.
     * @return The peeled pieces, or {@code null}.
     */
    private List<Piece> alertPieces(Node paragraph) {
        Node first = paragraph.getFirstChild();
        if (!(first instanceof Text)) {
            return null;
        }
        String literal = ((Text) first).getLiteral();
        String word = alertWord(literal);
        int cut = alertCut(literal, word);
        if (cut == 0) {
            return null;
        }
        boolean warn = "WARNING".equals(word) || "CAUTION".equals(word);
        String open = warn ? BOLD + ORANGE : BOLD + YELLOW;
        ArrayList<Piece> pieces = new ArrayList<Piece>();
        pieces.add(Piece.word(word, open, RESET));
        String rest = literal.substring(cut);
        if (rest.length() > 0 || first.getNext() != null) {
            pieces.add(Piece.space(openFor(YELLOW_BIT, null), closeFor(null)));
        }
        if (rest.length() > 0) {
            appendText(rest, pieces, YELLOW_BIT, null);
        }
        pieces.addAll(collectFrom(first.getNext(), YELLOW_BIT, null));
        return pieces;
    }

    /**
     * The {@code alertWord} method reads the word inside a leading {@code [!...] } token.
     * The compare ignores case. The painted word is the uppercase name.
     *
     * @param literal The first text of the paragraph.
     * @return The word, or {@code null} when the token is not one of the five alerts.
     */
    private String alertWord(String literal) {
        if (literal == null || literal.length() < 4) {
            return null;
        }
        if (literal.charAt(0) != '[' || literal.charAt(1) != '!') {
            return null;
        }
        int close = literal.indexOf(']');
        if (close < 3) {
            return null;
        }
        String raw = literal.substring(2, close);
        if (raw.equalsIgnoreCase("NOTE")) {
            return "NOTE";
        }
        if (raw.equalsIgnoreCase("TIP")) {
            return "TIP";
        }
        if (raw.equalsIgnoreCase("IMPORTANT")) {
            return "IMPORTANT";
        }
        if (raw.equalsIgnoreCase("WARNING")) {
            return "WARNING";
        }
        if (raw.equalsIgnoreCase("CAUTION")) {
            return "CAUTION";
        }
        return null;
    }

    /**
     * The {@code alertCut} method measures a leading alert token.
     * The character after the closing bracket is a space or the end.
     * A match of the token alone returns the index after the bracket. A match with the following space returns one past that space.
     *
     * @param literal The first text of the paragraph.
     * @param word The alert word, or {@code null}.
     * @return The number of characters to peel, or 0.
     */
    private int alertCut(String literal, String word) {
        if (word == null || literal == null) {
            return 0;
        }
        int close = literal.indexOf(']');
        if (close < 0) {
            return 0;
        }
        int cut = close + 1;
        if (literal.length() == cut) {
            return cut;
        }
        if (literal.charAt(cut) == ' ') {
            return cut + 1;
        }
        return 0;
    }

    /**
     * The {@code blockSource} method joins the block source spans of one node.
     * Each span is one line of the original reply and does not include the line feed.
     * The lines are joined with a line feed.
     * An empty span list, or a span that falls outside the reply, returns an empty string.
     *
     * @param node The block.
     * @return The joined source, or an empty string when the spans cannot be read.
     */
    private String blockSource(Node node) {
        List<SourceSpan> spans = node.getSourceSpans();
        if (spans == null || spans.isEmpty() || source == null) {
            return "";
        }
        StringBuilder joined = new StringBuilder();
        int i = 0;
        while (i < spans.size()) {
            SourceSpan span = spans.get(i);
            int start = span.getInputIndex();
            int length = span.getLength();
            if (start < 0 || length < 0 || start > source.length() || length > source.length() - start) {
                return "";
            }
            if (i > 0) {
                joined.append('\n');
            }
            joined.append(source, start, start + length);
            i++;
        }
        return joined.toString();
    }

    /**
     * The {@code emitGrid} method draws one pipe table inside the reply frame.
     * The rules use the box-drawing corners, bars, and junctions.
     * The ink is {@code #2E86FF}.
     * Each column's natural width is the widest visible cell in that column, and a width below 1 is stored as 1.
     * When those widths already fit the inner width, they stay.
     * When they overflow, each column takes a share of the content budget in proportion to its natural width.
     * Overflowing cell text wraps at that share. The separator row is the rule under the header and is not painted as text.
     * Alignment is read from that separator. A left column keeps the pad on the right. A right column pads first. A center column splits the pad, and an odd space stays on the right.
     *
     * @param model The parsed table.
     * @param out The destination.
     * @param inner The inner width the grid must fit.
     * @param block The paragraph source the detector already accepted.
     */
    private void emitGrid(TableModel model, StringBuilder out, int inner, String block) {
        List<String> header = model.getHeader();
        List<List<String>> rows = model.getRows();
        int cols = header.size();
        int[] align = readAlign(block, cols);
        int[] natural = new int[cols];
        String[] headerPaint = new String[cols];
        String[][] rowPaint = new String[rows.size()][cols];
        ArrayList<List<Piece>> headerPieces = new ArrayList<List<Piece>>();
        ArrayList<List<List<Piece>>> rowPieces = new ArrayList<List<List<Piece>>>();
        int c = 0;
        while (c < cols) {
            List<Piece> pieces = cellPieces(header.get(c), YELLOW_BIT | BOLD_BIT);
            headerPieces.add(pieces);
            headerPaint[c] = paintPieces(pieces);
            int width = visibleWidth(headerPaint[c]);
            if (width < 1) {
                width = 1;
            }
            natural[c] = width;
            c++;
        }
        int r = 0;
        while (r < rows.size()) {
            List<String> row = rows.get(r);
            ArrayList<List<Piece>> one = new ArrayList<List<Piece>>();
            c = 0;
            while (c < cols) {
                String cell = "";
                if (row != null && c < row.size()) {
                    cell = row.get(c);
                }
                List<Piece> pieces = cellPieces(cell, YELLOW_BIT);
                one.add(pieces);
                rowPaint[r][c] = paintPieces(pieces);
                int width = visibleWidth(rowPaint[r][c]);
                if (width < 1) {
                    width = 1;
                }
                if (width > natural[c]) {
                    natural[c] = width;
                }
                c++;
            }
            rowPieces.add(one);
            r++;
        }
        int[] widths = fitWidths(natural, inner);
        boolean same = true;
        c = 0;
        while (c < cols) {
            if (widths[c] != natural[c]) {
                same = false;
            }
            c++;
        }
        emitRule(out, widths, '\u250C', '\u252C', '\u2510');
        if (same) {
            emitCells(out, headerPaint, widths, align);
        } else {
            emitWrapped(out, headerPieces, widths, align);
        }
        emitRule(out, widths, '\u251C', '\u253C', '\u2524');
        r = 0;
        while (r < rows.size()) {
            if (same) {
                emitCells(out, rowPaint[r], widths, align);
            } else {
                emitWrapped(out, rowPieces.get(r), widths, align);
            }
            r++;
        }
        emitRule(out, widths, '\u2514', '\u2534', '\u2518');
    }

    /**
     * The {@code fitWidths} method gives each column a width inside the inner budget.
     * Chrome is 1 plus 3 times the column count.
     * The budget is the inner width minus that chrome, and a budget below the column count becomes the column count.
     * When the natural widths already sum to the budget or less, they are copied through.
     * Otherwise each column receives a whole-cell share of the budget in proportion to its natural width, and at least 1.
     * The shares sum to the budget.
     *
     * @param natural The natural visible width of each column.
     * @param inner The inner width the grid must fit.
     * @return The column widths to draw.
     */
    private int[] fitWidths(int[] natural, int inner) {
        int count = natural.length;
        int[] widths = new int[count];
        int chrome = 1 + (3 * count);
        int budget = inner - chrome;
        if (budget < count) {
            budget = count;
        }
        int sum = 0;
        int c = 0;
        while (c < count) {
            sum += natural[c];
            c++;
        }
        if (sum <= budget) {
            c = 0;
            while (c < count) {
                widths[c] = natural[c];
                c++;
            }
            return widths;
        }
        int[] remainder = new int[count];
        int given = 0;
        c = 0;
        while (c < count) {
            long prod = (long) natural[c] * (long) budget;
            int share = (int) (prod / sum);
            int rem = (int) (prod % sum);
            if (share < 1) {
                share = 1;
                rem = 0;
            }
            widths[c] = share;
            remainder[c] = rem;
            given += share;
            c++;
        }
        while (given > budget) {
            int pick = -1;
            int best = 1;
            c = 0;
            while (c < count) {
                if (widths[c] > best) {
                    best = widths[c];
                    pick = c;
                }
                c++;
            }
            if (pick < 0) {
                break;
            }
            widths[pick] = widths[pick] - 1;
            given--;
        }
        while (given < budget) {
            int pick = 0;
            int bestRem = -1;
            int bestNat = -1;
            c = 0;
            while (c < count) {
                if (remainder[c] > bestRem || (remainder[c] == bestRem && natural[c] > bestNat)) {
                    bestRem = remainder[c];
                    bestNat = natural[c];
                    pick = c;
                }
                c++;
            }
            widths[pick] = widths[pick] + 1;
            remainder[pick] = -1;
            given++;
        }
        return widths;
    }

    /**
     * The {@code emitWrapped} method writes one logical row across as many grid lines as its tallest cell.
     * A shorter cell pads with a blank line of the same column width.
     * The bars continue. No junction is written between those lines.
     *
     * @param out The destination.
     * @param cells The styled pieces of each cell.
     * @param widths The column widths.
     * @param align The alignment of each column.
     */
    private void emitWrapped(StringBuilder out, List<List<Piece>> cells, int[] widths, int[] align) {
        ArrayList<List<String>> wrapped = new ArrayList<List<String>>();
        int height = 1;
        int c = 0;
        while (c < widths.length) {
            List<String> lines = wrapPieces(cells.get(c), widths[c]);
            wrapped.add(lines);
            if (lines.size() > height) {
                height = lines.size();
            }
            c++;
        }
        int line = 0;
        while (line < height) {
            String[] slice = new String[widths.length];
            c = 0;
            while (c < widths.length) {
                List<String> lines = wrapped.get(c);
                if (line < lines.size()) {
                    slice[c] = lines.get(line);
                } else {
                    slice[c] = "";
                }
                c++;
            }
            emitCells(out, slice, widths, align);
            line++;
        }
    }

    /**
     * The {@code wrapPieces} method wraps styled pieces to a visible width.
     * A space stays on the line when the column is already past zero and still inside the width.
     * A word that does not fit moves whole to the next line.
     * A word longer than the width is split on code points.
     * Each fragment keeps its own open sequence and close sequence.
     *
     * @param pieces The styled pieces, in order.
     * @param width The visible wrap width.
     * @return One painted line per wrapped row. The list holds at least one line.
     */
    private List<String> wrapPieces(List<Piece> pieces, int width) {
        int use = width < 1 ? 1 : width;
        ArrayList<String> lines = new ArrayList<String>();
        StringBuilder line = new StringBuilder();
        int col = 0;
        int i = 0;
        while (i < pieces.size()) {
            Piece piece = pieces.get(i);
            if (piece.hard || piece.space) {
                if (col > 0 && col < use) {
                    if (piece.hard) {
                        line.append(' ');
                    } else {
                        line.append(piece.open);
                        line.append(' ');
                        line.append(piece.close);
                    }
                    col++;
                }
                i++;
                continue;
            }
            int len = piece.visible.codePointCount(0, piece.visible.length());
            if (col > 0 && col + len > use) {
                lines.add(line.toString());
                line.setLength(0);
                col = 0;
            }
            if (len > use && col == 0) {
                int at = 0;
                int taken = 0;
                int placed = 0;
                while (taken < len) {
                    int take = len - taken;
                    if (take > use) {
                        take = use;
                    }
                    int end = piece.visible.offsetByCodePoints(at, take);
                    line.append(piece.open);
                    line.append(piece.visible, at, end);
                    line.append(piece.close);
                    at = end;
                    taken += take;
                    placed = take;
                    if (taken < len) {
                        lines.add(line.toString());
                        line.setLength(0);
                    }
                }
                col = placed;
                i++;
                continue;
            }
            line.append(piece.open);
            line.append(piece.visible);
            line.append(piece.close);
            col += len;
            i++;
        }
        lines.add(line.toString());
        return lines;
    }

    /**
     * The {@code emitRule} method writes one horizontal rule of the grid.
     * Each column contributes a run of {@code ─} whose count is the column width plus 2.
     * The plus 2 is the space before the cell and the space after the cell.
     * A junction is written between those runs.
     *
     * @param out The destination.
     * @param widths The column widths.
     * @param left The left corner or tee.
     * @param mid The junction between columns.
     * @param right The right corner or tee.
     */
    private void emitRule(StringBuilder out, int[] widths, char left, char mid, char right) {
        out.append(SAPPHIRE);
        out.append(left);
        int c = 0;
        while (c < widths.length) {
            if (c > 0) {
                out.append(mid);
            }
            out.append(repeat('\u2500', widths[c] + 2));
            c++;
        }
        out.append(right);
        out.append(RESET);
        out.append('\n');
    }

    /**
     * The {@code emitCells} method writes one row of cells.
     * Each cell is a sapphire bar, a reset, one space, the painted cell, pad spaces, and one space.
     * A left column writes the text and then the pad. A right column writes the pad and then the text.
     * A center column splits the pad, and an odd leftover space goes on the right.
     * The pad spaces bring the visible width of the cell to the column width.
     * The row ends with a sapphire bar.
     *
     * @param out The destination.
     * @param cells The painted cells.
     * @param widths The column widths.
     * @param align The alignment of each column.
     */
    private void emitCells(StringBuilder out, String[] cells, int[] widths, int[] align) {
        int c = 0;
        while (c < cells.length) {
            out.append(SAPPHIRE);
            out.append('\u2502');
            out.append(RESET);
            out.append(' ');
            String painted = cells[c] == null ? "" : cells[c];
            int pad = widths[c] - visibleWidth(painted);
            if (pad < 0) {
                pad = 0;
            }
            int leftPad = 0;
            int rightPad = pad;
            int how = ALIGN_LEFT;
            if (align != null && c < align.length) {
                how = align[c];
            }
            if (how == ALIGN_RIGHT) {
                leftPad = pad;
                rightPad = 0;
            } else if (how == ALIGN_CENTER) {
                leftPad = pad / 2;
                rightPad = pad - leftPad;
            }
            out.append(repeat(' ', leftPad));
            out.append(painted);
            out.append(repeat(' ', rightPad));
            out.append(' ');
            c++;
        }
        out.append(SAPPHIRE);
        out.append('\u2502');
        out.append(RESET);
        out.append('\n');
    }

    /**
     * The {@code readAlign} method reads one alignment per column from a separator the detector already accepted.
     * A cell that starts and ends with a colon is center. A cell that ends with a colon and does not start with a colon is right.
     * Every other cell is left. A mismatch leaves every column left.
     *
     * @param block The paragraph source.
     * @param cols The header width.
     * @return The alignment of each column. {@code 0} is left, {@code 1} is right, and {@code 2} is center.
     */
    private int[] readAlign(String block, int cols) {
        int[] align = new int[cols];
        if (block == null || cols < 1) {
            return align;
        }
        String[] lines = block.replace("\r\n", "\n").replace('\r', '\n').split("\n", -1);
        ArrayList<String> nonempty = new ArrayList<String>();
        int i = 0;
        while (i < lines.length) {
            if (lines[i].trim().length() > 0) {
                nonempty.add(lines[i].trim());
            }
            i++;
        }
        int sep = -1;
        i = 0;
        while (i < nonempty.size()) {
            if (isSepLine(nonempty.get(i))) {
                sep = i;
                break;
            }
            i++;
        }
        if (sep < 1) {
            return align;
        }
        List<String> cells = splitCells(nonempty.get(sep));
        if (cells.size() != cols) {
            return align;
        }
        int c = 0;
        while (c < cols) {
            align[c] = alignOf(cells.get(c));
            c++;
        }
        return align;
    }

    /**
     * The {@code alignOf} method classifies one trimmed separator cell.
     * Only the first character and the last character matter.
     *
     * @param cell The separator cell.
     * @return Left, right, or center.
     */
    private int alignOf(String cell) {
        String c = cell == null ? "" : cell.trim();
        if (c.length() == 0) {
            return ALIGN_LEFT;
        }
        boolean start = c.charAt(0) == ':';
        boolean end = c.charAt(c.length() - 1) == ':';
        if (start && end) {
            return ALIGN_CENTER;
        }
        if (end && !start) {
            return ALIGN_RIGHT;
        }
        return ALIGN_LEFT;
    }

    /**
     * The {@code isSepLine} method tests one trimmed line as a pipe-table separator.
     * Each cell may contain only a dash and a colon, and each cell must contain one dash.
     *
     * @param line The trimmed line.
     * @return {@code true} when every cell is a separator cell.
     */
    private boolean isSepLine(String line) {
        List<String> cells = splitCells(line);
        if (cells.size() < 1) {
            return false;
        }
        int i = 0;
        while (i < cells.size()) {
            String c = cells.get(i).trim();
            if (c.length() == 0) {
                return false;
            }
            int dash = 0;
            int p = 0;
            while (p < c.length()) {
                char ch = c.charAt(p);
                if (ch != '-' && ch != ':') {
                    return false;
                }
                if (ch == '-') {
                    dash++;
                }
                p++;
            }
            if (dash < 1) {
                return false;
            }
            i++;
        }
        return true;
    }

    /**
     * The {@code splitCells} method splits one pipe row into trimmed cells.
     * A leading vertical bar is not a cell. A trailing vertical bar is not a cell.
     *
     * @param line The row text.
     * @return The cells, in order.
     */
    private List<String> splitCells(String line) {
        ArrayList<String> cells = new ArrayList<String>();
        String t = line == null ? "" : line.trim();
        int start = 0;
        if (t.startsWith("|")) {
            start = 1;
        }
        int end = t.length();
        if (t.endsWith("|") && end > start) {
            end--;
        }
        int i = start;
        StringBuilder cur = new StringBuilder();
        while (i < end) {
            char ch = t.charAt(i);
            if (ch == '|') {
                cells.add(cur.toString().trim());
                cur.setLength(0);
            } else {
                cur.append(ch);
            }
            i++;
        }
        cells.add(cur.toString().trim());
        return cells;
    }

    /**
     * The {@code paintPieces} method writes styled pieces onto one line.
     *
     * @param pieces The pieces, in order.
     * @return The painted line, with no line feed.
     */
    private String paintPieces(List<Piece> pieces) {
        StringBuilder painted = new StringBuilder();
        appendPieces(painted, pieces);
        return painted.toString();
    }

    /**
     * The {@code cellPieces} method reads one cell as CommonMark pieces.
     * A soft break and a hard break stay pieces, so a later wrap can break on them.
     * Two paragraphs in one cell are joined by a space.
     * When the parse yields no paragraph, the raw cell text is one run in the same style.
     *
     * @param cellText The cell source.
     * @param style The style bits for the cell.
     * @return The pieces, in order.
     */
    private List<Piece> cellPieces(String cellText, int style) {
        String text = cellText == null ? "" : cellText;
        Node doc = parser.parse(text);
        ArrayList<Piece> pieces = new ArrayList<Piece>();
        Node child = doc.getFirstChild();
        boolean wrote = false;
        while (child != null) {
            if (child instanceof Paragraph) {
                if (wrote) {
                    pieces.add(Piece.space("", ""));
                }
                pieces.addAll(collectInlines(child, style, null));
                wrote = true;
            }
            child = child.getNext();
        }
        if (!wrote) {
            appendText(text, pieces, style, null);
        }
        return pieces;
    }

    /**
     * The {@code appendPieces} method writes styled pieces onto one line.
     * A space piece writes one space. A hard piece writes one space.
     * A word writes its open sequence, its visible text, and its close sequence.
     *
     * @param painted The destination.
     * @param pieces The pieces, in order.
     */
    private void appendPieces(StringBuilder painted, List<Piece> pieces) {
        int i = 0;
        while (i < pieces.size()) {
            Piece piece = pieces.get(i);
            if (piece.hard) {
                painted.append(' ');
            } else if (piece.space) {
                painted.append(piece.open);
                painted.append(' ');
                painted.append(piece.close);
            } else {
                painted.append(piece.open);
                painted.append(piece.visible);
                painted.append(piece.close);
            }
            i++;
        }
    }

    /**
     * The {@code emitHeading} method writes one heading at the inner width.
     * Levels 1 and 2 are bold and bright yellow.
     * Levels 3 and 4 are underlined and bright yellow.
     * Levels 5 and 6 are bright yellow.
     * Level 1 writes a dim rule of box-drawing horizontal characters across the inner width.
     * A blank line follows the heading text, and level 1 places that blank line after the rule.
     *
     * @param heading The heading node.
     * @param out The destination.
     * @param inner The inner width inside the frame.
     */
    private void emitHeading(Heading heading, StringBuilder out, int inner) {
        int level = heading.getLevel();
        int style = YELLOW_BIT;
        if (level <= 2) {
            style = YELLOW_BIT | BOLD_BIT;
        } else if (level <= 4) {
            style = YELLOW_BIT | UNDER_BIT;
        }
        emitStyled(collectInlines(heading, style, null), out, inner);
        if (level == 1) {
            out.append(DIM);
            out.append(repeat('\u2500', inner));
            out.append(RESET);
            out.append('\n');
        }
    }

    /**
     * The {@code emitQuote} method writes a quote with a dim marker on every line.
     * The wrap width is the inner width minus 2 for each enclosing quote, and a value below 8 becomes 8.
     * Each line starts with {@code > } in dim gray.
     *
     * @param quote The quote node.
     * @param out The destination.
     * @param inner The inner width inside the frame.
     * @param listDepth The number of enclosing lists.
     * @param quoteDepth The quote depth, counting this quote.
     */
    private void emitQuote(BlockQuote quote, StringBuilder out, int inner, int listDepth, int quoteDepth) {
        int width = inner - (2 * quoteDepth);
        if (width < 8) {
            width = 8;
        }
        StringBuilder innerOut = new StringBuilder();
        Node child = quote.getFirstChild();
        while (child != null) {
            emitBlock(child, innerOut, width, listDepth, quoteDepth);
            child = child.getNext();
        }
        String[] lines = innerOut.toString().split("\n", -1);
        StringBuilder marks = new StringBuilder();
        int d = 0;
        while (d < quoteDepth) {
            marks.append("> ");
            d++;
        }
        int i = 0;
        while (i < lines.length) {
            if (i == lines.length - 1 && lines[i].length() == 0) {
                i++;
                continue;
            }
            out.append(DIM);
            out.append(marks);
            out.append(RESET);
            out.append(lines[i]);
            out.append('\n');
            i++;
        }
    }

    /**
     * The {@code emitList} method writes a bullet list or an ordered list.
     * A bullet uses the character stored on the list.
     * An ordered list uses the stored start number and delimiter, then adds one for each following item.
     * A tight list keeps the next item on the next line.
     * A loose list writes a blank line after each item.
     *
     * @param list The list node.
     * @param out The destination.
     * @param inner The inner width inside the frame.
     * @param listDepth The number of lists outside this one.
     */
    private void emitList(ListBlock list, StringBuilder out, int inner, int listDepth) {
        int number = 1;
        char delimiter = '.';
        char bullet = '-';
        boolean ordered = list instanceof OrderedList;
        if (ordered) {
            OrderedList orderedList = (OrderedList) list;
            number = orderedList.getStartNumber();
            delimiter = orderedList.getDelimiter();
        } else if (list instanceof BulletList) {
            bullet = ((BulletList) list).getBulletMarker();
        }
        String pad = repeat(' ', listDepth * 2);
        Node item = list.getFirstChild();
        while (item != null) {
            if (item instanceof ListItem) {
                String marker;
                if (ordered) {
                    marker = number + String.valueOf(delimiter) + " ";
                    number++;
                } else {
                    marker = bullet + " ";
                }
                emitItem((ListItem) item, out, inner, listDepth, pad, marker, list.isTight());
            }
            item = item.getNext();
        }
    }

    /**
     * The {@code emitItem} method writes one list item with a hanging indent.
     * The first line starts with the indent and the marker.
     * Later lines of that item start with spaces of the same width as the indent plus the marker.
     * A loose item writes one more blank line.
     *
     * @param item The list item.
     * @param out The destination.
     * @param inner The inner width inside the frame.
     * @param listDepth The depth of the list that owns this item.
     * @param pad The indent of this list.
     * @param marker The marker and its trailing space.
     * @param tight {@code true} when the list is tight.
     */
    private void emitItem(ListItem item, StringBuilder out, int inner, int listDepth, String pad, String marker, boolean tight) {
        int hang = pad.length() + marker.length();
        int width = inner - hang;
        if (width < 8) {
            width = 8;
        }
        boolean first = true;
        Node child = item.getFirstChild();
        while (child != null) {
            if (child instanceof Paragraph && first) {
                StringBuilder block = new StringBuilder();
                emitParagraph(child, block, width);
                prefixHang(out, block.toString(), pad + marker, repeat(' ', hang));
                first = false;
            } else if (child instanceof BulletList || child instanceof OrderedList) {
                StringBuilder block = new StringBuilder();
                emitList((ListBlock) child, block, inner - pad.length(), listDepth + 1);
                prefixHang(out, block.toString(), first ? pad + marker : repeat(' ', hang), repeat(' ', hang));
                first = false;
            } else {
                StringBuilder block = new StringBuilder();
                emitBlock(child, block, width, listDepth + 1, 0);
                prefixHang(out, block.toString(), first ? pad + marker : repeat(' ', hang), repeat(' ', hang));
                first = false;
            }
            child = child.getNext();
        }
        if (!tight) {
            out.append('\n');
        }
    }

    /**
     * The {@code prefixHang} method puts a marker on the first line and a hanging indent on the rest.
     * A trailing empty split piece is skipped.
     *
     * @param out The destination.
     * @param block The painted block, using line feeds.
     * @param first The prefix of the first line.
     * @param rest The prefix of each later line.
     */
    private void prefixHang(StringBuilder out, String block, String first, String rest) {
        String[] lines = block.split("\n", -1);
        int i = 0;
        boolean used = false;
        while (i < lines.length) {
            if (i == lines.length - 1 && lines[i].length() == 0) {
                i++;
                continue;
            }
            if (!used) {
                out.append(first);
                used = true;
            } else {
                out.append(rest);
            }
            out.append(lines[i]);
            out.append('\n');
            i++;
        }
    }

    /**
     * The {@code emitFence} method writes a fenced code block without wrapping it.
     * A non-empty info string is a dim line of its own.
     * The literal is soft gray.
     *
     * @param code The fenced code block.
     * @param out The destination.
     */
    private void emitFence(FencedCodeBlock code, StringBuilder out) {
        String info = code.getInfo();
        if (info != null && info.trim().length() > 0) {
            out.append(DIM);
            out.append(info.trim());
            out.append(RESET);
            out.append('\n');
        }
        emitLiteral(code.getLiteral(), out, SOFT);
    }

    /**
     * The {@code emitLiteral} method writes a code or HTML literal without wrapping it.
     * A {@code null} literal writes a line feed.
     * A literal that does not end in a line feed gains one.
     * When {@code color} is non-null, each line is wrapped in that color and a reset.
     *
     * @param literal The source literal.
     * @param out The destination.
     * @param color The SGR open sequence, or {@code null} to copy the literal unchanged.
     */
    private void emitLiteral(String literal, StringBuilder out, String color) {
        if (literal == null) {
            out.append('\n');
            return;
        }
        if (color == null) {
            out.append(literal);
            if (!literal.endsWith("\n")) {
                out.append('\n');
            }
            return;
        }
        String[] lines = literal.split("\n", -1);
        int i = 0;
        while (i < lines.length) {
            if (i == lines.length - 1 && lines[i].length() == 0 && literal.endsWith("\n")) {
                i++;
                continue;
            }
            out.append(color);
            out.append(lines[i]);
            out.append(RESET);
            out.append('\n');
            i++;
        }
    }

    /**
     * The {@code emitStyled} method wraps styled pieces to a width and writes them.
     * A space piece is kept when the column is already past zero and still inside the width.
     * A word that does not fit moves to the next line.
     * A word longer than the width is cut into pieces of that width.
     * Each piece writes its own open sequence and close sequence, so a wrap does not split a sequence.
     *
     * @param pieces The styled pieces, in order.
     * @param out The destination.
     * @param width The wrap width.
     */
    private void emitStyled(List<Piece> pieces, StringBuilder out, int width) {
        int use = width < 8 ? 8 : width;
        StringBuilder line = new StringBuilder();
        int col = 0;
        int i = 0;
        while (i < pieces.size()) {
            Piece piece = pieces.get(i);
            if (piece.hard) {
                out.append(line);
                out.append('\n');
                line.setLength(0);
                col = 0;
                i++;
                continue;
            }
            if (piece.space) {
                if (col > 0 && col < use) {
                    line.append(piece.open);
                    line.append(' ');
                    line.append(piece.close);
                    col++;
                }
                i++;
                continue;
            }
            int len = piece.visible.length();
            if (col > 0 && col + len > use) {
                out.append(line);
                out.append('\n');
                line.setLength(0);
                col = 0;
            }
            if (len > use && col == 0) {
                int at = 0;
                while (at < len) {
                    int take = len - at;
                    if (take > use) {
                        take = use;
                    }
                    line.append(piece.open);
                    line.append(piece.visible.substring(at, at + take));
                    line.append(piece.close);
                    at += take;
                    if (at < len) {
                        out.append(line);
                        out.append('\n');
                        line.setLength(0);
                    } else {
                        col = take;
                    }
                }
            } else {
                line.append(piece.open);
                line.append(piece.visible);
                line.append(piece.close);
                col += len;
            }
            i++;
        }
        if (line.length() > 0) {
            out.append(line);
            out.append('\n');
        }
    }

    /**
     * The {@code collectInlines} method walks the children of one block into styled pieces.
     * A soft break becomes a space. A hard break becomes a hard piece.
     * Emphasis adds italic. Strong emphasis adds bold.
     * A code span uses soft gray. Raw HTML uses dim gray.
     * A link and an image use a purple OSC 8 mark.
     *
     * @param node The parent whose children are inlines.
     * @param style The surrounding style bits.
     * @param link The surrounding link destination, or {@code null} when the text is not a link.
     * @return The pieces in order.
     */
    private List<Piece> collectInlines(Node node, int style, String link) {
        return collectFrom(node.getFirstChild(), style, link);
    }

    /**
     * The {@code collectFrom} method walks inline nodes from a starting sibling.
     * Text, breaks, code, raw HTML, emphasis, strong emphasis, links, and images keep their paint.
     * An unknown child is walked. A null start returns an empty list.
     *
     * @param child The first inline to walk, or {@code null}.
     * @param style The surrounding style bits.
     * @param link The surrounding link destination, or {@code null}.
     * @return The pieces in order.
     */
    private List<Piece> collectFrom(Node child, int style, String link) {
        List<Piece> pieces = new ArrayList<Piece>();
        while (child != null) {
            if (child instanceof Text) {
                appendText(((Text) child).getLiteral(), pieces, style, link);
            } else if (child instanceof SoftLineBreak) {
                pieces.add(Piece.space(openFor(style, link), closeFor(link)));
            } else if (child instanceof HardLineBreak) {
                pieces.add(Piece.hard());
            } else if (child instanceof Code) {
                appendText(((Code) child).getLiteral(), pieces, CODE_BIT, null);
            } else if (child instanceof HtmlInline) {
                appendText(((HtmlInline) child).getLiteral(), pieces, DIM_BIT, null);
            } else if (child instanceof Emphasis) {
                pieces.addAll(collectInlines(child, style | ITALIC_BIT, link));
            } else if (child instanceof StrongEmphasis) {
                pieces.addAll(collectInlines(child, style | BOLD_BIT, link));
            } else if (child instanceof Link) {
                Link found = (Link) child;
                String destination = found.getDestination() == null ? "" : found.getDestination();
                List<Piece> label = collectInlines(found, style, destination);
                if (label.isEmpty()) {
                    appendText(destination, pieces, style, destination);
                } else {
                    pieces.addAll(label);
                }
            } else if (child instanceof Image) {
                Image image = (Image) child;
                String destination = image.getDestination() == null ? "" : image.getDestination();
                pieces.add(Piece.word("[image] ", openFor(DIM_BIT, null), closeFor(null)));
                List<Piece> alt = collectInlines(image, style, destination);
                if (alt.isEmpty() && destination.length() > 0) {
                    appendText(destination, pieces, style, destination);
                } else {
                    pieces.addAll(alt);
                }
            } else {
                pieces.addAll(collectInlines(child, style, link));
            }
            child = child.getNext();
        }
        return pieces;
    }

    /**
     * The {@code appendText} method splits one literal into words, spaces, and bare web addresses.
     * A bare {@code http://} or {@code https://} of at least eight characters becomes a link.
     * A shorter run stays in the surrounding style.
     * Trailing punctuation stays outside the link.
     *
     * @param literal The literal text.
     * @param pieces The destination list.
     * @param style The surrounding style bits.
     * @param link The surrounding link destination, or {@code null}.
     */
    private void appendText(String literal, List<Piece> pieces, int style, String link) {
        if (literal == null || literal.length() == 0) {
            return;
        }
        if (link != null) {
            appendRuns(literal, pieces, style, link);
            return;
        }
        int i = 0;
        while (i < literal.length()) {
            int http = indexOfHttp(literal, i);
            if (http < 0) {
                appendRuns(literal.substring(i), pieces, style, null);
                return;
            }
            if (http > i) {
                appendRuns(literal.substring(i, http), pieces, style, null);
            }
            int end = extendUrl(literal, http);
            String rawUrl = literal.substring(http, end);
            String url = trimTrailingPunct(rawUrl);
            if (url.length() >= 8 && url.indexOf('\n') < 0 && url.indexOf('\r') < 0) {
                appendRuns(url, pieces, style, url);
                if (url.length() < rawUrl.length()) {
                    appendRuns(rawUrl.substring(url.length()), pieces, style, null);
                }
            } else {
                appendRuns(rawUrl, pieces, style, null);
            }
            i = end;
        }
    }

    /**
     * The {@code appendRuns} method splits a run on spaces into word pieces and space pieces.
     *
     * @param literal The run to split.
     * @param pieces The destination list.
     * @param style The style bits.
     * @param link The link destination, or {@code null}.
     */
    private void appendRuns(String literal, List<Piece> pieces, int style, String link) {
        String open = openFor(style, link);
        String close = closeFor(link);
        int i = 0;
        while (i < literal.length()) {
            char c = literal.charAt(i);
            if (c == ' ' || c == '\t') {
                pieces.add(Piece.space(open, close));
                i++;
                continue;
            }
            int end = i + 1;
            while (end < literal.length()) {
                char n = literal.charAt(end);
                if (n == ' ' || n == '\t') {
                    break;
                }
                end++;
            }
            pieces.add(Piece.word(literal.substring(i, end), open, close));
            i = end;
        }
    }

    /**
     * The {@code openFor} method builds the SGR sequence for one style.
     * A link starts with purple and an OSC 8 opener.
     * OSC 8 is the terminal sequence that attaches a link to displayed text.
     * A code span uses soft gray. Dim text uses dim gray.
     * Bold, italic, and underline are added for the other styles, then bright yellow when the yellow bit is set.
     *
     * @param style The style bits.
     * @param link The link destination, or {@code null}.
     * @return The opening sequence.
     */
    private String openFor(int style, String link) {
        StringBuilder open = new StringBuilder();
        if (link != null) {
            open.append(PURPLE);
            open.append(OSC_OPEN);
            open.append(link);
            open.append(BEL);
            return open.toString();
        }
        if ((style & CODE_BIT) != 0) {
            return SOFT;
        }
        if ((style & DIM_BIT) != 0) {
            return DIM;
        }
        boolean bold = (style & BOLD_BIT) != 0;
        boolean italic = (style & ITALIC_BIT) != 0;
        if (bold && italic) {
            open.append(BOLD_ITALIC);
        } else if (bold) {
            open.append(BOLD);
        } else if (italic) {
            open.append(ITALIC);
        }
        if ((style & UNDER_BIT) != 0) {
            open.append(UNDERLINE);
        }
        if ((style & YELLOW_BIT) != 0) {
            open.append(YELLOW);
        }
        return open.toString();
    }

    /**
     * The {@code closeFor} method builds the sequence that ends one piece.
     * A link closes the OSC 8 mark and then resets.
     * Any other piece resets.
     *
     * @param link The link destination, or {@code null}.
     * @return The closing sequence.
     */
    private String closeFor(String link) {
        if (link != null) {
            return OSC_OPEN + BEL + RESET;
        }
        return RESET;
    }

    /**
     * The {@code frame} method encloses a painted body in one orange box.
     * The frame width is the greater of the column width and the widest visible line plus 4.
     * Visible width skips SGR and OSC 8 sequences.
     * The top corners are {@code ┌} and {@code ┐}. The bottom corners are {@code └} and {@code ┘}.
     * The rules are {@code ─}. The bars are {@code │}.
     *
     * @param body The painted body, using line feeds.
     * @param columns The terminal column width.
     * @return The framed text.
     */
    private String frame(String body, int columns) {
        String[] lines = body.split("\n", -1);
        int widest = 0;
        int i = 0;
        while (i < lines.length) {
            int seen = visibleWidth(lines[i]);
            if (seen > widest) {
                widest = seen;
            }
            i++;
        }
        int frameWidth = columns;
        if (widest + 4 > frameWidth) {
            frameWidth = widest + 4;
        }
        int inner = frameWidth - 4;
        StringBuilder out = new StringBuilder();
        String rule = repeat('\u2500', frameWidth - 2);
        out.append(ORANGE);
        out.append('\u250C');
        out.append(rule);
        out.append('\u2510');
        out.append(RESET);
        out.append('\n');
        i = 0;
        while (i < lines.length) {
            if (i == lines.length - 1 && lines[i].length() == 0) {
                i++;
                continue;
            }
            int seen = visibleWidth(lines[i]);
            int pad = inner - seen;
            if (pad < 0) {
                pad = 0;
            }
            out.append(ORANGE);
            out.append('\u2502');
            out.append(RESET);
            out.append(' ');
            out.append(lines[i]);
            out.append(repeat(' ', pad));
            out.append(' ');
            out.append(ORANGE);
            out.append('\u2502');
            out.append(RESET);
            out.append('\n');
            i++;
        }
        out.append(ORANGE);
        out.append('\u2514');
        out.append(rule);
        out.append('\u2518');
        out.append(RESET);
        out.append('\n');
        return out.toString();
    }

    /**
     * The {@code visibleWidth} method counts visible characters.
     * An SGR sequence and an OSC 8 sequence add no width.
     * Every other code point adds one.
     *
     * @param text The painted line.
     * @return The visible width.
     */
    private int visibleWidth(String text) {
        int count = 0;
        int i = 0;
        while (i < text.length()) {
            char c = text.charAt(i);
            if (c == '\u001B' && i + 1 < text.length() && text.charAt(i + 1) == '[') {
                i = i + 2;
                while (i < text.length() && text.charAt(i) != 'm') {
                    i++;
                }
                if (i < text.length()) {
                    i++;
                }
                continue;
            }
            if (c == '\u001B' && i + 1 < text.length() && text.charAt(i + 1) == ']') {
                i = i + 2;
                while (i < text.length() && text.charAt(i) != BEL) {
                    i++;
                }
                if (i < text.length()) {
                    i++;
                }
                continue;
            }
            count++;
            i += Character.charCount(text.codePointAt(i));
        }
        return count;
    }

    /**
     * The {@code indexOfHttp} method finds the next {@code http://} or {@code https://}.
     *
     * @param text The text to scan.
     * @param from The first index to consider.
     * @return The index of the address, or {@code -1} when none remains.
     */
    private int indexOfHttp(String text, int from) {
        int http = text.indexOf("http://", from);
        int https = text.indexOf("https://", from);
        if (http < 0) {
            return https;
        }
        if (https < 0) {
            return http;
        }
        return http < https ? http : https;
    }

    /**
     * The {@code extendUrl} method takes the run of an address until whitespace.
     *
     * @param text The text that holds the address.
     * @param start The first character of the address.
     * @return The index after the run.
     */
    private int extendUrl(String text, int start) {
        int i = start;
        while (i < text.length()) {
            char c = text.charAt(i);
            if (c == ' ' || c == '\t' || c == '\n' || c == '\r') {
                break;
            }
            i++;
        }
        return i;
    }

    /**
     * The {@code trimTrailingPunct} method drops a trailing period, comma, semicolon, or closing bracket.
     *
     * @param url The address run.
     * @return The address without that trailing punctuation.
     */
    private String trimTrailingPunct(String url) {
        int end = url.length();
        while (end > 0) {
            char c = url.charAt(end - 1);
            if (c == '.' || c == ',' || c == ';' || c == ')' || c == ']') {
                end--;
                continue;
            }
            break;
        }
        return url.substring(0, end);
    }

    /**
     * The {@code repeat} method returns one character repeated.
     * A count below 1 returns an empty string.
     *
     * @param c The character to repeat.
     * @param count The number of copies.
     * @return The repeated text.
     */
    private String repeat(char c, int count) {
        if (count < 1) {
            return "";
        }
        StringBuilder out = new StringBuilder(count);
        int i = 0;
        while (i < count) {
            out.append(c);
            i++;
        }
        return out.toString();
    }

    /**
     * The {@code Piece} type is one styled run inside a paragraph.
     * A word carries visible text. A space carries one space. A hard piece ends the line.
     */
    private static final class Piece {
        private final String visible;
        private final String open;
        private final String close;
        private final boolean space;
        private final boolean hard;

        private Piece(String visible, String open, String close, boolean space, boolean hard) {
            this.visible = visible;
            this.open = open;
            this.close = close;
            this.space = space;
            this.hard = hard;
        }

        /**
         * The {@code word} method builds a visible word piece.
         *
         * @param visible The characters to show.
         * @param open The opening sequence.
         * @param close The closing sequence.
         * @return The word piece.
         */
        private static Piece word(String visible, String open, String close) {
            return new Piece(visible, open, close, false, false);
        }

        /**
         * The {@code space} method builds one space piece.
         *
         * @param open The opening sequence.
         * @param close The closing sequence.
         * @return The space piece.
         */
        private static Piece space(String open, String close) {
            return new Piece(" ", open, close, true, false);
        }

        /**
         * The {@code hard} method builds a hard line break.
         *
         * @return The hard piece.
         */
        private static Piece hard() {
            return new Piece("", "", "", false, true);
        }
    }
}
/*****************************************************************************************
 * End of Class: MarkdownRenderer.java 082526
 ****************************************************************************************/
