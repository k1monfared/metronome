import Toybox.Graphics;
import Toybox.Lang;
import Toybox.System;
import Toybox.WatchUi;

class MetronomeView extends WatchUi.View {
    function initialize() {
        View.initialize();
    }

    function onUpdate(dc as Dc) as Void {
        var m = getApp().metronome;
        var w = dc.getWidth();
        var h = dc.getHeight();
        var center = Graphics.TEXT_JUSTIFY_CENTER | Graphics.TEXT_JUSTIFY_VCENTER;

        dc.setColor(Graphics.COLOR_WHITE, Graphics.COLOR_BLACK);
        dc.clear();
        // Transparent text background so neighbouring texts never cut each other off.
        dc.setColor(Graphics.COLOR_WHITE, Graphics.COLOR_TRANSPARENT);

        var touch = m.usesTouch();
        var edge = m.beatDisplay != BEAT_DOTS;
        var round = System.getDeviceSettings().screenShape != System.SCREEN_SHAPE_RECTANGLE;
        // A small round window in the screen, such as the Instinct 2's top right, or null.
        var win = null;
        if (WatchUi has :getSubscreen) {
            win = WatchUi.getSubscreen();
        }

        // The edge ring goes first so everything else is drawn on top of it.
        if (edge) {
            EdgeRing.draw(dc, m.pattern, m.running ? m.beat : -1, round, win);
            dc.setColor(Graphics.COLOR_WHITE, Graphics.COLOR_TRANSPARENT);
        }

        // Menu icon, three short lines level with the UP button. Tap it, or hold UP, for Settings.
        // Without a touch screen it is one of the items the focus can rest on.
        var box = Layout.menuIconBox(w, h);
        dc.setColor(Graphics.COLOR_LT_GRAY, Graphics.COLOR_TRANSPARENT);
        dc.setPenWidth(2);
        dc.drawLine(box[0], box[1], box[2], box[1]);
        dc.drawLine(box[0], (box[1] + box[3]) / 2, box[2], (box[1] + box[3]) / 2);
        dc.drawLine(box[0], box[3], box[2], box[3]);
        dc.setPenWidth(1);
        dc.setColor(Graphics.COLOR_WHITE, Graphics.COLOR_TRANSPARENT);

        // Beat count with its small label, together centered. The left half lowers it, the right half raises it.
        var cy = Layout.countY(h);
        var countText = m.numerator.toString();
        var beats = WatchUi.loadResource(Rez.Strings.Beats);
        var cw = dc.getTextWidthInPixels(countText, Graphics.FONT_MEDIUM);
        var bw = dc.getTextWidthInPixels(beats, Graphics.FONT_XTINY);
        var cx0 = (w - (cw + 8 + bw)) / 2;
        // Keep the count and its label clear of the small window and its rim, if the screen has one.
        // countBox is then where they are, so the focus box can follow: [left, width].
        var countBox = null;
        if (win != null && cy - dc.getFontHeight(Graphics.FONT_MEDIUM) / 2 < win.y + win.height + EdgeRing.windowRim(win)) {
            var limit = win.x - EdgeRing.windowRim(win) - 4;
            if (cx0 + cw + 8 + bw > limit) {
                cx0 = limit - (cw + 8 + bw);
                countBox = [cx0, cw + 8 + bw];
            }
        }
        dc.drawText(cx0, cy, Graphics.FONT_MEDIUM, countText, Graphics.TEXT_JUSTIFY_LEFT | Graphics.TEXT_JUSTIFY_VCENTER);
        dc.setColor(Graphics.COLOR_LT_GRAY, Graphics.COLOR_TRANSPARENT);
        dc.drawText(cx0 + cw + 8, cy + h * 0.015, Graphics.FONT_XTINY, beats, Graphics.TEXT_JUSTIFY_LEFT | Graphics.TEXT_JUSTIFY_VCENTER);

        // Small arrows: left lowers the count, right raises it, dim at the limits. Touch only.
        var range = m.section("numerator");
        if (touch) {
        var ax = (w * 0.2).toNumber();
        var ar = (h * 0.025).toNumber();
        dc.setColor(m.numerator > range["min"] ? Graphics.COLOR_LT_GRAY : Graphics.COLOR_DK_GRAY, Graphics.COLOR_TRANSPARENT);
        dc.fillPolygon([[w / 2 - ax, cy], [w / 2 - ax + ar, cy - ar], [w / 2 - ax + ar, cy + ar]]);
        dc.setColor(m.numerator < range["max"] ? Graphics.COLOR_LT_GRAY : Graphics.COLOR_DK_GRAY, Graphics.COLOR_TRANSPARENT);
        dc.fillPolygon([[w / 2 + ax, cy], [w / 2 + ax - ar, cy - ar], [w / 2 + ax - ar, cy + ar]]);
        }
        dc.setColor(Graphics.COLOR_WHITE, Graphics.COLOR_TRANSPARENT);

        // BPM number with its small unit label to the right, together centered.
        var bpmText = m.bpm.toString();
        var unit = WatchUi.loadResource(Rez.Strings.Bpm);
        var numW = dc.getTextWidthInPixels(bpmText, Graphics.FONT_NUMBER_MEDIUM);
        var unitW = dc.getTextWidthInPixels(unit, Graphics.FONT_XTINY);
        var x0 = (w - (numW + 8 + unitW)) / 2;
        var by = Layout.bpmY(h);
        dc.drawText(x0, by, Graphics.FONT_NUMBER_MEDIUM, bpmText, Graphics.TEXT_JUSTIFY_LEFT | Graphics.TEXT_JUSTIFY_VCENTER);
        dc.setColor(Graphics.COLOR_LT_GRAY, Graphics.COLOR_TRANSPARENT);
        dc.drawText(x0 + numW + 8, by + h * 0.04, Graphics.FONT_XTINY, unit, Graphics.TEXT_JUSTIFY_LEFT | Graphics.TEXT_JUSTIFY_VCENTER);

        // One dot per beat: primary is filled orange, secondary is half filled, off is an outline.
        var pts = Layout.dotCenters(m.numerator, w, h);
        var r = Layout.dotRadius(w, h);
        for (var i = 0; i < pts.size(); i++) {
            var x = pts[i][0];
            var y = pts[i][1];
            var state = m.pattern[i];
            if (state == 2) {
                dc.setColor(EdgeRing.primaryColor(), Graphics.COLOR_BLACK);
                dc.fillCircle(x, y, r);
            } else if (state == 1) {
                dc.setColor(Graphics.COLOR_WHITE, Graphics.COLOR_BLACK);
                dc.drawCircle(x, y, r);
                dc.fillCircle(x, y, r / 2);
            } else {
                dc.setColor(Graphics.COLOR_LT_GRAY, Graphics.COLOR_BLACK);
                dc.drawCircle(x, y, r);
            }
            // Ring around the beat that just played.
            if (m.running && i == m.beat && m.beatDisplay != BEAT_EDGE) {
                dc.setColor(Graphics.COLOR_WHITE, Graphics.COLOR_BLACK);
                dc.drawCircle(x, y, r + 4);
            }
        }

        // With the edge ring on, the status text moves up just enough to stay clear of the ring.
        // It is placed for the wider of its two labels, so it does not jump when the beat starts or stops.
        var font = touch ? Graphics.FONT_XTINY : Graphics.FONT_SMALL;
        var labels = touch ? [Rez.Strings.Running, Rez.Strings.Stopped] : [Rez.Strings.Start, Rez.Strings.Stop];
        var sy = Layout.statusY(h);
        if (edge) {
            var tw0 = dc.getTextWidthInPixels(WatchUi.loadResource(labels[0]) as String, font);
            var tw1 = dc.getTextWidthInPixels(WatchUi.loadResource(labels[1]) as String, font);
            var y = EdgeRing.clearY(w, h, (tw0 > tw1 ? tw0 : tw1) / 2, dc.getFontHeight(font) / 2, round);
            if (y < sy) { sy = y; }
        }
        dc.setColor(Graphics.COLOR_LT_GRAY, Graphics.COLOR_TRANSPARENT);
        if (touch) {
            var status = m.running ? labels[0] : labels[1];
            dc.drawText(w / 2, sy, font, WatchUi.loadResource(status), center);
        } else {
            // The START item: its label says what pressing START will do.
            dc.setColor(Graphics.COLOR_WHITE, Graphics.COLOR_TRANSPARENT);
            var label = m.running ? labels[1] : labels[0];
            dc.drawText(w / 2, sy, font, WatchUi.loadResource(label), center);
            drawFocus(dc, m, w, h, sy - Layout.statusY(h), countBox);
        }
    }

    // Without a touch screen: a box on the focused item, thicker while it is being adjusted.
    // Inside the dots, a heavy ring on the dot picked.
    // While the beat runs the only item is START.
    // shift moves the box on the START item up with its label when the edge ring needs the room.
    // countBox, when the count moved aside for a window, is where it went: [left, width].
    private function drawFocus(dc as Dc, m as Metronome, w as Number, h as Number, shift as Number, countBox) as Void {
        var nav = m.nav;
        var item = m.running ? NAV_START : nav.focus;
        dc.setColor(Graphics.COLOR_WHITE, Graphics.COLOR_TRANSPARENT);
        if (!m.running && nav.mode == NAV_INSIDE) {
            var p = Layout.dotCenters(m.numerator, w, h)[nav.dot()];
            dc.setPenWidth(3);
            dc.drawCircle(p[0], p[1], Layout.dotRadius(w, h) + 7);
        } else {
            var r = Layout.focusRect(item, m.numerator, w, h);
            if (item == NAV_START) { r[1] = r[1] + shift; }
            if (item == NAV_BEATS && countBox != null) {
                // Even space round the text (its glyphs start 2 pixels in), and room under the digits.
                r[0] = countBox[0] - 2;
                r[2] = countBox[1] + 6;
                r[3] = r[3] + 3;
            }
            dc.setPenWidth(!m.running && nav.mode == NAV_ADJUST ? 4 : 2);
            dc.drawRoundedRectangle(r[0], r[1], r[2], r[3], 6);
        }
        dc.setPenWidth(1);
    }
}
