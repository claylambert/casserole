// Copyright (c) 2026 Clay Lambert <the.sovereign.systems.architect@gmail.com>
// All rights reserved.
//
// Author: Clay Lambert
//
// Licensed under the MIT License.
// If you use or modify this source, you must include this copyright notice
// and the MIT License permission notice in all copies or substantial portions
// of the software, including modifications.

//! The module paints one CommonMark reply as VT100 inside one orange box.
//!
//! CommonMark is the dialect. The parser is `comrak` with the extensions off, so strikethrough, footnotes, and task-list nodes stay out. A pipe table stays a paragraph and is drawn here. Prose wrap counts UTF-16 code units, the way Java `String.length` counts. Grid wrap and the visible width count one code point as one cell. The SSH paint loops do not call this module. Those bytes are already painted.
//!
//! @aa-sdd L40 aa-sdd-source-prose.md
//! @author clayl (2027-01-01)

use comrak::nodes::{AstNode, ListDelimType, ListType, NodeValue, Sourcepos};
use comrak::{parse_document, Arena, Options};

const ORANGE: &str = "\u{001b}[38;2;255;102;0m";
const SAPPHIRE: &str = "\u{001b}[38;2;46;134;255m";
const YELLOW: &str = "\u{001b}[93m";
const RESET: &str = "\u{001b}[0m";
const BOLD: &str = "\u{001b}[1m";
const ITALIC: &str = "\u{001b}[3m";
const BOLD_ITALIC: &str = "\u{001b}[1;3m";
const UNDERLINE: &str = "\u{001b}[4m";
const DIM: &str = "\u{001b}[90m";
const SOFT: &str = "\u{001b}[38;5;250m";
const PURPLE: &str = "\u{001b}[35m";
const OSC_OPEN: &str = "\u{001b}]8;;";
const BEL: char = '\u{0007}';
const YELLOW_BIT: i32 = 1;
const BOLD_BIT: i32 = 2;
const ITALIC_BIT: i32 = 4;
const UNDER_BIT: i32 = 8;
const CODE_BIT: i32 = 16;
const DIM_BIT: i32 = 32;
const ALIGN_LEFT: i32 = 0;
const ALIGN_RIGHT: i32 = 1;
const ALIGN_CENTER: i32 = 2;

/// The `render` function paints one reply at `columns`.
/// A column width below 12 still uses an inner width of 8. Body color stays off. The frame is orange.
pub fn render(raw: &str, columns: i32) -> String {
    let mut inner = columns - 4;
    if inner < 8 {
        inner = 8;
    }
    let blocks = parse_blocks(raw);
    let mut body = String::new();
    emit_blocks(&blocks, &mut body, inner, 0, 0, Parent::Other);
    frame(&body, columns)
}

/// The `feed_reply` function paints one raw reply and writes the bytes into the grid.
/// `grid` is the window. `raw` is the assistant text. `columns` is the view width of this turn.
/// The call reaches [`aetheris_term::Grid::feed`]. A later resize does not call this function again.
pub fn feed_reply(grid: &mut aetheris_term::Grid, raw: &str, columns: i32) {
    let painted = render(raw, columns);
    grid.feed(painted.as_bytes());
}

/// The `matches` function reports whether the reply carries CommonMark structure.
/// A blank reply returns false. A heading, a list, a quote, a fence, a break, raw HTML, emphasis, a code span, a link, or an image returns true. A reply of only plain paragraphs returns false.
pub fn matches(raw: &str) -> bool {
    if raw.trim().is_empty() {
        return false;
    }
    let arena = Arena::new();
    let root = parse_document(&arena, raw, &parser_options());
    contains_structure(root)
}

fn parser_options() -> Options<'static> {
    let mut options = Options::default();
    options.extension.strikethrough = false;
    options.extension.table = false;
    options.extension.autolink = false;
    options.extension.tasklist = false;
    options.extension.superscript = false;
    options.extension.footnotes = false;
    options.extension.inline_footnotes = false;
    options.extension.description_lists = false;
    options.extension.multiline_block_quotes = false;
    options.extension.alerts = false;
    options.extension.math_dollars = false;
    options.extension.math_code = false;
    options.extension.wikilinks_title_before_pipe = false;
    options.extension.wikilinks_title_after_pipe = false;
    options.extension.underline = false;
    options.extension.spoiler = false;
    options.extension.greentext = false;
    options.parse.smart = false;
    options.parse.leave_link_reference_definitions = true;
    options
}

fn contains_structure<'a>(node: &'a AstNode<'a>) -> bool {
    let structured = is_structure(&node.data.borrow().value);
    if structured {
        return true;
    }
    for child in node.children() {
        if contains_structure(child) {
            return true;
        }
    }
    false
}

fn is_structure(value: &NodeValue) -> bool {
    match value {
        NodeValue::Heading(_)
        | NodeValue::CodeBlock(_)
        | NodeValue::BlockQuote
        | NodeValue::List(_)
        | NodeValue::ThematicBreak(_)
        | NodeValue::HtmlBlock(_)
        | NodeValue::HtmlInline(_)
        | NodeValue::Emph(_)
        | NodeValue::Strong(_)
        | NodeValue::Code(_)
        | NodeValue::Link(_)
        | NodeValue::Image(_) => true,
        _ => false,
    }
}

enum Parent {
    Quote,
    Other,
}

enum Peel {
    Task,
    Alert,
    None,
}

enum Block {
    Heading { level: u8, inlines: Vec<Inline> },
    Paragraph { source: String, inlines: Vec<Inline> },
    Rule,
    Fence { info: String, literal: String },
    Indented { literal: String },
    Html { literal: String },
    Quote(Vec<Block>),
    Bullet { marker: char, tight: bool, items: Vec<Vec<Block>> },
    Ordered { start: u64, delim: char, tight: bool, items: Vec<Vec<Block>> },
    Group(Vec<Block>),
    Skip,
}

enum Inline {
    Text(String),
    Soft,
    Hard,
    Code(String),
    Html(String),
    Emph(Vec<Inline>),
    Strong(Vec<Inline>),
    Link { dest: String, children: Vec<Inline> },
    Image { dest: String, children: Vec<Inline> },
    Group(Vec<Inline>),
}

struct Piece {
    visible: String,
    open: String,
    close: String,
    space: bool,
    hard: bool,
}

impl Piece {
    fn word(visible: &str, open: &str, close: &str) -> Self {
        Self {
            visible: visible.to_string(),
            open: open.to_string(),
            close: close.to_string(),
            space: false,
            hard: false,
        }
    }

    fn space(open: &str, close: &str) -> Self {
        Self {
            visible: " ".to_string(),
            open: open.to_string(),
            close: close.to_string(),
            space: true,
            hard: false,
        }
    }

    fn hard() -> Self {
        Self {
            visible: String::new(),
            open: String::new(),
            close: String::new(),
            space: false,
            hard: true,
        }
    }
}

struct TableModel {
    header: Vec<String>,
    rows: Vec<Vec<String>>,
}

fn parse_blocks(source: &str) -> Vec<Block> {
    let arena = Arena::new();
    let root = parse_document(&arena, source, &parser_options());
    let mut blocks = Vec::new();
    for child in root.children() {
        blocks.push(convert_block(child, source));
    }
    blocks
}

fn convert_block<'a>(node: &'a AstNode<'a>, source: &str) -> Block {
    let value = node.data.borrow().value.clone();
    match value {
        NodeValue::Heading(heading) => Block::Heading {
            level: heading.level,
            inlines: convert_inlines(node),
        },
        NodeValue::Paragraph => {
            let pos = node.data.borrow().sourcepos;
            Block::Paragraph {
                source: block_source(source, pos),
                inlines: convert_inlines(node),
            }
        }
        NodeValue::ThematicBreak(_) => Block::Rule,
        NodeValue::CodeBlock(code) => {
            if code.fenced {
                Block::Fence {
                    info: code.info,
                    literal: code.literal,
                }
            } else {
                Block::Indented {
                    literal: code.literal,
                }
            }
        }
        NodeValue::HtmlBlock(html) => Block::Html { literal: html.literal },
        NodeValue::BlockQuote => Block::Quote(convert_children(node, source)),
        NodeValue::List(list) => {
            let items = list_items(node, source);
            if list.list_type == ListType::Ordered {
                let delim = match list.delimiter {
                    ListDelimType::Paren => ')',
                    ListDelimType::Period => '.',
                };
                Block::Ordered {
                    start: list.start as u64,
                    delim,
                    tight: list.tight,
                    items,
                }
            } else {
                let marker = if list.bullet_char == 0 {
                    '-'
                } else {
                    list.bullet_char as char
                };
                Block::Bullet {
                    marker,
                    tight: list.tight,
                    items,
                }
            }
        }
        NodeValue::LinkReferenceDefinition(_) => Block::Skip,
        _ => Block::Group(convert_children(node, source)),
    }
}

fn convert_children<'a>(node: &'a AstNode<'a>, source: &str) -> Vec<Block> {
    let mut blocks = Vec::new();
    for child in node.children() {
        blocks.push(convert_block(child, source));
    }
    blocks
}

fn list_items<'a>(node: &'a AstNode<'a>, source: &str) -> Vec<Vec<Block>> {
    let mut items = Vec::new();
    for child in node.children() {
        let mut blocks = Vec::new();
        for block in child.children() {
            blocks.push(convert_block(block, source));
        }
        items.push(blocks);
    }
    items
}

fn convert_inlines<'a>(node: &'a AstNode<'a>) -> Vec<Inline> {
    let mut inlines = Vec::new();
    for child in node.children() {
        inlines.push(convert_inline(child));
    }
    inlines
}

fn convert_inline<'a>(node: &'a AstNode<'a>) -> Inline {
    let value = node.data.borrow().value.clone();
    match value {
        NodeValue::Text(text) => Inline::Text(text.into_owned()),
        NodeValue::SoftBreak => Inline::Soft,
        NodeValue::LineBreak => Inline::Hard,
        NodeValue::Code(code) => Inline::Code(code.literal),
        NodeValue::HtmlInline(html) => Inline::Html(html),
        NodeValue::Emph(_) => Inline::Emph(convert_inlines(node)),
        NodeValue::Strong(_) => Inline::Strong(convert_inlines(node)),
        NodeValue::Link(link) => Inline::Link {
            dest: link.url,
            children: convert_inlines(node),
        },
        NodeValue::Image(image) => Inline::Image {
            dest: image.url,
            children: convert_inlines(node),
        },
        _ => Inline::Group(convert_inlines(node)),
    }
}

fn block_source(source: &str, pos: Sourcepos) -> String {
    if pos.start.line == 0 || pos.end.line == 0 || pos.end.line < pos.start.line {
        return String::new();
    }
    let lines = source_lines(source);
    if pos.start.line > lines.len() || pos.end.line > lines.len() {
        return String::new();
    }
    let mut joined = String::new();
    let mut line_no = pos.start.line;
    while line_no <= pos.end.line {
        let line = lines[line_no - 1];
        let from = if line_no == pos.start.line {
            pos.start.column.saturating_sub(1)
        } else {
            0
        };
        let to = if line_no == pos.end.line {
            pos.end.column
        } else {
            line.len()
        };
        if from > line.len() || to > line.len() || from > to {
            return String::new();
        }
        if line_no > pos.start.line {
            joined.push('\n');
        }
        joined.push_str(&line[from..to]);
        line_no += 1;
    }
    joined
}

fn source_lines(source: &str) -> Vec<&str> {
    let mut lines = Vec::new();
    let bytes = source.as_bytes();
    let mut start = 0;
    let mut i = 0;
    while i < bytes.len() {
        if bytes[i] == b'\n' || bytes[i] == b'\r' {
            lines.push(&source[start..i]);
            if bytes[i] == b'\r' && i + 1 < bytes.len() && bytes[i + 1] == b'\n' {
                i += 2;
            } else {
                i += 1;
            }
            start = i;
            continue;
        }
        i += 1;
    }
    lines.push(&source[start..]);
    lines
}

fn emit_blocks(blocks: &[Block], out: &mut String, inner: i32, list_depth: i32, quote_depth: i32, parent: Parent) {
    let mut index = 0;
    while index < blocks.len() {
        let peel = match (&parent, index, &blocks[index]) {
            (Parent::Quote, 0, Block::Paragraph { .. }) => Peel::Alert,
            _ => Peel::None,
        };
        emit_block(&blocks[index], out, inner, list_depth, quote_depth, peel);
        index += 1;
    }
}

fn emit_block(block: &Block, out: &mut String, inner: i32, list_depth: i32, quote_depth: i32, peel: Peel) {
    match block {
        Block::Skip => {}
        Block::Heading { level, inlines } => {
            emit_heading(*level, inlines, out, inner);
            out.push('\n');
        }
        Block::Paragraph { source, inlines } => {
            emit_paragraph(source, inlines, out, inner, peel);
            out.push('\n');
        }
        Block::Rule => {
            out.push_str(DIM);
            push_repeat(out, '\u{2500}', inner);
            out.push_str(RESET);
            out.push('\n');
            out.push('\n');
        }
        Block::Fence { info, literal } => {
            emit_fence(info, literal, out);
            out.push('\n');
        }
        Block::Indented { literal } => {
            emit_literal(literal, out, Some(SOFT));
            out.push('\n');
        }
        Block::Html { literal } => {
            emit_literal(literal, out, Some(DIM));
            out.push('\n');
        }
        Block::Quote(children) => {
            emit_quote(children, out, inner, list_depth, quote_depth + 1);
            out.push('\n');
        }
        Block::Bullet { marker, tight, items } => {
            emit_list(false, 1, '.', *marker, *tight, items, out, inner, list_depth);
            out.push('\n');
        }
        Block::Ordered { start, delim, tight, items } => {
            emit_list(true, *start, *delim, '-', *tight, items, out, inner, list_depth);
            out.push('\n');
        }
        Block::Group(children) => {
            emit_blocks(children, out, inner, list_depth, quote_depth, Parent::Other);
        }
    }
}

fn emit_paragraph(source: &str, inlines: &[Inline], out: &mut String, inner: i32, peel: Peel) {
    if let Some(model) = parse_table(source) {
        emit_grid(&model, out, inner, source);
        return;
    }
    emit_styled(&paragraph_pieces(inlines, peel), out, inner);
}

fn paragraph_pieces(inlines: &[Inline], peel: Peel) -> Vec<Piece> {
    if matches!(peel, Peel::Task) {
        if let Some(task) = task_pieces(inlines) {
            return task;
        }
    }
    if matches!(peel, Peel::Alert) {
        if let Some(alert) = alert_pieces(inlines) {
            return alert;
        }
    }
    collect_from(inlines, YELLOW_BIT, None)
}

fn task_pieces(inlines: &[Inline]) -> Option<Vec<Piece>> {
    let Inline::Text(literal) = inlines.first()? else {
        return None;
    };
    let cut = task_cut(literal);
    if cut == 0 {
        return None;
    }
    let mid = unit_at(literal, 1)?;
    let checked = mid == u16::from(b'x') || mid == u16::from(b'X');
    let mut pieces = Vec::new();
    if checked {
        pieces.push(Piece::word("\u{25A0}", &format!("{BOLD}{YELLOW}"), RESET));
    } else {
        pieces.push(Piece::word("\u{25A1}", DIM, RESET));
    }
    let rest = java_substring(literal, cut, java_len(literal));
    if !rest.is_empty() || inlines.len() > 1 {
        pieces.push(Piece::space(&open_for(YELLOW_BIT, None), &close_for(None)));
    }
    if !rest.is_empty() {
        append_text(&rest, &mut pieces, YELLOW_BIT, None);
    }
    pieces.extend(collect_from(&inlines[1..], YELLOW_BIT, None));
    Some(pieces)
}

fn task_cut(literal: &str) -> usize {
    if java_len(literal) < 3 {
        return 0;
    }
    if unit_at(literal, 0) != Some(u16::from(b'[')) {
        return 0;
    }
    let mid = unit_at(literal, 1).unwrap_or(0);
    if mid != u16::from(b' ') && mid != u16::from(b'x') && mid != u16::from(b'X') {
        return 0;
    }
    if unit_at(literal, 2) != Some(u16::from(b']')) {
        return 0;
    }
    if java_len(literal) == 3 {
        return 3;
    }
    if unit_at(literal, 3) == Some(u16::from(b' ')) {
        return 4;
    }
    0
}

fn alert_pieces(inlines: &[Inline]) -> Option<Vec<Piece>> {
    let Inline::Text(literal) = inlines.first()? else {
        return None;
    };
    let word = alert_word(literal)?;
    let cut = alert_cut(literal, Some(word));
    if cut == 0 {
        return None;
    }
    let warn = word == "WARNING" || word == "CAUTION";
    let open = if warn {
        format!("{BOLD}{ORANGE}")
    } else {
        format!("{BOLD}{YELLOW}")
    };
    let mut pieces = Vec::new();
    pieces.push(Piece::word(word, &open, RESET));
    let rest = java_substring(literal, cut, java_len(literal));
    if !rest.is_empty() || inlines.len() > 1 {
        pieces.push(Piece::space(&open_for(YELLOW_BIT, None), &close_for(None)));
    }
    if !rest.is_empty() {
        append_text(&rest, &mut pieces, YELLOW_BIT, None);
    }
    pieces.extend(collect_from(&inlines[1..], YELLOW_BIT, None));
    Some(pieces)
}

fn alert_word(literal: &str) -> Option<&'static str> {
    if java_len(literal) < 4 {
        return None;
    }
    if unit_at(literal, 0) != Some(u16::from(b'[')) || unit_at(literal, 1) != Some(u16::from(b'!')) {
        return None;
    }
    let close = java_index_of(literal, "]")?;
    if close < 3 {
        return None;
    }
    let raw = java_substring(literal, 2, close);
    let upper = raw.to_ascii_uppercase();
    match upper.as_str() {
        "NOTE" => Some("NOTE"),
        "TIP" => Some("TIP"),
        "IMPORTANT" => Some("IMPORTANT"),
        "WARNING" => Some("WARNING"),
        "CAUTION" => Some("CAUTION"),
        _ => None,
    }
}

fn alert_cut(literal: &str, word: Option<&str>) -> usize {
    if word.is_none() {
        return 0;
    }
    let close = match java_index_of(literal, "]") {
        Some(index) => index,
        None => return 0,
    };
    let cut = close + 1;
    if java_len(literal) == cut {
        return cut;
    }
    if unit_at(literal, cut) == Some(u16::from(b' ')) {
        return cut + 1;
    }
    0
}

fn parse_table(raw: &str) -> Option<TableModel> {
    if raw.is_empty() {
        return None;
    }
    let normalized = raw.replace("\r\n", "\n").replace('\r', "\n");
    let mut nonempty = Vec::new();
    for line in normalized.split('\n') {
        let trimmed = line.trim();
        if !trimmed.is_empty() {
            nonempty.push(trimmed.to_string());
        }
    }
    if nonempty.len() < 3 {
        return None;
    }
    let mut sep = None;
    let mut i = 0;
    while i < nonempty.len() {
        if is_separator(&nonempty[i]) {
            sep = Some(i);
            break;
        }
        i += 1;
    }
    let sep = sep?;
    if sep < 1 || sep >= nonempty.len() - 1 {
        return None;
    }
    let header = split_row(&nonempty[sep - 1]);
    if header.is_empty() {
        return None;
    }
    let sep_cells = split_row(&nonempty[sep]);
    if sep_cells.len() != header.len() {
        return None;
    }
    let mut rows = Vec::new();
    let mut r = sep + 1;
    while r < nonempty.len() {
        if !nonempty[r].contains('|') {
            return None;
        }
        let cells = split_row(&nonempty[r]);
        if cells.len() != header.len() {
            return None;
        }
        rows.push(cells);
        r += 1;
    }
    if rows.is_empty() {
        return None;
    }
    Some(TableModel { header, rows })
}

fn is_separator(line: &str) -> bool {
    let cells = split_row(line);
    if cells.is_empty() {
        return false;
    }
    for cell in &cells {
        let trimmed = cell.trim();
        if trimmed.is_empty() || !trimmed.contains('-') {
            return false;
        }
        if trimmed.chars().any(|ch| ch != '-' && ch != ':') {
            return false;
        }
    }
    true
}

fn split_row(line: &str) -> Vec<String> {
    let trimmed = line.trim();
    let mut start = 0;
    let bytes = trimmed.as_bytes();
    if bytes.first() == Some(&b'|') {
        start = 1;
    }
    let mut end = trimmed.len();
    if bytes.last() == Some(&b'|') && end > start {
        end -= 1;
    }
    let body = &trimmed[start..end];
    let mut cells = Vec::new();
    let mut cur = String::new();
    for ch in body.chars() {
        if ch == '|' {
            cells.push(cur.trim().to_string());
            cur.clear();
        } else {
            cur.push(ch);
        }
    }
    cells.push(cur.trim().to_string());
    cells
}

fn emit_grid(model: &TableModel, out: &mut String, inner: i32, block: &str) {
    let cols = model.header.len();
    let align = read_align(block, cols);
    let mut natural = vec![0i32; cols];
    let mut header_paint = Vec::new();
    let mut header_pieces = Vec::new();
    let mut c = 0;
    while c < cols {
        let pieces = cell_pieces(&model.header[c], YELLOW_BIT | BOLD_BIT);
        let painted = paint_pieces(&pieces);
        let mut width = visible_width(&painted);
        if width < 1 {
            width = 1;
        }
        natural[c] = width;
        header_paint.push(painted);
        header_pieces.push(pieces);
        c += 1;
    }
    let mut row_paint = Vec::new();
    let mut row_pieces = Vec::new();
    for row in &model.rows {
        let mut one_paint = Vec::new();
        let mut one_pieces = Vec::new();
        c = 0;
        while c < cols {
            let cell = row.get(c).map(String::as_str).unwrap_or("");
            let pieces = cell_pieces(cell, YELLOW_BIT);
            let painted = paint_pieces(&pieces);
            let mut width = visible_width(&painted);
            if width < 1 {
                width = 1;
            }
            if width > natural[c] {
                natural[c] = width;
            }
            one_paint.push(painted);
            one_pieces.push(pieces);
            c += 1;
        }
        row_paint.push(one_paint);
        row_pieces.push(one_pieces);
    }
    let widths = fit_widths(&natural, inner);
    let mut same = true;
    c = 0;
    while c < cols {
        if widths[c] != natural[c] {
            same = false;
        }
        c += 1;
    }
    emit_rule(out, &widths, '\u{250C}', '\u{252C}', '\u{2510}');
    if same {
        emit_cells(out, &header_paint, &widths, &align);
    } else {
        emit_wrapped(out, &header_pieces, &widths, &align);
    }
    emit_rule(out, &widths, '\u{251C}', '\u{253C}', '\u{2524}');
    let mut r = 0;
    while r < model.rows.len() {
        if same {
            emit_cells(out, &row_paint[r], &widths, &align);
        } else {
            emit_wrapped(out, &row_pieces[r], &widths, &align);
        }
        r += 1;
    }
    emit_rule(out, &widths, '\u{2514}', '\u{2534}', '\u{2518}');
}

fn fit_widths(natural: &[i32], inner: i32) -> Vec<i32> {
    let count = natural.len();
    let mut widths = vec![0i32; count];
    let chrome = 1 + (3 * count as i32);
    let mut budget = inner - chrome;
    if budget < count as i32 {
        budget = count as i32;
    }
    let mut sum = 0i32;
    let mut c = 0;
    while c < count {
        sum += natural[c];
        c += 1;
    }
    if sum <= budget {
        c = 0;
        while c < count {
            widths[c] = natural[c];
            c += 1;
        }
        return widths;
    }
    let mut remainder = vec![0i32; count];
    let mut given = 0i32;
    c = 0;
    while c < count {
        let prod = natural[c] as i64 * budget as i64;
        let mut share = (prod / sum as i64) as i32;
        let mut rem = (prod % sum as i64) as i32;
        if share < 1 {
            share = 1;
            rem = 0;
        }
        widths[c] = share;
        remainder[c] = rem;
        given += share;
        c += 1;
    }
    while given > budget {
        let mut pick = -1i32;
        let mut best = 1i32;
        c = 0;
        while c < count {
            if widths[c] > best {
                best = widths[c];
                pick = c as i32;
            }
            c += 1;
        }
        if pick < 0 {
            break;
        }
        widths[pick as usize] -= 1;
        given -= 1;
    }
    while given < budget {
        let mut pick = 0usize;
        let mut best_rem = -1i32;
        let mut best_nat = -1i32;
        c = 0;
        while c < count {
            if remainder[c] > best_rem || (remainder[c] == best_rem && natural[c] > best_nat) {
                best_rem = remainder[c];
                best_nat = natural[c];
                pick = c;
            }
            c += 1;
        }
        widths[pick] += 1;
        remainder[pick] = -1;
        given += 1;
    }
    widths
}

fn emit_wrapped(out: &mut String, cells: &[Vec<Piece>], widths: &[i32], align: &[i32]) {
    let mut wrapped = Vec::new();
    let mut height = 1usize;
    let mut c = 0;
    while c < widths.len() {
        let lines = wrap_pieces(&cells[c], widths[c]);
        if lines.len() > height {
            height = lines.len();
        }
        wrapped.push(lines);
        c += 1;
    }
    let mut line = 0;
    while line < height {
        let mut slice = Vec::new();
        c = 0;
        while c < widths.len() {
            if line < wrapped[c].len() {
                slice.push(wrapped[c][line].clone());
            } else {
                slice.push(String::new());
            }
            c += 1;
        }
        emit_cells(out, &slice, widths, align);
        line += 1;
    }
}

fn wrap_pieces(pieces: &[Piece], width: i32) -> Vec<String> {
    let use_width = if width < 1 { 1 } else { width };
    let mut lines = Vec::new();
    let mut line = String::new();
    let mut col = 0i32;
    let mut i = 0;
    while i < pieces.len() {
        let piece = &pieces[i];
        if piece.hard || piece.space {
            if col > 0 && col < use_width {
                if piece.hard {
                    line.push(' ');
                } else {
                    line.push_str(&piece.open);
                    line.push(' ');
                    line.push_str(&piece.close);
                }
                col += 1;
            }
            i += 1;
            continue;
        }
        let len = code_point_len(&piece.visible);
        if col > 0 && col + len > use_width {
            lines.push(std::mem::take(&mut line));
            col = 0;
        }
        if len > use_width && col == 0 {
            let mut at = 0usize;
            let mut taken = 0i32;
            let mut placed = 0i32;
            while taken < len {
                let mut take = len - taken;
                if take > use_width {
                    take = use_width;
                }
                let end = offset_by_code_points(&piece.visible, at, take as usize);
                line.push_str(&piece.open);
                line.push_str(&u16_slice(&piece.visible, at, end));
                line.push_str(&piece.close);
                at = end;
                taken += take;
                placed = take;
                if taken < len {
                    lines.push(std::mem::take(&mut line));
                }
            }
            col = placed;
            i += 1;
            continue;
        }
        line.push_str(&piece.open);
        line.push_str(&piece.visible);
        line.push_str(&piece.close);
        col += len;
        i += 1;
    }
    lines.push(line);
    lines
}

fn emit_rule(out: &mut String, widths: &[i32], left: char, mid: char, right: char) {
    out.push_str(SAPPHIRE);
    out.push(left);
    let mut c = 0;
    while c < widths.len() {
        if c > 0 {
            out.push(mid);
        }
        push_repeat(out, '\u{2500}', widths[c] + 2);
        c += 1;
    }
    out.push(right);
    out.push_str(RESET);
    out.push('\n');
}

fn emit_cells(out: &mut String, cells: &[String], widths: &[i32], align: &[i32]) {
    let mut c = 0;
    while c < cells.len() {
        out.push_str(SAPPHIRE);
        out.push('\u{2502}');
        out.push_str(RESET);
        out.push(' ');
        let painted = &cells[c];
        let mut pad = widths[c] - visible_width(painted);
        if pad < 0 {
            pad = 0;
        }
        let mut left_pad = 0i32;
        let mut right_pad = pad;
        let mut how = ALIGN_LEFT;
        if c < align.len() {
            how = align[c];
        }
        if how == ALIGN_RIGHT {
            left_pad = pad;
            right_pad = 0;
        } else if how == ALIGN_CENTER {
            left_pad = pad / 2;
            right_pad = pad - left_pad;
        }
        push_repeat(out, ' ', left_pad);
        out.push_str(painted);
        push_repeat(out, ' ', right_pad);
        out.push(' ');
        c += 1;
    }
    out.push_str(SAPPHIRE);
    out.push('\u{2502}');
    out.push_str(RESET);
    out.push('\n');
}

fn read_align(block: &str, cols: usize) -> Vec<i32> {
    let mut align = vec![ALIGN_LEFT; cols];
    if cols < 1 {
        return align;
    }
    let normalized = block.replace("\r\n", "\n").replace('\r', "\n");
    let mut nonempty = Vec::new();
    for line in normalized.split('\n') {
        let trimmed = line.trim();
        if !trimmed.is_empty() {
            nonempty.push(trimmed.to_string());
        }
    }
    let mut sep = None;
    let mut i = 0;
    while i < nonempty.len() {
        if is_sep_line(&nonempty[i]) {
            sep = Some(i);
            break;
        }
        i += 1;
    }
    let Some(sep) = sep else {
        return align;
    };
    if sep < 1 {
        return align;
    }
    let cells = split_cells(&nonempty[sep]);
    if cells.len() != cols {
        return align;
    }
    let mut c = 0;
    while c < cols {
        align[c] = align_of(&cells[c]);
        c += 1;
    }
    align
}

fn align_of(cell: &str) -> i32 {
    let trimmed = cell.trim();
    if trimmed.is_empty() {
        return ALIGN_LEFT;
    }
    let mut chars = trimmed.chars();
    let start = chars.next() == Some(':');
    let end = trimmed.ends_with(':');
    if start && end {
        ALIGN_CENTER
    } else if end && !start {
        ALIGN_RIGHT
    } else {
        ALIGN_LEFT
    }
}

fn is_sep_line(line: &str) -> bool {
    let cells = split_cells(line);
    if cells.is_empty() {
        return false;
    }
    for cell in cells {
        let trimmed = cell.trim();
        if trimmed.is_empty() {
            return false;
        }
        let mut dash = 0;
        for ch in trimmed.chars() {
            if ch != '-' && ch != ':' {
                return false;
            }
            if ch == '-' {
                dash += 1;
            }
        }
        if dash < 1 {
            return false;
        }
    }
    true
}

fn split_cells(line: &str) -> Vec<String> {
    split_row(line)
}

fn paint_pieces(pieces: &[Piece]) -> String {
    let mut painted = String::new();
    append_pieces(&mut painted, pieces);
    painted
}

fn cell_pieces(cell_text: &str, style: i32) -> Vec<Piece> {
    let blocks = parse_blocks(cell_text);
    let mut pieces = Vec::new();
    let mut wrote = false;
    for block in &blocks {
        if let Block::Paragraph { inlines, .. } = block {
            if wrote {
                pieces.push(Piece::space("", ""));
            }
            pieces.extend(collect_from(inlines, style, None));
            wrote = true;
        }
    }
    if !wrote {
        append_text(cell_text, &mut pieces, style, None);
    }
    pieces
}

fn append_pieces(painted: &mut String, pieces: &[Piece]) {
    for piece in pieces {
        if piece.hard {
            painted.push(' ');
        } else if piece.space {
            painted.push_str(&piece.open);
            painted.push(' ');
            painted.push_str(&piece.close);
        } else {
            painted.push_str(&piece.open);
            painted.push_str(&piece.visible);
            painted.push_str(&piece.close);
        }
    }
}

fn emit_heading(level: u8, inlines: &[Inline], out: &mut String, inner: i32) {
    let style = if level <= 2 {
        YELLOW_BIT | BOLD_BIT
    } else if level <= 4 {
        YELLOW_BIT | UNDER_BIT
    } else {
        YELLOW_BIT
    };
    emit_styled(&collect_from(inlines, style, None), out, inner);
    if level == 1 {
        out.push_str(DIM);
        push_repeat(out, '\u{2500}', inner);
        out.push_str(RESET);
        out.push('\n');
    }
}

fn emit_quote(children: &[Block], out: &mut String, inner: i32, list_depth: i32, quote_depth: i32) {
    let mut width = inner - (2 * quote_depth);
    if width < 8 {
        width = 8;
    }
    let mut inner_out = String::new();
    emit_blocks(children, &mut inner_out, width, list_depth, quote_depth, Parent::Quote);
    let marks = "> ".repeat(quote_depth as usize);
    let lines = split_keep(&inner_out);
    let mut i = 0;
    while i < lines.len() {
        if i == lines.len() - 1 && lines[i].is_empty() {
            i += 1;
            continue;
        }
        out.push_str(DIM);
        out.push_str(&marks);
        out.push_str(RESET);
        out.push_str(lines[i]);
        out.push('\n');
        i += 1;
    }
}

fn emit_list(
    ordered: bool,
    mut number: u64,
    delimiter: char,
    bullet: char,
    tight: bool,
    items: &[Vec<Block>],
    out: &mut String,
    inner: i32,
    list_depth: i32,
) {
    let pad = " ".repeat((list_depth.max(0) as usize) * 2);
    for item in items {
        let marker = if ordered {
            let text = format!("{number}{delimiter} ");
            number += 1;
            text
        } else {
            format!("{bullet} ")
        };
        emit_item(item, out, inner, list_depth, &pad, &marker, tight);
    }
}

fn emit_item(item: &[Block], out: &mut String, inner: i32, list_depth: i32, pad: &str, marker: &str, tight: bool) {
    let hang = (pad.len() + marker.len()) as i32;
    let mut width = inner - hang;
    if width < 8 {
        width = 8;
    }
    let hang_pad = " ".repeat(hang.max(0) as usize);
    let mut first = true;
    for child in item {
        let prefix = if first {
            format!("{pad}{marker}")
        } else {
            hang_pad.clone()
        };
        match child {
            Block::Paragraph { source, inlines } if first => {
                let mut block = String::new();
                emit_paragraph(source, inlines, &mut block, width, Peel::Task);
                prefix_hang(out, &block, &prefix, &hang_pad);
                first = false;
            }
            Block::Bullet { marker: bullet, tight: child_tight, items } => {
                let mut block = String::new();
                emit_list(false, 1, '.', *bullet, *child_tight, items, &mut block, inner - pad.len() as i32, list_depth + 1);
                prefix_hang(out, &block, &prefix, &hang_pad);
                first = false;
            }
            Block::Ordered { start, delim, tight: child_tight, items } => {
                let mut block = String::new();
                emit_list(true, *start, *delim, '-', *child_tight, items, &mut block, inner - pad.len() as i32, list_depth + 1);
                prefix_hang(out, &block, &prefix, &hang_pad);
                first = false;
            }
            _ => {
                let mut block = String::new();
                let peel = if first && matches!(child, Block::Paragraph { .. }) {
                    Peel::Task
                } else {
                    Peel::None
                };
                emit_block(child, &mut block, width, list_depth + 1, 0, peel);
                prefix_hang(out, &block, &prefix, &hang_pad);
                first = false;
            }
        }
    }
    if !tight {
        out.push('\n');
    }
}

fn prefix_hang(out: &mut String, block: &str, first: &str, rest: &str) {
    let lines = split_keep(block);
    let mut i = 0;
    let mut used = false;
    while i < lines.len() {
        if i == lines.len() - 1 && lines[i].is_empty() {
            i += 1;
            continue;
        }
        if !used {
            out.push_str(first);
            used = true;
        } else {
            out.push_str(rest);
        }
        out.push_str(lines[i]);
        out.push('\n');
        i += 1;
    }
}

fn emit_fence(info: &str, literal: &str, out: &mut String) {
    let trimmed = info.trim();
    if !trimmed.is_empty() {
        out.push_str(DIM);
        out.push_str(trimmed);
        out.push_str(RESET);
        out.push('\n');
    }
    emit_literal(literal, out, Some(SOFT));
}

fn emit_literal(literal: &str, out: &mut String, color: Option<&str>) {
    let Some(color) = color else {
        out.push_str(literal);
        if !literal.ends_with('\n') {
            out.push('\n');
        }
        return;
    };
    let lines = split_keep(literal);
    let mut i = 0;
    while i < lines.len() {
        if i == lines.len() - 1 && lines[i].is_empty() && literal.ends_with('\n') {
            i += 1;
            continue;
        }
        out.push_str(color);
        out.push_str(lines[i]);
        out.push_str(RESET);
        out.push('\n');
        i += 1;
    }
}

fn emit_styled(pieces: &[Piece], out: &mut String, width: i32) {
    let use_width = if width < 8 { 8 } else { width };
    let mut line = String::new();
    let mut col = 0i32;
    let mut i = 0;
    while i < pieces.len() {
        let piece = &pieces[i];
        if piece.hard {
            out.push_str(&line);
            out.push('\n');
            line.clear();
            col = 0;
            i += 1;
            continue;
        }
        if piece.space {
            if col > 0 && col < use_width {
                line.push_str(&piece.open);
                line.push(' ');
                line.push_str(&piece.close);
                col += 1;
            }
            i += 1;
            continue;
        }
        let len = java_len(&piece.visible) as i32;
        if col > 0 && col + len > use_width {
            out.push_str(&line);
            out.push('\n');
            line.clear();
            col = 0;
        }
        if len > use_width && col == 0 {
            let mut at = 0i32;
            while at < len {
                let mut take = len - at;
                if take > use_width {
                    take = use_width;
                }
                line.push_str(&piece.open);
                line.push_str(&java_substring(&piece.visible, at as usize, (at + take) as usize));
                line.push_str(&piece.close);
                at += take;
                if at < len {
                    out.push_str(&line);
                    out.push('\n');
                    line.clear();
                } else {
                    col = take;
                }
            }
        } else {
            line.push_str(&piece.open);
            line.push_str(&piece.visible);
            line.push_str(&piece.close);
            col += len;
        }
        i += 1;
    }
    if !line.is_empty() {
        out.push_str(&line);
        out.push('\n');
    }
}

fn collect_from(inlines: &[Inline], style: i32, link: Option<&str>) -> Vec<Piece> {
    let mut pieces = Vec::new();
    for inline in inlines {
        match inline {
            Inline::Text(literal) => append_text(literal, &mut pieces, style, link),
            Inline::Soft => pieces.push(Piece::space(&open_for(style, link), &close_for(link))),
            Inline::Hard => pieces.push(Piece::hard()),
            Inline::Code(literal) => append_text(literal, &mut pieces, CODE_BIT, None),
            Inline::Html(literal) => append_text(literal, &mut pieces, DIM_BIT, None),
            Inline::Emph(children) => pieces.extend(collect_from(children, style | ITALIC_BIT, link)),
            Inline::Strong(children) => pieces.extend(collect_from(children, style | BOLD_BIT, link)),
            Inline::Link { dest, children } => {
                let label = collect_from(children, style, Some(dest));
                if label.is_empty() {
                    append_text(dest, &mut pieces, style, Some(dest));
                } else {
                    pieces.extend(label);
                }
            }
            Inline::Image { dest, children } => {
                pieces.push(Piece::word("[image] ", &open_for(DIM_BIT, None), &close_for(None)));
                let alt = collect_from(children, style, Some(dest));
                if alt.is_empty() && !dest.is_empty() {
                    append_text(dest, &mut pieces, style, Some(dest));
                } else {
                    pieces.extend(alt);
                }
            }
            Inline::Group(children) => pieces.extend(collect_from(children, style, link)),
        }
    }
    pieces
}

fn append_text(literal: &str, pieces: &mut Vec<Piece>, style: i32, link: Option<&str>) {
    if literal.is_empty() {
        return;
    }
    if link.is_some() {
        append_runs(literal, pieces, style, link);
        return;
    }
    let mut i = 0usize;
    let len = java_len(literal);
    while i < len {
        let http = index_of_http(literal, i);
        if http < 0 {
            append_runs(&java_substring(literal, i, len), pieces, style, None);
            return;
        }
        let http = http as usize;
        if http > i {
            append_runs(&java_substring(literal, i, http), pieces, style, None);
        }
        let end = extend_url(literal, http);
        let raw_url = java_substring(literal, http, end);
        let url = trim_trailing_punct(&raw_url);
        if java_len(&url) >= 8 && !url.contains('\n') && !url.contains('\r') {
            append_runs(&url, pieces, style, Some(&url));
            if java_len(&url) < java_len(&raw_url) {
                append_runs(&java_substring(&raw_url, java_len(&url), java_len(&raw_url)), pieces, style, None);
            }
        } else {
            append_runs(&raw_url, pieces, style, None);
        }
        i = end;
    }
}

fn append_runs(literal: &str, pieces: &mut Vec<Piece>, style: i32, link: Option<&str>) {
    let open = open_for(style, link);
    let close = close_for(link);
    let units = utf16(literal);
    let mut i = 0;
    while i < units.len() {
        let c = units[i];
        if c == u16::from(b' ') || c == u16::from(b'\t') {
            pieces.push(Piece::space(&open, &close));
            i += 1;
            continue;
        }
        let mut end = i + 1;
        while end < units.len() {
            let n = units[end];
            if n == u16::from(b' ') || n == u16::from(b'\t') {
                break;
            }
            end += 1;
        }
        pieces.push(Piece::word(&from_utf16(&units[i..end]), &open, &close));
        i = end;
    }
}

fn open_for(style: i32, link: Option<&str>) -> String {
    if let Some(link) = link {
        let mut open = String::new();
        open.push_str(PURPLE);
        open.push_str(OSC_OPEN);
        open.push_str(link);
        open.push(BEL);
        return open;
    }
    if style & CODE_BIT != 0 {
        return SOFT.to_string();
    }
    if style & DIM_BIT != 0 {
        return DIM.to_string();
    }
    let mut open = String::new();
    let bold = style & BOLD_BIT != 0;
    let italic = style & ITALIC_BIT != 0;
    if bold && italic {
        open.push_str(BOLD_ITALIC);
    } else if bold {
        open.push_str(BOLD);
    } else if italic {
        open.push_str(ITALIC);
    }
    if style & UNDER_BIT != 0 {
        open.push_str(UNDERLINE);
    }
    if style & YELLOW_BIT != 0 {
        open.push_str(YELLOW);
    }
    open
}

fn close_for(link: Option<&str>) -> String {
    if link.is_some() {
        format!("{OSC_OPEN}{BEL}{RESET}")
    } else {
        RESET.to_string()
    }
}

fn frame(body: &str, columns: i32) -> String {
    let lines = split_keep(body);
    let mut widest = 0i32;
    for line in &lines {
        let seen = visible_width(line);
        if seen > widest {
            widest = seen;
        }
    }
    let mut frame_width = columns;
    if widest + 4 > frame_width {
        frame_width = widest + 4;
    }
    let inner = frame_width - 4;
    let mut out = String::new();
    let rule = repeat_string('\u{2500}', frame_width - 2);
    out.push_str(ORANGE);
    out.push('\u{250C}');
    out.push_str(&rule);
    out.push('\u{2510}');
    out.push_str(RESET);
    out.push('\n');
    let mut i = 0;
    while i < lines.len() {
        if i == lines.len() - 1 && lines[i].is_empty() {
            i += 1;
            continue;
        }
        let seen = visible_width(lines[i]);
        let mut pad = inner - seen;
        if pad < 0 {
            pad = 0;
        }
        out.push_str(ORANGE);
        out.push('\u{2502}');
        out.push_str(RESET);
        out.push(' ');
        out.push_str(lines[i]);
        push_repeat(&mut out, ' ', pad);
        out.push(' ');
        out.push_str(ORANGE);
        out.push('\u{2502}');
        out.push_str(RESET);
        out.push('\n');
        i += 1;
    }
    out.push_str(ORANGE);
    out.push('\u{2514}');
    out.push_str(&rule);
    out.push('\u{2518}');
    out.push_str(RESET);
    out.push('\n');
    out
}

fn visible_width(text: &str) -> i32 {
    let chars: Vec<char> = text.chars().collect();
    let mut count = 0i32;
    let mut i = 0;
    while i < chars.len() {
        let c = chars[i];
        if c == '\u{001b}' && i + 1 < chars.len() && chars[i + 1] == '[' {
            i += 2;
            while i < chars.len() && chars[i] != 'm' {
                i += 1;
            }
            if i < chars.len() {
                i += 1;
            }
            continue;
        }
        if c == '\u{001b}' && i + 1 < chars.len() && chars[i + 1] == ']' {
            i += 2;
            while i < chars.len() && chars[i] != BEL {
                i += 1;
            }
            if i < chars.len() {
                i += 1;
            }
            continue;
        }
        count += 1;
        i += 1;
    }
    count
}

fn index_of_http(text: &str, from: usize) -> i32 {
    let units = utf16(text);
    let http = find_units(&units, from, &utf16("http://"));
    let https = find_units(&units, from, &utf16("https://"));
    match (http, https) {
        (None, None) => -1,
        (None, Some(index)) => index as i32,
        (Some(index), None) => index as i32,
        (Some(http), Some(https)) => {
            if http < https {
                http as i32
            } else {
                https as i32
            }
        }
    }
}

fn extend_url(text: &str, start: usize) -> usize {
    let units = utf16(text);
    let mut i = start;
    while i < units.len() {
        let c = units[i];
        if c == u16::from(b' ') || c == u16::from(b'\t') || c == u16::from(b'\n') || c == u16::from(b'\r') {
            break;
        }
        i += 1;
    }
    i
}

fn trim_trailing_punct(url: &str) -> String {
    let units = utf16(url);
    let mut end = units.len();
    while end > 0 {
        let c = units[end - 1];
        if c == u16::from(b'.') || c == u16::from(b',') || c == u16::from(b';') || c == u16::from(b')') || c == u16::from(b']') {
            end -= 1;
            continue;
        }
        break;
    }
    from_utf16(&units[..end])
}

fn push_repeat(out: &mut String, c: char, count: i32) {
    if count < 1 {
        return;
    }
    let mut i = 0;
    while i < count {
        out.push(c);
        i += 1;
    }
}

fn repeat_string(c: char, count: i32) -> String {
    let mut out = String::new();
    push_repeat(&mut out, c, count);
    out
}

fn split_keep(text: &str) -> Vec<&str> {
    if text.is_empty() {
        return vec![""];
    }
    text.split('\n').collect()
}

fn java_len(text: &str) -> usize {
    text.encode_utf16().count()
}

fn java_substring(text: &str, start: usize, end: usize) -> String {
    u16_slice(text, start, end)
}

fn java_index_of(text: &str, needle: &str) -> Option<usize> {
    find_units(&utf16(text), 0, &utf16(needle))
}

fn unit_at(text: &str, index: usize) -> Option<u16> {
    text.encode_utf16().nth(index)
}

fn utf16(text: &str) -> Vec<u16> {
    text.encode_utf16().collect()
}

fn from_utf16(units: &[u16]) -> String {
    String::from_utf16_lossy(units)
}

fn u16_slice(text: &str, start: usize, end: usize) -> String {
    let units = utf16(text);
    let end = end.min(units.len());
    let start = start.min(end);
    from_utf16(&units[start..end])
}

fn find_units(hay: &[u16], from: usize, needle: &[u16]) -> Option<usize> {
    if needle.is_empty() || from > hay.len() {
        return None;
    }
    let mut i = from;
    while i + needle.len() <= hay.len() {
        if &hay[i..i + needle.len()] == needle {
            return Some(i);
        }
        i += 1;
    }
    None
}

fn code_point_len(text: &str) -> i32 {
    text.chars().count() as i32
}

fn offset_by_code_points(text: &str, index_u16: usize, count: usize) -> usize {
    let units = utf16(text);
    let mut i = index_u16.min(units.len());
    let mut left = count;
    while left > 0 && i < units.len() {
        let unit = units[i];
        if (0xD800..=0xDBFF).contains(&unit) && i + 1 < units.len() {
            i += 2;
        } else {
            i += 1;
        }
        left -= 1;
    }
    i
}

#[cfg(test)]
mod tests {
    use super::{feed_reply, matches, render};
    use aetheris_term::{Color, Grid};

    #[test]
    fn a_heading_is_structure_and_a_plain_line_is_not() {
        assert!(matches("# Title"));
        assert!(!matches("plain words"));
        assert!(!matches(""));
        assert!(!matches("   "));
    }

    #[test]
    fn the_frame_reaches_the_grid() {
        let mut grid = Grid::new(80, 24);
        feed_reply(&mut grid, "# Title", 80);
        let top = grid.visible_text(0);
        assert!(top.contains('\u{250C}'), "{top}");
        let cell = grid.visible_cell(0, 0).expect("corner");
        assert_eq!(cell.fg(), Color::Rgb(255, 102, 0));
        assert_eq!(cell.text(), "\u{250C}");
    }

    #[test]
    fn strikethrough_stays_literal() {
        let painted = render("~~gone~~", 80);
        assert!(painted.contains("~~gone~~"), "{painted}");
        assert!(!painted.contains("\u{001b}[9m"));
    }

    #[test]
    fn a_note_colon_line_writes_no_word() {
        let painted = render("> [!NOTE]: stay", 40);
        assert!(!painted.contains("NOTE"), "{painted}");
    }

    #[test]
    fn paints_match_the_java_renderer() {
        let root = std::path::Path::new(env!("CARGO_MANIFEST_DIR")).join("tests").join("markdown-gold");
        let mut widths = 0;
        for entry in std::fs::read_dir(&root).expect("gold") {
            let dir = entry.expect("entry").path();
            if !dir.is_dir() {
                continue;
            }
            let columns: i32 = std::fs::read_to_string(dir.join("columns.txt"))
                .expect("columns")
                .trim()
                .parse()
                .expect("columns");
            let index = std::fs::read_to_string(dir.join("index.tsv")).expect("index");
            for line in index.lines() {
                let mut parts = line.split('\t');
                let name = parts.next().expect("name");
                let matched = parts.next().expect("match");
                let raw = std::fs::read_to_string(dir.join(name)).expect(name);
                let expect = std::fs::read_to_string(dir.join(format!("{name}.out"))).expect(name);
                let painted = render(&raw, columns);
                assert_eq!(painted, expect, "{columns} {name}");
                assert_eq!(matches(&raw), matched == "true", "{columns} {name}");
            }
            widths += 1;
        }
        assert!(widths >= 3, "{widths}");
    }
}
/*****************************************************************************************
 * End of Class: markdown.rs 010127
 ****************************************************************************************/
