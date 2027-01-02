# Module markdown

[Rust tree](../index.md) · **aetheris-client**

**Source** `rust/aetheris/aetheris-client/src/markdown.rs`

The module paints one CommonMark reply as VT100 inside one orange box.

CommonMark is the dialect. The parser is `comrak` with the extensions off, so strikethrough, footnotes, and task-list nodes stay out. A pipe table stays a paragraph and is drawn here. Prose wrap counts UTF-16 code units, the way Java `String.length` counts. Grid wrap and the visible width count one code point as one cell. The SSH paint loops do not call this module. Those bytes are already painted.

| | |
| --- | --- |
| **Specification** | L40 aa-sdd-source-prose.md |
| **Author** | clayl (2027-01-01) |

## Type Summary

| Modifier and Type | Member | Description |
| --- | --- | --- |
| enum | [`Parent`](markdown/enum.Parent.md) |  |
| enum | [`Peel`](markdown/enum.Peel.md) |  |
| enum | [`Block`](markdown/enum.Block.md) |  |
| enum | [`Inline`](markdown/enum.Inline.md) |  |
| struct | [`Piece`](markdown/struct.Piece.md) |  |
| struct | [`TableModel`](markdown/struct.TableModel.md) |  |

## Constant Summary

| Modifier and Type | Member | Description |
| --- | --- | --- |
| const | [`ORANGE`](#constant-orange) |  |
| const | [`SAPPHIRE`](#constant-sapphire) |  |
| const | [`YELLOW`](#constant-yellow) |  |
| const | [`RESET`](#constant-reset) |  |
| const | [`BOLD`](#constant-bold) |  |
| const | [`ITALIC`](#constant-italic) |  |
| const | [`BOLD_ITALIC`](#constant-bold_italic) |  |
| const | [`UNDERLINE`](#constant-underline) |  |
| const | [`DIM`](#constant-dim) |  |
| const | [`SOFT`](#constant-soft) |  |
| const | [`PURPLE`](#constant-purple) |  |
| const | [`OSC_OPEN`](#constant-osc_open) |  |
| const | [`BEL`](#constant-bel) |  |
| const | [`YELLOW_BIT`](#constant-yellow_bit) |  |
| const | [`BOLD_BIT`](#constant-bold_bit) |  |
| const | [`ITALIC_BIT`](#constant-italic_bit) |  |
| const | [`UNDER_BIT`](#constant-under_bit) |  |
| const | [`CODE_BIT`](#constant-code_bit) |  |
| const | [`DIM_BIT`](#constant-dim_bit) |  |
| const | [`ALIGN_LEFT`](#constant-align_left) |  |
| const | [`ALIGN_RIGHT`](#constant-align_right) |  |
| const | [`ALIGN_CENTER`](#constant-align_center) |  |

## Function Summary

| Modifier and Type | Member | Description |
| --- | --- | --- |
| fn | [`render`](#function-render) | The `render` function paints one reply at `columns`. |
| fn | [`feed_reply`](#function-feed_reply) | The `feed_reply` function paints one raw reply and writes the bytes into the grid. |
| fn | [`matches`](#function-matches) | The `matches` function reports whether the reply carries CommonMark structure. |
| fn | [`parser_options`](#function-parser_options) |  |
| fn | [`contains_structure`](#function-contains_structure) |  |
| fn | [`is_structure`](#function-is_structure) |  |
| fn | [`parse_blocks`](#function-parse_blocks) |  |
| fn | [`convert_block`](#function-convert_block) |  |
| fn | [`convert_children`](#function-convert_children) |  |
| fn | [`list_items`](#function-list_items) |  |
| fn | [`convert_inlines`](#function-convert_inlines) |  |
| fn | [`convert_inline`](#function-convert_inline) |  |
| fn | [`block_source`](#function-block_source) |  |
| fn | [`source_lines`](#function-source_lines) |  |
| fn | [`emit_blocks`](#function-emit_blocks) |  |
| fn | [`emit_block`](#function-emit_block) |  |
| fn | [`emit_paragraph`](#function-emit_paragraph) |  |
| fn | [`paragraph_pieces`](#function-paragraph_pieces) |  |
| fn | [`task_pieces`](#function-task_pieces) |  |
| fn | [`task_cut`](#function-task_cut) |  |
| fn | [`alert_pieces`](#function-alert_pieces) |  |
| fn | [`alert_word`](#function-alert_word) |  |
| fn | [`alert_cut`](#function-alert_cut) |  |
| fn | [`parse_table`](#function-parse_table) |  |
| fn | [`is_separator`](#function-is_separator) |  |
| fn | [`split_row`](#function-split_row) |  |
| fn | [`emit_grid`](#function-emit_grid) |  |
| fn | [`fit_widths`](#function-fit_widths) |  |
| fn | [`emit_wrapped`](#function-emit_wrapped) |  |
| fn | [`wrap_pieces`](#function-wrap_pieces) |  |
| fn | [`emit_rule`](#function-emit_rule) |  |
| fn | [`emit_cells`](#function-emit_cells) |  |
| fn | [`read_align`](#function-read_align) |  |
| fn | [`align_of`](#function-align_of) |  |
| fn | [`is_sep_line`](#function-is_sep_line) |  |
| fn | [`split_cells`](#function-split_cells) |  |
| fn | [`paint_pieces`](#function-paint_pieces) |  |
| fn | [`cell_pieces`](#function-cell_pieces) |  |
| fn | [`append_pieces`](#function-append_pieces) |  |
| fn | [`emit_heading`](#function-emit_heading) |  |
| fn | [`emit_quote`](#function-emit_quote) |  |
| fn | [`emit_list`](#function-emit_list) |  |
| fn | [`emit_item`](#function-emit_item) |  |
| fn | [`prefix_hang`](#function-prefix_hang) |  |
| fn | [`emit_fence`](#function-emit_fence) |  |
| fn | [`emit_literal`](#function-emit_literal) |  |
| fn | [`emit_styled`](#function-emit_styled) |  |
| fn | [`collect_from`](#function-collect_from) |  |
| fn | [`append_text`](#function-append_text) |  |
| fn | [`append_runs`](#function-append_runs) |  |
| fn | [`open_for`](#function-open_for) |  |
| fn | [`close_for`](#function-close_for) |  |
| fn | [`frame`](#function-frame) |  |
| fn | [`visible_width`](#function-visible_width) |  |
| fn | [`index_of_http`](#function-index_of_http) |  |
| fn | [`extend_url`](#function-extend_url) |  |
| fn | [`trim_trailing_punct`](#function-trim_trailing_punct) |  |
| fn | [`push_repeat`](#function-push_repeat) |  |
| fn | [`repeat_string`](#function-repeat_string) |  |
| fn | [`split_keep`](#function-split_keep) |  |
| fn | [`java_len`](#function-java_len) |  |
| fn | [`java_substring`](#function-java_substring) |  |
| fn | [`java_index_of`](#function-java_index_of) |  |
| fn | [`unit_at`](#function-unit_at) |  |
| fn | [`utf16`](#function-utf16) |  |
| fn | [`from_utf16`](#function-from_utf16) |  |
| fn | [`u16_slice`](#function-u16_slice) |  |
| fn | [`find_units`](#function-find_units) |  |
| fn | [`code_point_len`](#function-code_point_len) |  |
| fn | [`offset_by_code_points`](#function-offset_by_code_points) |  |

## Constant Detail

### ORANGE

<a id="constant-orange"></a>

```rust
const ORANGE: &str = "\u{001b}[38;2;255;102;0m";
```

### SAPPHIRE

<a id="constant-sapphire"></a>

```rust
const SAPPHIRE: &str = "\u{001b}[38;2;46;134;255m";
```

### YELLOW

<a id="constant-yellow"></a>

```rust
const YELLOW: &str = "\u{001b}[93m";
```

### RESET

<a id="constant-reset"></a>

```rust
const RESET: &str = "\u{001b}[0m";
```

### BOLD

<a id="constant-bold"></a>

```rust
const BOLD: &str = "\u{001b}[1m";
```

### ITALIC

<a id="constant-italic"></a>

```rust
const ITALIC: &str = "\u{001b}[3m";
```

### BOLD_ITALIC

<a id="constant-bold_italic"></a>

```rust
const BOLD_ITALIC: &str = "\u{001b}[1;3m";
```

### UNDERLINE

<a id="constant-underline"></a>

```rust
const UNDERLINE: &str = "\u{001b}[4m";
```

### DIM

<a id="constant-dim"></a>

```rust
const DIM: &str = "\u{001b}[90m";
```

### SOFT

<a id="constant-soft"></a>

```rust
const SOFT: &str = "\u{001b}[38;5;250m";
```

### PURPLE

<a id="constant-purple"></a>

```rust
const PURPLE: &str = "\u{001b}[35m";
```

### OSC_OPEN

<a id="constant-osc_open"></a>

```rust
const OSC_OPEN: &str = "\u{001b}]8;;";
```

### BEL

<a id="constant-bel"></a>

```rust
const BEL: char = '\u{0007}';
```

### YELLOW_BIT

<a id="constant-yellow_bit"></a>

```rust
const YELLOW_BIT: i32 = 1;
```

### BOLD_BIT

<a id="constant-bold_bit"></a>

```rust
const BOLD_BIT: i32 = 2;
```

### ITALIC_BIT

<a id="constant-italic_bit"></a>

```rust
const ITALIC_BIT: i32 = 4;
```

### UNDER_BIT

<a id="constant-under_bit"></a>

```rust
const UNDER_BIT: i32 = 8;
```

### CODE_BIT

<a id="constant-code_bit"></a>

```rust
const CODE_BIT: i32 = 16;
```

### DIM_BIT

<a id="constant-dim_bit"></a>

```rust
const DIM_BIT: i32 = 32;
```

### ALIGN_LEFT

<a id="constant-align_left"></a>

```rust
const ALIGN_LEFT: i32 = 0;
```

### ALIGN_RIGHT

<a id="constant-align_right"></a>

```rust
const ALIGN_RIGHT: i32 = 1;
```

### ALIGN_CENTER

<a id="constant-align_center"></a>

```rust
const ALIGN_CENTER: i32 = 2;
```

## Function Detail

### render

<a id="function-render"></a>

```rust
pub fn render(raw: &str, columns: i32) -> String
```

The `render` function paints one reply at `columns`.
A column width below 12 still uses an inner width of 8. Body color stays off. The frame is orange.

### feed_reply

<a id="function-feed_reply"></a>

```rust
pub fn feed_reply(grid: &mut aetheris_term::Grid, raw: &str, columns: i32)
```

The `feed_reply` function paints one raw reply and writes the bytes into the grid.
`grid` is the window. `raw` is the assistant text. `columns` is the view width of this turn.
The call reaches `aetheris_term::Grid::feed`. A later resize does not call this function again.

### matches

<a id="function-matches"></a>

```rust
pub fn matches(raw: &str) -> bool
```

The `matches` function reports whether the reply carries CommonMark structure.
A blank reply returns false. A heading, a list, a quote, a fence, a break, raw HTML, emphasis, a code span, a link, or an image returns true. A reply of only plain paragraphs returns false.

### parser_options

<a id="function-parser_options"></a>

```rust
fn parser_options() -> Options<'static>
```

### contains_structure

<a id="function-contains_structure"></a>

```rust
fn contains_structure<'a>(node: &'a AstNode<'a>) -> bool
```

### is_structure

<a id="function-is_structure"></a>

```rust
fn is_structure(value: &NodeValue) -> bool
```

### parse_blocks

<a id="function-parse_blocks"></a>

```rust
fn parse_blocks(source: &str) -> Vec<Block>
```

### convert_block

<a id="function-convert_block"></a>

```rust
fn convert_block<'a>(node: &'a AstNode<'a>, source: &str) -> Block
```

### convert_children

<a id="function-convert_children"></a>

```rust
fn convert_children<'a>(node: &'a AstNode<'a>, source: &str) -> Vec<Block>
```

### list_items

<a id="function-list_items"></a>

```rust
fn list_items<'a>(node: &'a AstNode<'a>, source: &str) -> Vec<Vec<Block>>
```

### convert_inlines

<a id="function-convert_inlines"></a>

```rust
fn convert_inlines<'a>(node: &'a AstNode<'a>) -> Vec<Inline>
```

### convert_inline

<a id="function-convert_inline"></a>

```rust
fn convert_inline<'a>(node: &'a AstNode<'a>) -> Inline
```

### block_source

<a id="function-block_source"></a>

```rust
fn block_source(source: &str, pos: Sourcepos) -> String
```

### source_lines

<a id="function-source_lines"></a>

```rust
fn source_lines(source: &str) -> Vec<&str>
```

### emit_blocks

<a id="function-emit_blocks"></a>

```rust
fn emit_blocks(blocks: &[Block], out: &mut String, inner: i32, list_depth: i32, quote_depth: i32, parent: Parent)
```

### emit_block

<a id="function-emit_block"></a>

```rust
fn emit_block(block: &Block, out: &mut String, inner: i32, list_depth: i32, quote_depth: i32, peel: Peel)
```

### emit_paragraph

<a id="function-emit_paragraph"></a>

```rust
fn emit_paragraph(source: &str, inlines: &[Inline], out: &mut String, inner: i32, peel: Peel)
```

### paragraph_pieces

<a id="function-paragraph_pieces"></a>

```rust
fn paragraph_pieces(inlines: &[Inline], peel: Peel) -> Vec<Piece>
```

### task_pieces

<a id="function-task_pieces"></a>

```rust
fn task_pieces(inlines: &[Inline]) -> Option<Vec<Piece>>
```

### task_cut

<a id="function-task_cut"></a>

```rust
fn task_cut(literal: &str) -> usize
```

### alert_pieces

<a id="function-alert_pieces"></a>

```rust
fn alert_pieces(inlines: &[Inline]) -> Option<Vec<Piece>>
```

### alert_word

<a id="function-alert_word"></a>

```rust
fn alert_word(literal: &str) -> Option<&'static str>
```

### alert_cut

<a id="function-alert_cut"></a>

```rust
fn alert_cut(literal: &str, word: Option<&str>) -> usize
```

### parse_table

<a id="function-parse_table"></a>

```rust
fn parse_table(raw: &str) -> Option<TableModel>
```

### is_separator

<a id="function-is_separator"></a>

```rust
fn is_separator(line: &str) -> bool
```

### split_row

<a id="function-split_row"></a>

```rust
fn split_row(line: &str) -> Vec<String>
```

### emit_grid

<a id="function-emit_grid"></a>

```rust
fn emit_grid(model: &TableModel, out: &mut String, inner: i32, block: &str)
```

### fit_widths

<a id="function-fit_widths"></a>

```rust
fn fit_widths(natural: &[i32], inner: i32) -> Vec<i32>
```

### emit_wrapped

<a id="function-emit_wrapped"></a>

```rust
fn emit_wrapped(out: &mut String, cells: &[Vec<Piece>], widths: &[i32], align: &[i32])
```

### wrap_pieces

<a id="function-wrap_pieces"></a>

```rust
fn wrap_pieces(pieces: &[Piece], width: i32) -> Vec<String>
```

### emit_rule

<a id="function-emit_rule"></a>

```rust
fn emit_rule(out: &mut String, widths: &[i32], left: char, mid: char, right: char)
```

### emit_cells

<a id="function-emit_cells"></a>

```rust
fn emit_cells(out: &mut String, cells: &[String], widths: &[i32], align: &[i32])
```

### read_align

<a id="function-read_align"></a>

```rust
fn read_align(block: &str, cols: usize) -> Vec<i32>
```

### align_of

<a id="function-align_of"></a>

```rust
fn align_of(cell: &str) -> i32
```

### is_sep_line

<a id="function-is_sep_line"></a>

```rust
fn is_sep_line(line: &str) -> bool
```

### split_cells

<a id="function-split_cells"></a>

```rust
fn split_cells(line: &str) -> Vec<String>
```

### paint_pieces

<a id="function-paint_pieces"></a>

```rust
fn paint_pieces(pieces: &[Piece]) -> String
```

### cell_pieces

<a id="function-cell_pieces"></a>

```rust
fn cell_pieces(cell_text: &str, style: i32) -> Vec<Piece>
```

### append_pieces

<a id="function-append_pieces"></a>

```rust
fn append_pieces(painted: &mut String, pieces: &[Piece])
```

### emit_heading

<a id="function-emit_heading"></a>

```rust
fn emit_heading(level: u8, inlines: &[Inline], out: &mut String, inner: i32)
```

### emit_quote

<a id="function-emit_quote"></a>

```rust
fn emit_quote(children: &[Block], out: &mut String, inner: i32, list_depth: i32, quote_depth: i32)
```

### emit_list

<a id="function-emit_list"></a>

```rust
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
)
```

### emit_item

<a id="function-emit_item"></a>

```rust
fn emit_item(item: &[Block], out: &mut String, inner: i32, list_depth: i32, pad: &str, marker: &str, tight: bool)
```

### prefix_hang

<a id="function-prefix_hang"></a>

```rust
fn prefix_hang(out: &mut String, block: &str, first: &str, rest: &str)
```

### emit_fence

<a id="function-emit_fence"></a>

```rust
fn emit_fence(info: &str, literal: &str, out: &mut String)
```

### emit_literal

<a id="function-emit_literal"></a>

```rust
fn emit_literal(literal: &str, out: &mut String, color: Option<&str>)
```

### emit_styled

<a id="function-emit_styled"></a>

```rust
fn emit_styled(pieces: &[Piece], out: &mut String, width: i32)
```

### collect_from

<a id="function-collect_from"></a>

```rust
fn collect_from(inlines: &[Inline], style: i32, link: Option<&str>) -> Vec<Piece>
```

### append_text

<a id="function-append_text"></a>

```rust
fn append_text(literal: &str, pieces: &mut Vec<Piece>, style: i32, link: Option<&str>)
```

### append_runs

<a id="function-append_runs"></a>

```rust
fn append_runs(literal: &str, pieces: &mut Vec<Piece>, style: i32, link: Option<&str>)
```

### open_for

<a id="function-open_for"></a>

```rust
fn open_for(style: i32, link: Option<&str>) -> String
```

### close_for

<a id="function-close_for"></a>

```rust
fn close_for(link: Option<&str>) -> String
```

### frame

<a id="function-frame"></a>

```rust
fn frame(body: &str, columns: i32) -> String
```

### visible_width

<a id="function-visible_width"></a>

```rust
fn visible_width(text: &str) -> i32
```

### index_of_http

<a id="function-index_of_http"></a>

```rust
fn index_of_http(text: &str, from: usize) -> i32
```

### extend_url

<a id="function-extend_url"></a>

```rust
fn extend_url(text: &str, start: usize) -> usize
```

### trim_trailing_punct

<a id="function-trim_trailing_punct"></a>

```rust
fn trim_trailing_punct(url: &str) -> String
```

### push_repeat

<a id="function-push_repeat"></a>

```rust
fn push_repeat(out: &mut String, c: char, count: i32)
```

### repeat_string

<a id="function-repeat_string"></a>

```rust
fn repeat_string(c: char, count: i32) -> String
```

### split_keep

<a id="function-split_keep"></a>

```rust
fn split_keep(text: &str) -> Vec<&str>
```

### java_len

<a id="function-java_len"></a>

```rust
fn java_len(text: &str) -> usize
```

### java_substring

<a id="function-java_substring"></a>

```rust
fn java_substring(text: &str, start: usize, end: usize) -> String
```

### java_index_of

<a id="function-java_index_of"></a>

```rust
fn java_index_of(text: &str, needle: &str) -> Option<usize>
```

### unit_at

<a id="function-unit_at"></a>

```rust
fn unit_at(text: &str, index: usize) -> Option<u16>
```

### utf16

<a id="function-utf16"></a>

```rust
fn utf16(text: &str) -> Vec<u16>
```

### from_utf16

<a id="function-from_utf16"></a>

```rust
fn from_utf16(units: &[u16]) -> String
```

### u16_slice

<a id="function-u16_slice"></a>

```rust
fn u16_slice(text: &str, start: usize, end: usize) -> String
```

### find_units

<a id="function-find_units"></a>

```rust
fn find_units(hay: &[u16], from: usize, needle: &[u16]) -> Option<usize>
```

### code_point_len

<a id="function-code_point_len"></a>

```rust
fn code_point_len(text: &str) -> i32
```

### offset_by_code_points

<a id="function-offset_by_code_points"></a>

```rust
fn offset_by_code_points(text: &str, index_u16: usize, count: usize) -> usize
```

---

Copyright 2026 Clay Lambert. MIT License.
Generated by `rust_javadoc_md.py` from the Rust doc comments.
