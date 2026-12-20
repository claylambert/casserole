//! The badge painted on the graph. The letters are INTENT SHAPE GRAPH.
//! `ui` allocates a 176 by 28 rectangle, fills a vertical blend from `TOP` to `BOTTOM`, strokes `EDGE`, and draws the letters in `INK`.
//! It does not change the model and it does not take a click.

/// Top of the Java gradient.
pub const TOP: [u8; 3] = [0x99, 0x44, 0x44];
/// Bottom of the Java gradient.
pub const BOTTOM: [u8; 3] = [0x66, 0x2E, 0x2E];
/// The orange edge. The canvas frame wears this ink.
pub const EDGE: [u8; 3] = [0xFF, 0x66, 0x00];
/// The letters. Node letters and the inspector wear this ink.
pub const INK: [u8; 3] = [0xE0, 0xF4, 0xFF];
/// Swing arc 8 is the diameter. egui stores the radius.
pub const RADIUS: u8 = 4;

/// The `ui` function paints the INTENT SHAPE GRAPH badge.
/// It allocates a 176 by 28 rectangle on `ui` with hover sense. When that rectangle is visible it paints a gradient from `TOP` to `BOTTOM` at `RADIUS`, strokes `EDGE` inside the rectangle, and draws `INTENT SHAPE GRAPH` at the left center plus 8 pixels in a 14-point proportional font and `INK`.
/// It discards the allocate response. It does not change the model. It returns the rectangle.
pub fn ui(ui: &mut egui::Ui) -> egui::Rect {
    let (rect, _) = ui.allocate_exact_size(egui::vec2(176.0, 28.0), egui::Sense::hover());
    if ui.is_rect_visible(rect) {
        let painter = ui.painter();
        paint_gradient(painter, rect, RADIUS as f32, TOP, BOTTOM);
        painter.rect_stroke(
            rect,
            RADIUS,
            egui::Stroke::new(1.0, rgb(EDGE)),
            egui::StrokeKind::Inside,
        );
        painter.text(
            rect.left_center() + egui::vec2(8.0, 0.0),
            egui::Align2::LEFT_CENTER,
            "INTENT SHAPE GRAPH",
            egui::FontId::proportional(14.0),
            rgb(INK),
        );
    }
    rect
}

/// The `paint_gradient` function fills `rect` with a vertical blend.
/// A `rect` shorter than 1 or narrower than 1 returns without painting. Otherwise it walks `y` from the top by one pixel at a time. Each row uses the midpoint to mix `top` toward `bottom`, insets the row with `row_inset` for `radius`, and fills that row when its width is above zero. The walk stops at the bottom.
/// It does not stroke `rect` and it does not change `rect`. `painter` receives the fills. It returns nothing.
pub(crate) fn paint_gradient(
    painter: &egui::Painter,
    rect: egui::Rect,
    radius: f32,
    top: [u8; 3],
    bottom: [u8; 3],
) {
    if rect.height() < 1.0 || rect.width() < 1.0 {
        return;
    }
    let mut y = rect.top();
    while y < rect.bottom() - 0.01 {
        let y1 = (y + 1.0).min(rect.bottom());
        let mid = (y + y1) * 0.5;
        let t = ((mid - rect.top()) / rect.height()).clamp(0.0, 1.0);
        let inset = row_inset(rect, radius, mid);
        let row = egui::Rect::from_min_max(
            egui::pos2(rect.left() + inset, y),
            egui::pos2(rect.right() - inset, y1),
        );
        if row.width() > 0.0 {
            painter.rect_filled(row, 0.0, mix(top, bottom, t));
        }
        y = y1;
    }
}

/// The `row_inset` function returns how far a gradient row pulls in at `y`.
/// `radius` is capped at half of `rect`'s width and half of its height. A capped radius of zero or less returns 0. Above the top curve, or below the bottom curve, the inset is `radius` minus the circle's horizontal inside edge. A `y` on the straight side returns 0.
/// It does not paint. It returns that inset.
fn row_inset(rect: egui::Rect, radius: f32, y: f32) -> f32 {
    let radius = radius.min(rect.width() * 0.5).min(rect.height() * 0.5);
    if radius <= 0.0 {
        return 0.0;
    }
    let above = (rect.top() + radius) - y;
    let below = y - (rect.bottom() - radius);
    let dy = if above > 0.0 { above } else if below > 0.0 { below } else { 0.0 };
    if dy <= 0.0 {
        return 0.0;
    }
    let inside = (radius * radius - dy * dy).max(0.0).sqrt();
    radius - inside
}

/// The `mix` function blends `top` toward `bottom`.
/// It mixes channel 0, channel 1, and channel 2 with `channel` at `t`, then builds a color with `rgb`.
/// It does not change `top` or `bottom`. It returns that color.
fn mix(top: [u8; 3], bottom: [u8; 3], t: f32) -> egui::Color32 {
    rgb([
        channel(top[0], bottom[0], t),
        channel(top[1], bottom[1], t),
        channel(top[2], bottom[2], t),
    ])
}

/// The `channel` function blends one byte from `top` toward `bottom`.
/// It adds `t` times the distance from `top` to `bottom`, rounds, and clamps the result to 0 through 255.
/// It does not change `top` or `bottom`. It returns that byte.
fn channel(top: u8, bottom: u8, t: f32) -> u8 {
    (top as f32 + (bottom as f32 - top as f32) * t).round().clamp(0.0, 255.0) as u8
}

/// The `rgb` function builds a color from `c`.
/// Index 0 is red, index 1 is green, and index 2 is blue.
/// It does not change `c`. It returns that color.
fn rgb(c: [u8; 3]) -> egui::Color32 {
    egui::Color32::from_rgb(c[0], c[1], c[2])
}

#[cfg(test)]
mod tests {
    use super::*;

    /// The `walk` function opens a nested shape list and visits every other shape.
    /// A vector shape is not passed to `visit`. Each of its children is passed to `walk`. Any other shape is passed to `visit` and is not opened.
    /// It does not change `shape`. It returns nothing.
    fn walk(shape: &egui::Shape, visit: &mut dyn FnMut(&egui::Shape)) {
        match shape {
            egui::Shape::Vec(list) => {
                for child in list {
                    walk(child, visit);
                }
            }
            other => visit(other),
        }
    }

    /// The `the_intent_badge_wears_the_java_red` test paints the badge and reads the shapes.
    /// It runs `ui` in a central panel, clears the texture delta, and takes the shapes. Filled rows keep the highest and lowest red. A stroke in `EDGE` with radius `RADIUS` marks the edge. The text `INTENT SHAPE GRAPH` in `INK` marks the letters.
    /// It does not change `TOP` or `BOTTOM`. It returns nothing. The assertions require more than 8 filled rows, a high red of at least `0x90`, a low red of at most `0x70`, the edge, and the letters.
    #[test]
    fn the_intent_badge_wears_the_java_red() {
        let ctx = egui::Context::default();
        let mut output = ctx.run_ui(egui::RawInput::default(), |ctx| {
            egui::CentralPanel::default().show(ctx, |panel| {
                let _ = ui(panel);
            });
        });
        output.textures_delta.clear();
        let shapes = std::mem::take(&mut output.shapes);
        let mut high = 0u8;
        let mut low = 255u8;
        let mut rows = 0;
        let mut edge = false;
        let mut ink = false;
        for clipped in &shapes {
            walk(&clipped.shape, &mut |shape| match shape {
                egui::Shape::Rect(rect) if rect.fill.a() > 0 => {
                    rows += 1;
                    high = high.max(rect.fill.r());
                    low = low.min(rect.fill.r());
                }
                egui::Shape::Rect(rect)
                    if rect.stroke.color == rgb(EDGE) && rect.corner_radius == egui::CornerRadius::same(RADIUS) =>
                {
                    edge = true;
                }
                egui::Shape::Text(text)
                    if text.galley.text() == "INTENT SHAPE GRAPH" && text.fallback_color == rgb(INK) =>
                {
                    ink = true;
                }
                _ => {}
            });
        }
        assert!(rows > 8, "the badge is one flat fill");
        assert!(high >= 0x90, "top {high}");
        assert!(low <= 0x70, "bottom {low}");
        assert!(edge, "the orange edge");
        assert!(ink, "the letter ink");
    }
}
/*****************************************************************************************
 * End of Class: mark.rs 122026
 ****************************************************************************************/
