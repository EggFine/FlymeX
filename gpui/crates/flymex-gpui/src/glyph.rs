use std::{f32::consts::PI, rc::Rc};

use gpui_kit::{
    App, Background, Bounds, FillOptions, FillRule, Hsla, IntoElement, LineCap, PathBuilder,
    PathStyle, Pixels, Point, StrokeOptions, Styled, Window, canvas, fill, point, px, quad, size,
    transparent_black,
};

#[derive(Clone, Copy, Debug)]
enum Step {
    Move(f32, f32),
    Line(f32, f32),
    Quad(f32, f32, f32, f32),
    Cubic(f32, f32, f32, f32, f32, f32),
    Close,
}

/// An icon drawn as a path in an area 24 high, and 24 wide unless told otherwise.
///
/// Those of the library are drawn for it in the manner of Flyme, none of them comes from the firmware: even lines of about 2,
/// cut off flat, with corners that are only slightly round.
#[derive(Clone, Debug)]
pub struct FlymeGlyph {
    width: f32,
    area: Rc<Vec<Step>>,
    strokes: Rc<Vec<(f32, Vec<Step>)>>,
}

impl Default for FlymeGlyph {
    fn default() -> Self {
        Self::new()
    }
}

impl FlymeGlyph {
    pub fn new() -> Self {
        Self::wide(24.0)
    }

    pub fn wide(width: f32) -> Self {
        Self {
            width,
            area: Rc::default(),
            strokes: Rc::default(),
        }
    }

    /// A line `width` wide through two or more points. Lines may cross, all of them run the same way around.
    pub fn line(self, width: f32, points: &[(f32, f32)]) -> Self {
        let ways: Vec<_> = points
            .windows(2)
            .map(|p| {
                let (x, y) = (p[1].0 - p[0].0, p[1].1 - p[0].1);
                let long = x.hypot(y);
                (y / long * width / 2.0, -x / long * width / 2.0)
            })
            .collect();
        let last = ways.len() - 1;
        // Where the line bends, its edges meet in a point
        let edge: Vec<_> = (0..points.len())
            .map(|i| {
                let (a, b) = (ways[i.max(1) - 1], ways[i.min(last)]);
                let (x, y) = (a.0 + b.0, a.1 + b.1);
                let by = width * width / 2.0 / (x * x + y * y);
                (x * by, y * by)
            })
            .collect();
        let there = points
            .iter()
            .zip(&edge)
            .map(|(p, e)| (p.0 + e.0, p.1 + e.1));
        let back = points
            .iter()
            .zip(&edge)
            .rev()
            .map(|(p, e)| (p.0 - e.0, p.1 - e.1));
        let outline: Vec<_> = there.chain(back).collect();
        self.area(width * 0.28, &outline)
    }

    /// The area between the points, with every corner rounded over the length `round`.
    pub fn area(mut self, round: f32, points: &[(f32, f32)]) -> Self {
        let steps = Rc::make_mut(&mut self.area);
        let n = points.len();
        for (i, at) in points.iter().enumerate() {
            let towards = |to: (f32, f32)| {
                let (x, y) = (to.0 - at.0, to.1 - at.1);
                let by = round / x.hypot(y);
                (at.0 + x * by, at.1 + y * by)
            };
            let start = towards(points[(i + n - 1) % n]);
            let end = towards(points[(i + 1) % n]);
            steps.push(if i == 0 {
                Step::Move(start.0, start.1)
            } else {
                Step::Line(start.0, start.1)
            });
            steps.push(Step::Quad(at.0, at.1, end.0, end.1));
        }
        steps.push(Step::Close);
        self
    }

    /// A disc, or a ring where there is an `inner` radius.
    pub fn ring(mut self, x: f32, y: f32, outer: f32, inner: f32) -> Self {
        let steps = Rc::make_mut(&mut self.area);
        circle(steps, x, y, outer, 1.0);
        if inner > 0.0 {
            circle(steps, x, y, inner, -1.0);
        }
        self
    }

    /// Open or closed lines of one width, as in a drawing with a pen.
    pub fn pen(mut self, width: f32, draw: impl FnOnce(FlymePen) -> FlymePen) -> Self {
        Rc::make_mut(&mut self.strokes).push((width, draw(FlymePen(Vec::new())).0));
        self
    }

    /// The icon as an element `height` high.
    pub fn show(&self, height: f32, ink: Hsla) -> impl IntoElement + Styled + use<> {
        self.turned(height, ink, 0.0)
    }

    pub(crate) fn turned(
        &self,
        height: f32,
        ink: Hsla,
        degrees: f32,
    ) -> impl IntoElement + Styled + use<> {
        let glyph = self.clone();
        canvas(
            |_, _, _| (),
            move |bounds, _, window, _| {
                let unit = f32::from(bounds.size.height) / 24.0;
                glyph.paint(bounds.origin, unit, ink, degrees, window)
            },
        )
        .flex_none()
        .w(px(self.width * height / 24.0))
        .h(px(height))
    }

    /// Draws it with its upper left corner at `at`, `unit` times its size.
    pub(crate) fn paint(
        &self,
        at: Point<Pixels>,
        unit: f32,
        ink: Hsla,
        degrees: f32,
        window: &mut Window,
    ) {
        let (sin, cos) = (degrees * PI / 180.0).sin_cos();
        let (mx, my) = (self.width / 2.0, 12.0);
        let place = |x: f32, y: f32| {
            let (x, y) = (x - mx, y - my);
            point(
                at.x + px((x * cos - y * sin + mx) * unit),
                at.y + px((x * sin + y * cos + my) * unit),
            )
        };
        let run = |mut path: PathBuilder, steps: &[Step]| {
            for step in steps {
                match *step {
                    Step::Move(x, y) => path.move_to(place(x, y)),
                    Step::Line(x, y) => path.line_to(place(x, y)),
                    Step::Quad(cx, cy, x, y) => path.curve_to(place(x, y), place(cx, cy)),
                    Step::Cubic(a, b, c, d, x, y) => {
                        path.cubic_bezier_to(place(x, y), place(a, b), place(c, d))
                    }
                    Step::Close => path.close(),
                }
            }
            path.build()
        };
        if !self.area.is_empty()
            && let Ok(path) = run(filled(), &self.area)
        {
            window.paint_path(path, ink);
        }
        for (width, steps) in self.strokes.iter() {
            if let Ok(path) = run(PathBuilder::stroke(px(width * unit)), steps) {
                window.paint_path(path, ink);
            }
        }
    }
}

/// Lines for [`FlymeGlyph::pen`].
pub struct FlymePen(Vec<Step>);

impl FlymePen {
    pub fn to(mut self, x: f32, y: f32) -> Self {
        self.0.push(Step::Move(x, y));
        self
    }
    pub fn line(mut self, x: f32, y: f32) -> Self {
        self.0.push(Step::Line(x, y));
        self
    }
    /// A curve with two points that pull at it.
    pub fn curve(mut self, a: (f32, f32), b: (f32, f32), end: (f32, f32)) -> Self {
        self.0.push(Step::Cubic(a.0, a.1, b.0, b.1, end.0, end.1));
        self
    }
    pub fn close(mut self) -> Self {
        self.0.push(Step::Close);
        self
    }
    pub fn rect(self, left: f32, top: f32, right: f32, bottom: f32) -> Self {
        self.to(left, top)
            .line(right, top)
            .line(right, bottom)
            .line(left, bottom)
            .close()
    }
    pub fn circle(mut self, x: f32, y: f32, r: f32) -> Self {
        circle(&mut self.0, x, y, r, 1.0);
        self
    }
}

fn circle(steps: &mut Vec<Step>, x: f32, y: f32, r: f32, way: f32) {
    const K: f32 = 0.552_284_8;
    let k = r * K;
    steps.push(Step::Move(x + r, y));
    let v = way;
    steps.push(Step::Cubic(
        x + r,
        y + k * v,
        x + k,
        y + r * v,
        x,
        y + r * v,
    ));
    steps.push(Step::Cubic(x - k, y + r * v, x - r, y + k * v, x - r, y));
    steps.push(Step::Cubic(
        x - r,
        y - k * v,
        x - k,
        y - r * v,
        x,
        y - r * v,
    ));
    steps.push(Step::Cubic(x + k, y - r * v, x + r, y - k * v, x + r, y));
    steps.push(Step::Close);
}

fn filled() -> PathBuilder {
    PathBuilder::fill().with_style(PathStyle::Fill(FillOptions {
        fill_rule: FillRule::NonZero,
    }))
}

pub(crate) mod icons {
    use super::FlymeGlyph;

    pub fn back() -> FlymeGlyph {
        FlymeGlyph::new().line(2.0, &[(15.2, 3.7), (7.0, 12.0), (15.2, 20.3)])
    }
    /// Behind a row that leads on.
    pub fn next() -> FlymeGlyph {
        FlymeGlyph::new().line(1.6, &[(12.4, 6.0), (18.0, 12.0), (12.4, 18.0)])
    }
    /// Behind a row that opens a choice.
    pub fn choice() -> FlymeGlyph {
        FlymeGlyph::new().area(0.6, &[(10.2, 9.3), (18.8, 9.3), (14.5, 14.5)])
    }
    /// Behind the chosen line.
    pub fn chosen() -> FlymeGlyph {
        FlymeGlyph::new().line(2.3, &TICK_WAY)
    }
    pub fn search() -> FlymeGlyph {
        FlymeGlyph::new()
            .ring(10.4, 10.4, 7.9, 5.9)
            .line(2.2, &[(15.2, 15.2), (20.6, 20.6)])
    }
    pub fn clear() -> FlymeGlyph {
        FlymeGlyph::new()
            .line(2.2, &[(5.0, 5.0), (19.0, 19.0)])
            .line(2.2, &[(19.0, 5.0), (5.0, 19.0)])
    }
    /// Three dots above each other, half as wide as the others.
    pub fn more() -> FlymeGlyph {
        [5.0, 12.0, 19.0]
            .into_iter()
            .fold(FlymeGlyph::wide(12.0), |g, y| g.ring(6.0, y, 2.0, 0.0))
    }
    /// Inside a round mark that takes up the whole area.
    pub fn tick() -> FlymeGlyph {
        FlymeGlyph::new().line(2.1, &[(6.9, 11.9), (10.3, 15.3), (17.1, 8.5)])
    }
    /// Points down until the row is open.
    pub fn unfold() -> FlymeGlyph {
        FlymeGlyph::new().line(1.6, &[(6.0, 9.2), (12.0, 14.8), (18.0, 9.2)])
    }
    /// An exclamation mark in a ring.
    pub fn warning() -> FlymeGlyph {
        FlymeGlyph::new()
            .ring(12.0, 12.0, 10.5, 8.3)
            .line(2.4, &[(12.0, 6.8), (12.0, 13.6)])
            .ring(12.0, 16.6, 1.4, 0.0)
    }
    /// An empty tray.
    pub fn tray() -> FlymeGlyph {
        [
            [(7.2, 5.0), (3.0, 13.6)],
            [(16.8, 5.0), (21.0, 13.6)],
            [(6.8, 5.4), (17.2, 5.4)],
            [(3.0, 13.0), (3.0, 19.4)],
            [(21.0, 13.0), (21.0, 19.4)],
            [(2.4, 18.8), (21.6, 18.8)],
            [(2.4, 13.4), (8.6, 13.4)],
            [(15.4, 13.4), (21.6, 13.4)],
            [(8.2, 13.2), (9.6, 15.8)],
            [(15.8, 13.2), (14.4, 15.8)],
            [(9.2, 15.6), (14.8, 15.6)],
        ]
        .into_iter()
        .fold(FlymeGlyph::new(), |g, way| g.line(1.2, &way))
    }
    pub fn key_ground() -> FlymeGlyph {
        FlymeGlyph::wide(34.0).area(
            3.0,
            &[
                (0.0, 12.0),
                (10.5, 0.0),
                (34.0, 0.0),
                (34.0, 24.0),
                (10.5, 24.0),
            ],
        )
    }
    pub fn key_cross() -> FlymeGlyph {
        FlymeGlyph::wide(34.0)
            .line(2.0, &[(16.5, 7.5), (25.5, 16.5)])
            .line(2.0, &[(16.5, 16.5), (25.5, 7.5)])
    }

    pub const TICK_WAY: [(f32, f32); 3] = [(5.4, 11.4), (9.7, 15.7), (18.9, 6.5)];

    /// [`chosen`], drawn up to the part `to` of its length.
    pub fn chosen_to(to: f32) -> FlymeGlyph {
        let [a, b, c] = TICK_WAY;
        let first = (b.0 - a.0).hypot(b.1 - a.1);
        let second = (c.0 - b.0).hypot(c.1 - b.1);
        let way = to * (first + second);
        let go =
            |p: (f32, f32), q: (f32, f32), t: f32| (p.0 + (q.0 - p.0) * t, p.1 + (q.1 - p.1) * t);
        if way <= first {
            FlymeGlyph::new().line(2.3, &[a, go(a, b, way / first)])
        } else {
            FlymeGlyph::new().line(2.3, &[a, b, go(b, c, (way - first) / second)])
        }
    }
}

/// A round dot.
pub(crate) fn paint_disc(
    at: Point<Pixels>,
    radius: f32,
    ground: impl Into<Background>,
    window: &mut Window,
) {
    let bounds = Bounds::centered_at(at, size(px(radius * 2.0), px(radius * 2.0)));
    window.paint_quad(fill(bounds, ground).corner_radii(px(radius)));
}

/// A whole ring. `radius` reaches to the middle of the line, as in Compose.
pub(crate) fn paint_ring(
    at: Point<Pixels>,
    radius: f32,
    line: f32,
    ink: Hsla,
    window: &mut Window,
) {
    let outer = radius + line / 2.0;
    let bounds = Bounds::centered_at(at, size(px(outer * 2.0), px(outer * 2.0)));
    window.paint_quad(quad(
        bounds,
        px(outer),
        transparent_black(),
        px(line),
        ink,
        gpui_kit::BorderStyle::Solid,
    ));
}

/// A part of a ring, in degrees clockwise from the right.
#[allow(clippy::too_many_arguments)]
pub(crate) fn paint_arc(
    at: Point<Pixels>,
    radius: f32,
    line: f32,
    start: f32,
    sweep: f32,
    round: bool,
    ink: Hsla,
    window: &mut Window,
) {
    if sweep == 0.0 || radius <= 0.0 {
        return;
    }
    let mut path = PathBuilder::stroke(px(line)).with_style(PathStyle::Stroke(StrokeOptions {
        line_width: line,
        line_cap: if round { LineCap::Round } else { LineCap::Butt },
        ..Default::default()
    }));
    let steps = (sweep.abs() / 3.0).ceil().max(2.0) as usize;
    for i in 0..=steps {
        let a = (start + sweep * i as f32 / steps as f32) * PI / 180.0;
        let to = point(at.x + px(a.cos() * radius), at.y + px(a.sin() * radius));
        if i == 0 {
            path.move_to(to)
        } else {
            path.line_to(to)
        }
    }
    if let Ok(path) = path.build() {
        window.paint_path(path, ink);
    }
}

/// A ring of many colours, one after the other from the right around.
pub(crate) fn paint_hues(at: Point<Pixels>, radius: f32, line: f32, window: &mut Window) {
    const PARTS: usize = 180;
    for i in 0..PARTS {
        let step = 360.0 / PARTS as f32;
        let hue = i as f32 * step;
        // A little more than its share, so that no gap shows between two of them
        paint_arc(
            at,
            radius,
            line,
            hue,
            step * 1.4,
            false,
            crate::color::hsv(hue, 1.0, 1.0),
            window,
        );
    }
}

pub(crate) fn drawing(
    draw: impl FnOnce(Bounds<Pixels>, &mut Window, &mut App) + 'static,
) -> gpui_kit::Canvas<()> {
    canvas(
        |_, _, _| (),
        move |bounds, _, window, cx| draw(bounds, window, cx),
    )
}
