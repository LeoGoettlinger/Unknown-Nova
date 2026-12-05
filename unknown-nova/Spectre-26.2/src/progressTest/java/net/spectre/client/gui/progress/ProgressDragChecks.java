package net.spectre.client.gui.progress;

final class ProgressDragChecks {
    static void run() {
        var drag = new ProgressHudDrag();
        var b = ProgressHudLayout.fit(1920, 1080, 1, .5F, .12F);
        check(!drag.begin(b, b.x() - 1, b.y(), 1920, 1080), "outside does not grab");
        check(!drag.begin(b, b.x() + b.width(), b.y(), 1920, 1080), "half-open right edge");
        check(drag.begin(b, b.x() + 30, b.y() + 20, 1920, 1080), "inside grab");
        var same = drag.move(b, b.x() + 30, b.y() + 20, 1920, 1080, .5F, .12F).orElseThrow();
        near(same.x(), .5F); near(same.y(), .12F);
        var move = drag.move(b, b.x() + 50, b.y() + 30, 1920, 1080, .5F, .12F).orElseThrow();
        var moved = ProgressHudLayout.fit(1920, 1080, 1, move.x(), move.y());
        near(moved.x(), b.x() + 20); near(moved.y(), b.y() + 10);
        var low = drag.move(b, -10000, -10000, 1920, 1080, .5F, .12F).orElseThrow();
        near(low.x(), 0); near(low.y(), 0);
        var high = drag.move(b, 10000, 10000, 1920, 1080, .5F, .12F).orElseThrow();
        near(high.x(), 1); near(high.y(), 1);
        drag.cancel(); check(drag.move(b, 100, 100, 1920, 1080, .5F, .12F).isEmpty(), "release cancels");
        drag.begin(b, b.x(), b.y(), 1920, 1080);
        check(drag.move(b, b.x(), b.y(), 1280, 720, .5F, .12F).isEmpty() && !drag.dragging(), "resize cancels stale grab");
        drag.begin(b, b.x(), b.y(), 1920, 1080);
        check(drag.move(ProgressHudLayout.fit(1920, 1080, 2, .5F, .12F), b.x(), b.y(), 1920, 1080, .5F, .12F).isEmpty(), "scale edit cancels grab");
        drag.begin(b, b.x(), b.y(), 1920, 1080);
        check(drag.move(b, Float.NaN, 20, 1920, 1080, .5F, .12F).isEmpty() && !drag.dragging(), "nonfinite input cancels");
        check(!drag.begin(b, Float.NaN, 20, 1920, 1080), "nonfinite grab rejected");
        for (float guiScale : new float[]{1, 2, 3, 4}) {
            near(ProgressHudDrag.toPixels(51 / guiScale, 1920 / guiScale, 1920), 51);
        }
        check(Float.isNaN(ProgressHudDrag.toPixels(2, 0, 1920)), "zero GUI extent");
        check(Float.isNaN(ProgressHudDrag.toPixels(Double.POSITIVE_INFINITY, 320, 1920)), "invalid GUI coordinate");
        var full = ProgressHudLayout.fit(342, 122, 1, .37F, .23F);
        var unchanged = ProgressHudDrag.at(full, 50, -50, 342, 122, .37F, .23F);
        near(unchanged.x(), .37F); near(unchanged.y(), .23F); // No travel: retain position for later resizing.
        for (float scale : new float[]{.5F, 1, 2}) {
            var bounds = ProgressHudLayout.fit(1920, 1080, scale, .5F, .5F);
            for (float delta : new float[]{-10, -1, 1, 10}) {
                var p = ProgressHudDrag.at(bounds, bounds.x() + delta, bounds.y() + delta, 1920, 1080, .5F, .5F);
                var after = ProgressHudLayout.fit(1920, 1080, scale, p.x(), p.y());
                near(after.x(), bounds.x() + delta); near(after.y(), bounds.y() + delta);
            }
        }
        System.out.println("PASS: progress editor grab offset, clamping, release/resize/scale cancellation, GUI-to-pixel conversion and 1/10-pixel moves");
    }
    private static void near(float a, float b) { check(Math.abs(a - b) < .001F, a + " != " + b); }
    private static void check(boolean value, String message) { if (!value) throw new AssertionError(message); }
}
