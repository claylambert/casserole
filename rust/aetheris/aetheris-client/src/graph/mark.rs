//! The badge. The words are INTENT SHAPE GRAPH.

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

/// A vertical blend. Java `GradientPaint` walks RGB from the top color to the bottom color.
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

fn mix(top: [u8; 3], bottom: [u8; 3], t: f32) -> egui::Color32 {
    rgb([
        channel(top[0], bottom[0], t),
        channel(top[1], bottom[1], t),
        channel(top[2], bottom[2], t),
    ])
}

fn channel(top: u8, bottom: u8, t: f32) -> u8 {
    (top as f32 + (bottom as f32 - top as f32) * t).round().clamp(0.0, 255.0) as u8
}

fn rgb(c: [u8; 3]) -> egui::Color32 {
    egui::Color32::from_rgb(c[0], c[1], c[2])
}

#[cfg(test)]
mod tests {
    use super::*;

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
