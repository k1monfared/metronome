import Toybox.Graphics;
import Toybox.Lang;
import Toybox.Math;
import Toybox.Test;

// Beat display modes for the "Beat display" setting, stored as an index.
const BEAT_DOTS = 0;
const BEAT_EDGE = 1;
const BEAT_BOTH = 2;

// The edge ring: the edge of the screen split into one equal piece per beat, starting at
// the top (12 o'clock) and going clockwise. While the beat runs, the piece of the beat
// that just played is lit and the others show as thin dim outlines.
// Round screens use arcs. Rectangular screens trace the screen's edge, split by length.
module EdgeRing {
    // Width of the lit piece, in pixels.
    function thickness(w as Number) as Number {
        var t = (w * 0.03).toNumber();
        return t < 4 ? 4 : t;
    }

    // Width of the dim outline of the pieces that are not lit.
    function dimThickness(w as Number) as Number {
        return w >= 360 ? 3 : 2;
    }

    // Space between neighbouring pieces, measured along the edge, in pixels.
    function gapPx(w as Number) as Number {
        var g = (w * 0.025).toNumber();
        return g < 4 ? 4 : g;
    }

    // Distance from the screen edge to the middle of the ring, so the lit piece just touches the edge.
    function inset(w as Number) as Number {
        return thickness(w) / 2 + 1;
    }

    // Colour of the thin outline of the pieces that are not lit. Watches with only a few colours
    // (see monkey.jungle) draw dark grey as black, so they get white there and rely on the lit
    // piece being thicker.
    (:richColor)
    function dimColor() as Graphics.ColorType {
        return Graphics.COLOR_DK_GRAY;
    }

    (:lowColor)
    function dimColor() as Graphics.ColorType {
        return Graphics.COLOR_WHITE;
    }

    // The lowest y for the middle of a line of text halfW wide and halfH high (both halves)
    // centred across the screen, that keeps the text clear of the ring at the bottom.
    function clearY(w as Number, h as Number, halfW as Number, halfH as Number, round as Boolean) as Number {
        var ins = inset(w);
        var margin = 2;
        if (!round) {
            return h - 1 - ins - thickness(w) / 2 - margin - halfH;
        }
        var rin = (w < h ? w : h) / 2 - ins - thickness(w) / 2 - margin;
        if (halfW >= rin) { return h / 2; }
        return (h / 2 + Math.sqrt(rin * rin - halfW * halfW) - halfH).toNumber();
    }

    // Colour of a primary beat, for its dot and its lit piece. Black and white watches (see
    // monkey.jungle) draw orange as black, so they use white and tell the beats apart by shape.
    (:colorPrimary)
    function primaryColor() as Graphics.ColorType {
        return Graphics.COLOR_ORANGE;
    }

    (:monoPrimary)
    function primaryColor() as Graphics.ColorType {
        return Graphics.COLOR_WHITE;
    }

    // Colour of a lit piece follows its dot: primary orange, secondary white, off grey.
    function litColor(state as Number) as Graphics.ColorType {
        return state == 2 ? primaryColor() : (state == 1 ? Graphics.COLOR_WHITE : Graphics.COLOR_LT_GRAY);
    }

    function deg(rad as Float) as Float {
        return rad * 180.0 / Math.PI;
    }

    // How far the grey rim round a small round window reaches past the window's own edge,
    // measured on the Instinct 2's simulator picture (13 pixels on a 62 pixel window).
    function windowRim(win) as Number {
        return (win.width * 0.21).toNumber();
    }

    // Watches with a small round window in the screen (the Instinct 2's top right): the stretch
    // of the ring that the window and its rim cover. The ring is centred at (cx, cy) with radius r;
    // the covered area is a circle centred at (wx, wy) with radius wr. Returns null when the ring
    // misses it, else [c0, c1]: where the covered stretch starts and ends, in degrees clockwise
    // from 12 o'clock, with c0 < c1 (c0 is below 0 when the window sits over 12 o'clock).
    function coveredByWindow(cx as Number, cy as Number, r as Number, wx as Number, wy as Number, wr as Number) as Array<Float>? {
        var dx = (wx - cx).toFloat();
        var dy = (cy - wy).toFloat();
        var d = Math.sqrt(dx * dx + dy * dy);
        if (d == 0 || d >= r + wr || d <= (r - wr).abs()) { return null; }
        // The window's direction as a clock angle, and the half width of the covered stretch.
        var a = 90.0 - deg(Math.atan2(dy, dx));
        var b = deg(Math.acos((r * r + d * d - wr * wr) / (2.0 * r * d)));
        if (a + b > 360.0) { a = a - 360.0; }
        if (a + b < 0.0) { a = a + 360.0; }
        return [a - b, a + b];
    }

    // Piece k of n on a round ring as the arcs to draw, each [start, end] in the Dc's degrees to
    // draw clockwise from start to end. Without a window that is one arc. With one, the pieces share
    // out only the part of the ring that can be seen: they still start at 12 o'clock and go
    // clockwise in equal lengths, and a piece that reaches the window jumps over it.
    // gapDeg is the space between neighbouring pieces; cover is from coveredByWindow(), or null.
    function visibleArcs(k as Number, n as Number, gapDeg as Float, cover as Array<Float>?) as Array {
        var half = n > 1 ? gapDeg / 2.0 : 0.0;
        // start: where the ring starts, in degrees clockwise from 12 o'clock.
        // c0: how far along the ring the window begins; skip: how much of the ring it covers.
        var start = 0.0;
        var c0 = 360.0;
        var skip = 0.0;
        var seen = 360.0;
        if (cover != null) {
            seen = 360.0 - (cover[1] - cover[0]);
            if (cover[0] < 0.0) {
                // A window over 12 o'clock: the ring starts where the window ends.
                start = cover[1];
            } else {
                c0 = cover[0];
                skip = cover[1] - cover[0];
            }
        }
        var span = seen / n;
        var u0 = k * span + half;
        var u1 = (k + 1) * span - half;
        var arcs = [];
        // The stretch before the window, then the rest after it.
        if (u0 < c0) {
            arcs.add([90.0 - (start + u0), 90.0 - (start + (u1 < c0 ? u1 : c0))]);
        }
        if (u1 > c0) {
            var a0 = u0 > c0 ? u0 : c0;
            arcs.add([90.0 - (start + a0 + skip), 90.0 - (start + u1 + skip)]);
        }
        return arcs;
    }

    // Wrap an angle in degrees into 0 to 359.
    function wrap(d as Float) as Number {
        var r = Math.round(d).toNumber() % 360;
        return r < 0 ? r + 360 : r;
    }

    // Round screens: piece k of n as [start, end] in the Dc's degrees (0 at 3 o'clock,
    // counter-clockwise), to draw with ARC_CLOCKWISE from start to end.
    // Piece 0 starts at 12 o'clock. gapDeg is the space between neighbouring pieces.
    function arc(k as Number, n as Number, gapDeg as Float) as Array<Number> {
        var span = 360.0 / n;
        var half = n > 1 ? gapDeg / 2.0 : 0.0;
        return [wrap(90.0 - k * span - half), wrap(90.0 - (k + 1) * span + half)];
    }

    // The gap in pixels turned into degrees on a circle of radius r.
    function gapDegrees(gap as Number, r as Number) as Float {
        return gap * 180.0 / (Math.PI * r);
    }

    // Rectangular screens: the path runs along a rectangle inset from the screen edge,
    // from the top middle, clockwise, back to the top middle. Returns the distances
    // along the path where it turns: [0, top right, bottom right, bottom left, top left, end].
    function corners(w as Number, h as Number, ins as Number) as Array<Float> {
        var width = (w - 1 - 2 * ins).toFloat();
        var height = (h - 1 - 2 * ins).toFloat();
        var half = width / 2.0;
        return [0.0, half, half + height, half + height + width, half + 2 * height + width, 2 * (width + height)];
    }

    // The point at distance s along the rectangle path, as [x, y].
    function pointAt(s as Float, w as Number, h as Number, ins as Number, c as Array<Float>) as Array<Float> {
        var left = ins.toFloat();
        var top = ins.toFloat();
        var right = (w - 1 - ins).toFloat();
        var bottom = (h - 1 - ins).toFloat();
        var mid = (left + right) / 2.0;
        if (s <= c[1]) { return [mid + s, top]; }
        if (s <= c[2]) { return [right, top + (s - c[1])]; }
        if (s <= c[3]) { return [right - (s - c[2]), bottom]; }
        if (s <= c[4]) { return [left, bottom - (s - c[3])]; }
        return [left + (s - c[4]), top];
    }

    // Rectangular screens: piece k of n as straight lines [x0, y0, x1, y1], one for each side of
    // the screen the piece covers. gap is the space between neighbouring pieces along the path.
    function rectPiece(k as Number, n as Number, w as Number, h as Number, ins as Number, gap as Number) as Array {
        var c = corners(w, h, ins);
        var total = c[5];
        var half = n > 1 ? gap / 2.0 : 0.0;
        var s0 = total * k / n + half;
        var s1 = total * (k + 1) / n - half;
        var lines = [];
        for (var j = 0; j < 5; j++) {
            var lo = s0 > c[j] ? s0 : c[j];
            var hi = s1 < c[j + 1] ? s1 : c[j + 1];
            if (lo < hi) {
                var a = pointAt(lo, w, h, ins, c);
                var b = pointAt(hi, w, h, ins, c);
                lines.add([a[0], a[1], b[0], b[1]]);
            }
        }
        return lines;
    }

    // Draw the whole ring. lit is the index of the lit piece, or -1 for none.
    // win is the bounding box of a small round window in the screen, or null.
    function draw(dc as Dc, pattern as Array<Number>, lit as Number, round as Boolean, win) as Void {
        var w = dc.getWidth();
        var h = dc.getHeight();
        var n = pattern.size();
        var ins = inset(w);
        var r = (w < h ? w : h) / 2 - ins;
        var gapDeg = gapDegrees(gapPx(w), r);
        var cover = null;
        if (round && win != null) {
            // The ring keeps clear of the window and its rim, plus half the lit piece's width.
            var wr = win.width / 2 + windowRim(win) + thickness(w) / 2 + 1;
            cover = coveredByWindow(w / 2, h / 2, r, win.x + win.width / 2, win.y + win.height / 2, wr);
        }
        for (var k = 0; k < n; k++) {
            var on = k == lit;
            dc.setColor(on ? litColor(pattern[k]) : dimColor(), Graphics.COLOR_TRANSPARENT);
            var pen = on ? thickness(w) : dimThickness(w);
            if (round) {
                dc.setPenWidth(pen);
                if (n == 1 && cover == null) {
                    dc.drawCircle(w / 2, h / 2, r);
                } else {
                    var arcs = visibleArcs(k, n, gapDeg, cover);
                    for (var i = 0; i < arcs.size(); i++) {
                        var from = wrap(arcs[i][0]);
                        var to = wrap(arcs[i][1]);
                        if (from != to) {
                            dc.drawArc(w / 2, h / 2, r, Graphics.ARC_CLOCKWISE, from, to);
                        }
                    }
                }
            } else {
                // Each side is drawn as a filled bar, which also fills the corners where the path turns.
                // The bars reach pen / 2 past their ends, so the gap is widened by the pen to look the same.
                var lines = rectPiece(k, n, w, h, ins, gapPx(w) + pen);
                for (var i = 0; i < lines.size(); i++) {
                    var l = lines[i];
                    var x0 = l[0] < l[2] ? l[0] : l[2];
                    var y0 = l[1] < l[3] ? l[1] : l[3];
                    var x1 = l[0] < l[2] ? l[2] : l[0];
                    var y1 = l[1] < l[3] ? l[3] : l[1];
                    dc.fillRectangle((x0 - pen / 2).toNumber(), (y0 - pen / 2).toNumber(),
                        (x1 - x0).toNumber() + pen, (y1 - y0).toNumber() + pen);
                }
            }
        }
        dc.setPenWidth(1);
    }
}

function edgeNear(a, b, tol) as Boolean {
    return (a - b).abs() <= tol;
}

(:test)
function testEdgeArcFourStartsAtTopClockwise(logger as Logger) as Boolean {
    // No gap: piece 0 runs from 12 o'clock to 3 o'clock, piece 1 from 3 to 6.
    var a0 = EdgeRing.arc(0, 4, 0.0);
    var a1 = EdgeRing.arc(1, 4, 0.0);
    var a3 = EdgeRing.arc(3, 4, 0.0);
    return arraysEqual(a0, [90, 0]) && arraysEqual(a1, [0, 270]) && arraysEqual(a3, [180, 90]);
}

(:test)
function testEdgeArcSevenSplitsEvenly(logger as Logger) as Boolean {
    // The last piece ends back at 12 o'clock, and the gap is shared by both neighbours.
    var first = EdgeRing.arc(0, 7, 4.0);
    var last = EdgeRing.arc(6, 7, 4.0);
    return first[0] == 88 && last[1] == 92 && EdgeRing.arc(3, 7, 0.0)[0] == EdgeRing.wrap(90.0 - 3 * 360.0 / 7);
}

(:test)
function testEdgeWrap(logger as Logger) as Boolean {
    return EdgeRing.wrap(-90.0) == 270 && EdgeRing.wrap(360.0) == 0 && EdgeRing.wrap(450.4) == 90;
}

(:test)
function testEdgeRectFourCoversQuarters(logger as Logger) as Boolean {
    // A 241 by 241 screen with no inset and no gap: the path is a 240 square, 960 long.
    // Piece 0 goes from the top middle to the top right corner, then down to the middle of the right side.
    var p = EdgeRing.rectPiece(0, 4, 241, 241, 0, 0);
    if (p.size() != 2) { return false; }
    return edgeNear(p[0][0], 120, 0.01) && edgeNear(p[0][1], 0, 0.01) && edgeNear(p[0][2], 240, 0.01)
        && edgeNear(p[1][0], 240, 0.01) && edgeNear(p[1][1], 0, 0.01) && edgeNear(p[1][3], 120, 0.01);
}

(:test)
function testEdgeRectLastPieceEndsAtTop(logger as Logger) as Boolean {
    // Seven pieces on a tall screen: the last one ends at the top middle, short of it by half the gap.
    var p = EdgeRing.rectPiece(6, 7, 321, 361, 0, 10);
    var l = p[p.size() - 1];
    return edgeNear(l[1], 0, 0.01) && edgeNear(l[3], 0, 0.01) && edgeNear(l[2], 155, 0.01);
}

(:test)
function testEdgeRectGapBetweenPieces(logger as Logger) as Boolean {
    // Three pieces on a 240 square path with a 6 pixel gap: piece 0 stops 3 short of a third
    // of the way (on the right side) and piece 1 starts 3 past it.
    var p0 = EdgeRing.rectPiece(0, 3, 241, 241, 0, 6);
    var p1 = EdgeRing.rectPiece(1, 3, 241, 241, 0, 6);
    var end0 = p0[p0.size() - 1];
    var start1 = p1[0];
    return edgeNear(end0[2], 240, 0.01) && edgeNear(end0[3], 197, 0.01)
        && edgeNear(start1[0], 240, 0.01) && edgeNear(start1[1], 203, 0.01);
}

(:test)
function testEdgeClearYRound(logger as Logger) as Boolean {
    // 208 round: ring middle at radius 100, its inner edge at 97, text kept 2 more inside, so 95.
    return EdgeRing.clearY(208, 208, 0, 10, true) == 189 && EdgeRing.clearY(208, 208, 50, 10, true) == 174;
}

(:test)
function testEdgeClearYRect(logger as Logger) as Boolean {
    // 240 square: inner edge of the ring at 239 - 4 - 3 = 232, less the 2 pixel margin.
    return EdgeRing.clearY(240, 240, 60, 10, false) == 220;
}

(:test)
function testEdgeLitColorFollowsDot(logger as Logger) as Boolean {
    return EdgeRing.litColor(2) == EdgeRing.primaryColor() && EdgeRing.litColor(1) == Graphics.COLOR_WHITE
        && EdgeRing.litColor(0) == Graphics.COLOR_LT_GRAY;
}

(:test)
function testEdgeHiddenMissesWhenNoWindowNearby(logger as Logger) as Boolean {
    // A window in the middle of the screen, far inside the ring, does not touch it.
    return EdgeRing.coveredByWindow(88, 88, 84, 88, 88, 20) == null;
}

(:test)
function testEdgeHiddenTopRightWindow(logger as Logger) as Boolean {
    // The ring of a 176 screen and a window with its rim, centred at (145, 31) with radius 47:
    // the covered stretch is centred near 1:30 (45 degrees from 12 o'clock).
    var c = EdgeRing.coveredByWindow(88, 88, 84, 145, 31, 47);
    if (c == null) { return false; }
    return edgeNear((c[0] + c[1]) / 2.0, 45.0, 1.0) && c[0] > 0 && c[1] < 90 && c[1] - c[0] > 50;
}

(:test)
function testEdgeVisibleArcsNoWindow(logger as Logger) as Boolean {
    var a = EdgeRing.visibleArcs(0, 4, 0.0, null);
    return a.size() == 1 && edgeNear(a[0][0], 90, 0.01) && edgeNear(a[0][1], 0, 0.01);
}

(:test)
function testEdgeVisibleArcsJumpTheWindow(logger as Logger) as Boolean {
    // Window covers 12 to 78 degrees from the top, so 294 degrees are left for 3 pieces of 98.
    // Piece 0 runs from 12 o'clock to the window, jumps it, and goes on to 164 degrees.
    // Piece 1 runs from 164 to 262 degrees.
    var p0 = EdgeRing.visibleArcs(0, 3, 0.0, [12.0, 78.0]);
    var p1 = EdgeRing.visibleArcs(1, 3, 0.0, [12.0, 78.0]);
    return p0.size() == 2 && edgeNear(p0[0][0], 90, 0.01) && edgeNear(p0[0][1], 78, 0.01)
        && edgeNear(p0[1][0], 12, 0.01) && edgeNear(p0[1][1], -74, 0.01)
        && p1.size() == 1 && edgeNear(p1[0][0], -74, 0.01) && edgeNear(p1[0][1], -172, 0.01);
}
