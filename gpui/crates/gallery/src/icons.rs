//! Icons of the examples, in lines of 2 like those of the library.

use flymex_gpui::{FlymeGlyph, FlymePen};

fn icon(draw: impl FnOnce(FlymePen) -> FlymePen) -> FlymeGlyph {
    FlymeGlyph::new().pen(2.0, draw)
}

pub fn folder() -> FlymeGlyph {
    icon(|p| {
        p.to(3.0, 5.0)
            .line(9.5, 5.0)
            .line(12.0, 8.0)
            .line(21.0, 8.0)
            .line(21.0, 19.0)
            .line(3.0, 19.0)
            .close()
    })
}

pub fn photo() -> FlymeGlyph {
    icon(|p| {
        p.rect(3.0, 4.0, 21.0, 20.0)
            .circle(8.5, 9.5, 1.5)
            .to(4.0, 18.0)
            .line(14.5, 11.5)
            .line(21.0, 16.5)
    })
}

pub fn saved() -> FlymeGlyph {
    icon(|p| {
        p.to(6.0, 3.5)
            .line(18.0, 3.5)
            .line(18.0, 20.0)
            .line(12.0, 15.5)
            .line(6.0, 20.0)
            .close()
    })
}

pub fn person() -> FlymeGlyph {
    icon(|p| {
        p.circle(12.0, 8.0, 4.0)
            .to(4.0, 20.5)
            .curve((5.0, 12.5), (19.0, 12.5), (20.0, 20.5))
    })
}

pub fn share() -> FlymeGlyph {
    icon(|p| {
        p.to(12.0, 15.0)
            .line(12.0, 4.0)
            .to(7.5, 8.0)
            .line(12.0, 3.7)
            .line(16.5, 8.0)
            .to(4.0, 13.0)
            .line(4.0, 20.0)
            .line(20.0, 20.0)
            .line(20.0, 13.0)
    })
}

pub fn rename() -> FlymeGlyph {
    icon(|p| {
        p.to(4.0, 20.0)
            .line(4.0, 15.5)
            .line(15.5, 4.0)
            .line(20.0, 8.5)
            .line(8.5, 20.0)
            .close()
    })
}

pub fn bin() -> FlymeGlyph {
    icon(|p| {
        p.to(3.0, 6.0)
            .line(21.0, 6.0)
            .to(9.0, 5.0)
            .line(9.0, 3.0)
            .line(15.0, 3.0)
            .line(15.0, 5.0)
            .rect(5.5, 6.0, 18.5, 20.5)
    })
}

pub fn download() -> FlymeGlyph {
    icon(|p| {
        p.to(12.0, 3.5)
            .line(12.0, 15.5)
            .to(6.5, 10.0)
            .line(12.0, 15.5)
            .line(17.5, 10.0)
            .to(4.5, 20.0)
            .line(19.5, 20.0)
    })
}

pub fn mail() -> FlymeGlyph {
    icon(|p| {
        p.rect(3.0, 5.5, 21.0, 18.5)
            .to(3.0, 6.5)
            .line(12.0, 13.0)
            .line(21.0, 6.5)
    })
}
