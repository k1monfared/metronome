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

    // Degrees into 0 to 360 for comparing angles, kept as a Float.
    function mod360(d as Float) as Float {
        var r = d - 360.0 * Math.floor(d / 360.0);
        return r;
    }

    function deg(rad as Float) as Float {
        return rad * 180.0 / Math.PI;
    }

    // Watches with a small round window in the screen (the Instinct 2's top right): where the ring
    // would run under the window, it goes around the window's edge instead.
    // The ring is centred at (cx, cy) with radius r; the detour circle is centred at (wx, wy) with
    // radius wr. Returns null when the ring misses it, else [h0, h1, g0, g1]: the stretch of the ring
    // that the detour replaces, in the Dc's degrees with h0 < h1, and the angles around the detour
    // circle that it runs between. g0 meets the ring at h0 and g1 at h1, and g1 is unwrapped so that
    // going from g0 to g1 passes the side of the window that faces the middle of the screen.
    function detour(cx as Number, cy as Number, r as Number, wx as Number, wy as Number, wr as Number) as Array<Float>? {
        var dx = (wx - cx).toFloat();
        var dy = (cy - wy).toFloat();
        var d = Math.sqrt(dx * dx + dy * dy);
        if (d == 0 || d >= r + wr || d <= (r - wr).abs()) { return null; }
        var a = deg(Math.atan2(dy, dx));
        var b = deg(Math.acos((r * r + d * d - wr * wr) / (2.0 * r * d)));
        var h0 = a - b;
        var h1 = a + b;
        var g0 = aroundWindow(cx, cy, r, h0, wx, wy);
        var g1 = aroundWindow(cx, cy, r, h1, wx, wy);
        var sweep = mod360(g1 - g0);
        if (mod360(a + 180.0 - g0) < sweep) {
            g1 = g0 + sweep;
        } else {
            g1 = g0 - (360.0 - sweep);
        }
        return [h0, h1, g0, g1];
    }

    // The angle, seen from (wx, wy), of the point at angle t on the ring.
    function aroundWindow(cx as Number, cy as Number, r as Number, t as Float, wx as Number, wy as Number) as Float {
        var rad = t * Math.PI / 180.0;
        var px = cx + r * Math.cos(rad);
        var py = cy - r * Math.sin(rad);
        return deg(Math.atan2(wy - py, px - wx));
    }

    // One piece of a round ring that runs clockwise from s down to e (unwrapped Dc degrees),
    // split around a detour from detour(). Returns [arcs, around]: arcs are the [from, to] stretches
    // still drawn on the ring, clockwise, and around is [from, to] on the detour circle, or null.
    function split(s as Float, e as Float, det as Array<Float>?) as Array {
        if (det == null) { return [[[s, e]], null]; }
        for (var shift = 0; shift < 2; shift++) {
            var h0 = det[0] - 360.0 * shift;
            var h1 = det[1] - 360.0 * shift;
            var lo = e > h0 ? e : h0;
            var hi = s < h1 ? s : h1;
            if (lo < hi) {
                var arcs = [];
                if (s > hi) { arcs.add([s, hi]); }
                if (lo > e) { arcs.add([lo, e]); }
                var span = h1 - h0;
                var g = det[3] - det[2];
                return [arcs, [det[2] + g * (hi - h0) / span, det[2] + g * (lo - h0) / span]];
            }
        }
        return [[[s, e]], null];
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
        var det = null;
        var wx = 0;
        var wy = 0;
        var wr = 0;
        if (round && win != null) {
            // The detour keeps the lit piece just outside the window and its rim.
            wx = win.x + win.width / 2;
            wy = win.y + win.height / 2;
            wr = win.width / 2 + thickness(w) / 2 + 3;
            det = detour(w / 2, h / 2, r, wx, wy, wr);
        }
        for (var k = 0; k < n; k++) {
            var on = k == lit;
            dc.setColor(on ? litColor(pattern[k]) : dimColor(), Graphics.COLOR_TRANSPARENT);
            var pen = on ? thickness(w) : dimThickness(w);
            if (round) {
                dc.setPenWidth(pen);
                if (n == 1 && det == null) {
                    dc.drawCircle(w / 2, h / 2, r);
                } else {
                    var span = 360.0 / n;
                    var half = n > 1 ? gapDeg / 2.0 : 0.0;
                    var parts = split(90.0 - k * span - half, 90.0 - (k + 1) * span + half, det);
                    var arcs = parts[0];
                    for (var i = 0; i < arcs.size(); i++) {
                        dc.drawArc(w / 2, h / 2, r, Graphics.ARC_CLOCKWISE, wrap(arcs[i][0]), wrap(arcs[i][1]));
                    }
                    var around = parts[1];
                    if (around != null && wrap(around[0]) != wrap(around[1])) {
                        var dir = around[1] > around[0] ? Graphics.ARC_COUNTER_CLOCKWISE : Graphics.ARC_CLOCKWISE;
                        dc.drawArc(wx, wy, wr, dir, wrap(around[0]), wrap(around[1]));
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
function testEdgeDetourMissesWhenNoWindowNearby(logger as Logger) as Boolean {
    // A window in the middle of the screen, far inside the ring, does not touch it.
    return EdgeRing.detour(88, 88, 84, 88, 88, 20) == null;
}

(:test)
function testEdgeDetourAroundTopRightWindow(logger as Logger) as Boolean {
    // The ring of a 176 screen and a window centred at (144, 31): the ring passes under it at
    // about 1:30, and the detour goes round the window's lower left side.
    var d = EdgeRing.detour(88, 88, 84, 144, 31, 38);
    if (d == null) { return false; }
    var mid = (d[0] + d[1]) / 2.0;
    var gmid = (d[2] + d[3]) / 2.0;
    return edgeNear(mid, 45.5, 1.0) && d[1] - d[0] > 40 && d[1] - d[0] < 70
        && edgeNear(EdgeRing.mod360(gmid), 225.5, 5.0);
}

(:test)
function testEdgeSplitPieceAcrossWindow(logger as Logger) as Boolean {
    // A piece from 90 down to 0 with the window between 20 and 70: two stretches stay on the
    // ring and the middle goes round the window, from where it meets the ring at 70 to 20.
    var parts = EdgeRing.split(90.0, 0.0, [20.0, 70.0, -50.0, -220.0]);
    var arcs = parts[0];
    var around = parts[1];
    return arcs.size() == 2 && edgeNear(arcs[0][0], 90, 0.01) && edgeNear(arcs[0][1], 70, 0.01)
        && edgeNear(arcs[1][0], 20, 0.01) && edgeNear(arcs[1][1], 0, 0.01)
        && edgeNear(around[0], -220, 0.01) && edgeNear(around[1], -50, 0.01);
}

(:test)
function testEdgeSplitPieceClearOfWindow(logger as Logger) as Boolean {
    // A piece on the far side, from -90 down to -180, keeps its whole arc and has no detour.
    var parts = EdgeRing.split(-90.0, -180.0, [20.0, 70.0, -50.0, -220.0]);
    return parts[0].size() == 1 && parts[1] == null;
}
