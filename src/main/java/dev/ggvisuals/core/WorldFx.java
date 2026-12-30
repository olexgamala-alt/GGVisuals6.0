package dev.ggvisuals.core;

import java.awt.Color;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;

/** World-space effects, projected to the screen and drawn by our own renderer. */
public final class WorldFx {
    private record Circle(double x, double y, double z, double born) {}
    private record Point(double x, double y, double z, double born) {}

    private static final int[] CROSSHAIR_COLORS = {0, 0xFFFFFFFF, 0xFFFF4D4D, 0xFF4ADE80, 0xFF22D3EE, 0xFFFACC15, 0xFFF472B6, 0xFFFB923C};
    private static final int[] HIT_COLORS = {0xFF4ADE80, 0xFF3B82F6, 0xFF22D3EE, 0xFFA855F7, 0xFFEF4444, 0xFFFACC15, 0xFFF472B6, 0xFFFFFFFF, 0};
    private static final int[] ESP_COLORS = {0xFFFF3B5C, 0, 0xFF4ADE80, 0xFF3B82F6, 0xFF22D3EE, 0xFFA855F7, 0xFFFACC15, 0xFFFFFFFF};

    private final List<Circle> circles = new ArrayList<>();
    private final ArrayDeque<Point> trail = new ArrayDeque<>();
    private boolean wasGround = true;
    private double hitAt = -10;
    private double camX, camY, camZ, fx, fy, fz, rx, rz, ux, uy, uz, focal, cx, cy;

    public void hit(double now) { hitAt = now; }

    private static int pick(int[] arr, int idx, int accent) {
        if (idx < 0 || idx >= arr.length) return accent;
        return arr[idx] == 0 ? accent : arr[idx];
    }

    private static int rainbow(double phase) {
        return 0xFF000000 | (Color.HSBtoRGB((float) (phase - Math.floor(phase)), 0.85f, 1.0f) & 0xFFFFFF);
    }

    public void camera(GameState g, float w, float h) {
        double yaw = Math.toRadians(g.camYaw), pitch = Math.toRadians(g.camPitch);
        camX = g.camX; camY = g.camY; camZ = g.camZ;
        fx = -Math.sin(yaw) * Math.cos(pitch); fy = -Math.sin(pitch); fz = Math.cos(yaw) * Math.cos(pitch);
        rx = -Math.cos(yaw); rz = -Math.sin(yaw);
        ux = -rz * fy; uy = rz * fx - rx * fz; uz = rx * fy;
        focal = h / 2 / Math.tan(Math.toRadians(g.fov) / 2);
        cx = w / 2.0; cy = h / 2.0;
    }

    /** Screen position of a world point, or null when it is behind the camera. */
    public float[] project(double x, double y, double z) {
        double dx = x - camX, dy = y - camY, dz = z - camZ;
        double depth = dx * fx + dy * fy + dz * fz;
        if (depth < 0.1) return null;
        double side = dx * rx + dz * rz, up = dx * ux + dy * uy + dz * uz;
        return new float[]{(float) (cx + side / depth * focal), (float) (cy - up / depth * focal), (float) depth};
    }

    private void seg(Gfx g, float[] a, float[] b, float t, int c) {
        if (a != null && b != null) g.line(a[0], a[1], b[0], b[1], t, c);
    }

    private void ring(Gfx g, double x, double y, double z, double radius, float thick, int color) {
        float[] prev = null;
        for (int i = 0; i <= 44; i++) {
            double a = i / 44.0 * Math.PI * 2;
            float[] p = project(x + Math.cos(a) * radius, y, z + Math.sin(a) * radius);
            seg(g, prev, p, thick, color);
            prev = p;
        }
    }

    private void drawHitFlash(Gfx g, GameState.Body b, int color, float intensity) {
        if (b == null || b.hurt() <= 0.01f) return;
        float[] top = project(b.x(), b.y() + b.height(), b.z());
        float[] bottom = project(b.x(), b.y(), b.z());
        float[] mid = project(b.x(), b.y() + b.height() * 0.5, b.z());
        if (top == null || bottom == null || mid == null) return;
        float hh = Math.abs(bottom[1] - top[1]) / 2f + 2f;
        float hw = Math.max(8f, hh * 0.42f);
        float a = b.hurt() * intensity;
        g.glow(mid[0] - hw, mid[1] - hh, hw * 2f, hh * 2f, hw * 0.6f, Math.max(6f, hw * 0.6f), Theme.alpha(color, a * 0.55f));
        g.rect(mid[0] - hw, mid[1] - hh, hw * 2f, hh * 2f, Math.min(hw, 12f), Theme.alpha(color, a * 0.42f));
    }

    public void draw(Gfx g, GameState s, App app, double now, float w, float h) {
        if (!s.world || s.self == null) {
            circles.clear();
            trail.clear();
            return;
        }
        camera(s, w, h);
        int accent = app.theme().accent;
        GameState.Body me = s.self;

        // HitColor: custom colored damage flash on hurt entities
        if (app.on("hitcolor")) {
            int hc = pick(HIT_COLORS, app.choice("hitcolor", "color"), accent);
            float inten = app.value("hitcolor", "alpha") / 100f;
            if (s.targetBody != null && s.targetBody.hurt() > 0) drawHitFlash(g, s.targetBody, hc, inten);
            for (GameState.Body p : s.visiblePlayers) {
                if (p.hurt() > 0 && (s.targetBody == null || Math.abs(p.x() - s.targetBody.x()) > 0.1 || Math.abs(p.z() - s.targetBody.z()) > 0.1)) {
                    drawHitFlash(g, p, hc, inten);
                }
            }
        }

        // JumpCircle
        if (app.on("jumpcircle") && wasGround && !s.onGround) circles.add(new Circle(me.x(), me.y() + 0.02, me.z(), now));
        wasGround = s.onGround;
        circles.removeIf(c -> now - c.born() > 1.35 || !app.on("jumpcircle"));
        for (Circle c : circles) {
            float t = (float) ((now - c.born()) / 1.35);
            int style = app.choice("jumpcircle", "style");
            float ease = 1f - (1f - t) * (1f - t);
            float fade = 1f - t;
            int col = Theme.alpha(accent, fade);
            if (style == 0) {
                // Glow Double
                ring(g, c.x(), c.y(), c.z(), 0.25 + ease * 1.55, 6.5f * fade + 1f, Theme.alpha(accent, fade * 0.35f));
                ring(g, c.x(), c.y(), c.z(), 0.25 + ease * 1.55, 2.6f, col);
                ring(g, c.x(), c.y(), c.z(), 0.12 + ease * 1.05, 1.8f, Theme.alpha(0xFFFFFFFF, fade * 0.7f));
            } else if (style == 1) {
                ring(g, c.x(), c.y(), c.z(), 0.3 + ease * 1.4, 3f, col);
            } else if (style == 2) {
                ring(g, c.x(), c.y(), c.z(), 0.3 + ease * 1.4, 2f + 8f * fade, col);
            } else {
                // Wave
                for (int k = 0; k < 3; k++) {
                    float off = Math.max(0f, ease - k * 0.14f);
                    if (off > 0) ring(g, c.x(), c.y(), c.z(), 0.2 + off * 1.6, 2.2f, Theme.alpha(accent, fade * (1f - k * 0.28f)));
                }
            }
        }

        // Trail
        if (app.on("trail")) {
            Point last = trail.peekLast();
            if (last == null || Math.hypot(Math.hypot(me.x() - last.x(), me.z() - last.z()), me.y() - last.y()) > 0.09)
                trail.addLast(new Point(me.x(), me.y() + 0.12, me.z(), now));
        }
        while (!trail.isEmpty() && (now - trail.peekFirst().born() > 1.2 || trail.size() > 120 || !app.on("trail")))
            trail.removeFirst();
        drawTrail(g, app.choice("trail", "style"), accent, now);

        // TargetESP
        GameState.Body t = s.targetBody;
        if (app.on("targetesp") && t != null) {
            int ec = pick(ESP_COLORS, app.choice("targetesp", "color"), accent);
            float ts = app.value("targetesp", "size") / 100f;
            target(g, t, app.choice("targetesp", "style"), ec, ts, now);
        }

        // Wings (compact matte black default)
        if (app.on("wings") && s.thirdPerson) {
            float ws = app.value("wings", "size") / 100f;
            wings(g, me, app.choice("wings", "style"), accent, ws, now);
        }
    }

    private void drawTrail(Gfx g, int style, int accent, double now) {
        Point prev = null;
        int idx = 0;
        for (Point p : trail) {
            float life = Math.max(0, 1 - (float) ((now - p.born()) / 1.2));
            int base = style == 5 ? rainbow(now * 0.6 + idx * 0.03) : accent;
            int col = Theme.alpha(base, life);
            float[] a = project(p.x(), p.y(), p.z());
            if (style == 2) {
                if (a != null) g.circle(a[0], a[1], Math.min(8, 14 / a[2]) * life + 1, col);
            } else if (style == 3) {
                double lift = (1 - life) * 0.55;
                double sway = Math.sin(idx * 1.9 + now * 4) * 0.18;
                float[] sp = project(p.x() + sway, p.y() + lift, p.z() + Math.cos(idx * 1.3 + now * 3) * 0.18);
                if (sp != null) {
                    float sz = Math.min(7, 10 / sp[2]) * life + 1.2f;
                    g.glow(sp[0] - sz / 2, sp[1] - sz / 2, sz, sz, sz / 2, sz * 1.8f, Theme.alpha(base, life * 0.7f));
                    g.line(sp[0] - sz, sp[1], sp[0] + sz, sp[1], 1.3f, col);
                    g.line(sp[0], sp[1] - sz, sp[0], sp[1] + sz, 1.3f, col);
                }
            } else if (style == 4) {
                double ang = idx * 0.55 + now * 5;
                double r = 0.35 * life;
                float[] p1 = project(p.x() + Math.cos(ang) * r, p.y() + 0.5 + Math.sin(ang * 0.5) * 0.3, p.z() + Math.sin(ang) * r);
                float[] p2 = project(p.x() - Math.cos(ang) * r, p.y() + 0.5 - Math.sin(ang * 0.5) * 0.3, p.z() - Math.sin(ang) * r);
                if (p1 != null) g.circle(p1[0], p1[1], Math.min(6, 9 / p1[2]) * life + 1, col);
                if (p2 != null) g.circle(p2[0], p2[1], Math.min(6, 9 / p2[2]) * life + 1, Theme.alpha(0xFFFFFFFF, life * 0.85f));
            } else if (style == 6) {
                // Wave
                double wy = p.y() + 0.35 + Math.sin(idx * 0.45 + now * 5.5) * 0.25;
                float[] wa = project(p.x(), wy, p.z());
                if (prev != null) {
                    double pwy = prev.y() + 0.35 + Math.sin((idx - 1) * 0.45 + now * 5.5) * 0.25;
                    seg(g, project(prev.x(), pwy, prev.z()), wa, 4.2f * life + 1f, Theme.alpha(base, life * 0.45f));
                    seg(g, project(prev.x(), pwy, prev.z()), wa, 2f, col);
                }
            } else if (prev != null) {
                float[] pa = project(prev.x(), prev.y(), prev.z());
                if (style == 0) {
                    // Glow Ribbon
                    float[] pb = project(prev.x(), prev.y() + 0.65, prev.z());
                    float[] b = project(p.x(), p.y() + 0.65, p.z());
                    seg(g, pa, a, 7f * life + 1f, Theme.alpha(base, life * 0.25f));
                    seg(g, pb, b, 7f * life + 1f, Theme.alpha(base, life * 0.25f));
                    seg(g, pa, a, 2.8f, col);
                    seg(g, pb, b, 2.8f, col);
                    seg(g, a, b, 1.4f, Theme.alpha(base, life * 0.4f));
                } else {
                    seg(g, pa, a, style == 5 ? 4.5f * life + 1 : 3, col);
                    if (style == 5) {
                        float[] pb = project(prev.x(), prev.y() + 0.65, prev.z());
                        float[] b = project(p.x(), p.y() + 0.65, p.z());
                        seg(g, pb, b, 3.5f * life + 1, col);
                        seg(g, a, b, 1.5f, Theme.alpha(base, life * 0.45f));
                    }
                }
            }
            prev = p;
            idx++;
        }
    }

    private void target(Gfx g, GameState.Body t, int style, int col, float scale, double now) {
        double r = t.width() * 0.9, mid = t.y() + t.height() / 2;
        if (style == 1) {
            // Ring
            double y = t.y() + (Math.sin(now * 3) * 0.5 + 0.5) * t.height();
            ring(g, t.x(), y, t.z(), r, 3, col);
            ring(g, t.x(), y - 0.12, t.z(), r, 1.5f, Theme.alpha(col, 0.4f));
            return;
        }
        if (style == 3) {
            // Orbits
            for (int k = 0; k < 3; k++) for (int i = 0; i < 10; i++) {
                double a = now * 3 + k * Math.PI * 2 / 3 - i * 0.14;
                float[] p = project(t.x() + Math.cos(a) * r, mid + Math.sin(a * 0.7 + k) * 0.6, t.z() + Math.sin(a) * r);
                if (p != null) g.circle(p[0], p[1], Math.min(7, 10 / p[2]) * (1 - i / 12f) + 1, Theme.alpha(col, 1 - i / 11f));
            }
            return;
        }
        float[] top = project(t.x(), t.y() + t.height(), t.z()), bottom = project(t.x(), t.y(), t.z()),
                c = project(t.x(), mid, t.z());
        if (top == null || bottom == null || c == null) return;
        float hh = Math.abs(bottom[1] - top[1]) / 2 + 4, hw = hh * 0.55f;

        if (style == 0) {
            // Rotating rounded corner brackets (matches user's reference screenshot!)
            float rad = Math.max(20f, Math.min(110f, hh * 0.62f * scale)) * (1f + 0.06f * (float) Math.sin(now * 5.0));
            double rot = now * 1.15;
            float thick = Math.max(3.2f, rad * 0.11f);
            float arm = rad * 0.48f;
            int glowCol = Theme.alpha(col, 0.32f);
            for (int i = 0; i < 4; i++) {
                double a = rot + i * Math.PI / 2.0 + Math.PI / 4.0;
                double ux1 = Math.cos(a), uy1 = Math.sin(a);
                // Corner position
                float cxp = c[0] + (float) (ux1 * rad);
                float cyp = c[1] + (float) (uy1 * rad);
                // Two tangent edge directions pointing toward adjacent corners
                double d1x = -Math.sin(a - Math.PI / 4.0), d1y = Math.cos(a - Math.PI / 4.0);
                double d2x = Math.cos(a - Math.PI / 4.0), d2y = Math.sin(a - Math.PI / 4.0);
                float e1x = cxp + (float) (d1x * arm), e1y = cyp + (float) (d1y * arm);
                float e2x = cxp - (float) (d2x * arm), e2y = cyp - (float) (d2y * arm);
                // Soft glow under bracket
                g.line(cxp, cyp, e1x, e1y, thick * 2.1f, glowCol);
                g.line(cxp, cyp, e2x, e2y, thick * 2.1f, glowCol);
                // Crisp solid bracket arms
                g.line(cxp, cyp, e1x, e1y, thick, col);
                g.line(cxp, cyp, e2x, e2y, thick, col);
                g.circle(cxp, cyp, thick * 0.55f, col);
            }
        } else if (style == 2) {
            // Static Box Corners
            float len = hw * 0.45f;
            for (int sx = -1; sx <= 1; sx += 2) for (int sy = -1; sy <= 1; sy += 2) {
                float x = c[0] + sx * hw, y = c[1] + sy * hh;
                g.line(x, y, x - sx * len, y, 2.5f, col);
                g.line(x, y, x, y - sy * len, 2.5f, col);
            }
        } else {
            // Diamond
            double a = now * 2;
            float rad = hw * 0.8f * scale;
            for (int i = 0; i < 4; i++) {
                double p = a + i * Math.PI / 2, q = p + Math.PI / 2;
                g.line(c[0] + rad * (float) Math.cos(p), c[1] + rad * (float) Math.sin(p),
                        c[0] + rad * (float) Math.cos(q), c[1] + rad * (float) Math.sin(q), 3, col);
            }
        }
    }

    private float[] wingPt(GameState.Body me, double sideX, double sideZ, double backX, double backZ,
                           double shoulder, double flap, double backBase, int side, double outVal, double yVal, float ws) {
        double sx = outVal * ws;
        double sy = yVal * ws;
        double out = sx * Math.cos(flap);
        double back = backBase + sx * Math.sin(flap);
        return project(me.x() + sideX * out * side + backX * back, shoulder + sy,
                me.z() + sideZ * out * side + backZ * back);
    }

    private void drawPoly(Gfx g, float[][] pts, int fill, int edge, float edgeT) {
        for (int i = 0; i < pts.length; i++) if (pts[i] == null) return;
        for (int i = 1; i + 1 < pts.length; i++)
            g.tri(pts[0][0], pts[0][1], pts[i][0], pts[i][1], pts[i + 1][0], pts[i + 1][1], fill);
        if (edge != 0 && edgeT > 0) {
            for (int i = 0; i < pts.length; i++)
                seg(g, pts[i], pts[(i + 1) % pts.length], edgeT, edge);
        }
    }

    private void wings(Gfx g, GameState.Body me, int style, int accent, float ws, double now) {
        double yaw = Math.toRadians(me.yaw());
        double backX = Math.sin(yaw), backZ = -Math.cos(yaw), sideX = Math.cos(yaw), sideZ = Math.sin(yaw);
        double flap = 0.24 + Math.sin(now * 2.6) * 0.16;
        double shoulder = me.y() + me.height() * 0.72;
        double camDot = fx * backX + fz * backZ;
        boolean frontView = camDot > 0.20;
        // In front-facing F5, anchor wings strictly outside the player's torso so they never overlap the skin
        float df = frontView ? 0.90f : 1.0f;
        double backBase = frontView ? 0.32 : 0.20;
        float[] bodyC = project(me.x(), me.y() + me.height() * 0.5, me.z());
        float[] bodyT = project(me.x(), me.y() + me.height(), me.z());
        float torsoHalfW = (bodyC != null && bodyT != null) ? Math.abs(bodyC[1] - bodyT[1]) * 0.28f : 0f;

        for (int side = -1; side <= 1; side += 2) {
            boolean clippedFront = false;
            if (frontView && bodyC != null && torsoHalfW > 2f) {
                float[] shoulderOut = wingPt(me, sideX, sideZ, backX, backZ, shoulder, flap, backBase, side, 0.22, 0.0, ws);
                if (shoulderOut != null) {
                    float dirX = shoulderOut[0] - bodyC[0];
                    if (dirX >= 0) g.clip(bodyC[0] + torsoHalfW, 0, 4000, 4000);
                    else g.clip(0, 0, Math.max(0, bodyC[0] - torsoHalfW), 4000);
                    clippedFront = true;
                }
            }
            if (style == 0) {
                // 0: Silver Angel (layered white/grey pixel-stepped feathered wings)
                double[][] outer = {{0.06, -0.05}, {0.32, 0.22}, {0.82, 0.48}, {1.38, 0.68}, {1.30, 0.44},
                        {1.12, 0.28}, {1.06, 0.10}, {0.92, -0.04}, {0.82, -0.18}, {0.62, -0.28}, {0.38, -0.24}, {0.18, -0.18}};
                double[][] mid = {{0.10, -0.02}, {0.34, 0.20}, {0.78, 0.40}, {1.16, 0.50}, {1.02, 0.24},
                        {0.84, 0.06}, {0.66, -0.10}, {0.42, -0.16}, {0.22, -0.12}};
                double[][] inner = {{0.12, 0.02}, {0.36, 0.18}, {0.68, 0.30}, {0.88, 0.22}, {0.72, 0.02}, {0.44, -0.08}};
                float[][] po = new float[outer.length][];
                float[][] pm = new float[mid.length][];
                float[][] pi = new float[inner.length][];
                for (int i = 0; i < outer.length; i++) po[i] = wingPt(me, sideX, sideZ, backX, backZ, shoulder, flap, backBase, side, outer[i][0], outer[i][1], ws);
                for (int i = 0; i < mid.length; i++) pm[i] = wingPt(me, sideX, sideZ, backX, backZ, shoulder, flap, backBase - 0.01, side, mid[i][0], mid[i][1], ws);
                for (int i = 0; i < inner.length; i++) pi[i] = wingPt(me, sideX, sideZ, backX, backZ, shoulder, flap, backBase - 0.02, side, inner[i][0], inner[i][1], ws);
                drawPoly(g, po, Theme.alpha(0xFFB4BAC2, 0.90f * df), Theme.alpha(0xFF6B7280, 0.92f * df), 1.6f);
                drawPoly(g, pm, Theme.alpha(0xFFD5DAE0, 0.88f * df), Theme.alpha(0xFF8C949E, 0.72f * df), 1.2f);
                drawPoly(g, pi, Theme.alpha(0xFFEDF0F4, 0.85f * df), Theme.alpha(0xFF7D8590, 0.65f * df), 1.1f);
                // Top wing arm ridge
                for (int i = 0; i < 3; i++) seg(g, po[i], po[i + 1], 2.8f, Theme.alpha(0xFF5D656E, 0.95f * df));
            } else if (style == 1) {
                // 1: Fire Demon (dark plum bone frame + fiery crimson->orange->gold membrane)
                double[][] memOuter = {{0.10, -0.05}, {0.36, 0.42}, {0.72, 0.56}, {1.26, 0.30},
                        {1.02, 0.04}, {0.82, -0.22}, {0.58, -0.44}, {0.34, -0.18}};
                double[][] memMid = {{0.14, 0.00}, {0.36, 0.36}, {0.68, 0.46}, {1.12, 0.24},
                        {0.88, 0.02}, {0.68, -0.18}, {0.48, -0.34}, {0.28, -0.14}};
                double[][] memCore = {{0.18, 0.04}, {0.36, 0.28}, {0.62, 0.36}, {0.92, 0.18},
                        {0.72, -0.02}, {0.52, -0.16}};
                float[][] po = new float[memOuter.length][];
                float[][] pm = new float[memMid.length][];
                float[][] pc = new float[memCore.length][];
                for (int i = 0; i < memOuter.length; i++) po[i] = wingPt(me, sideX, sideZ, backX, backZ, shoulder, flap, backBase, side, memOuter[i][0], memOuter[i][1], ws);
                for (int i = 0; i < memMid.length; i++) pm[i] = wingPt(me, sideX, sideZ, backX, backZ, shoulder, flap, backBase - 0.01, side, memMid[i][0], memMid[i][1], ws);
                for (int i = 0; i < memCore.length; i++) pc[i] = wingPt(me, sideX, sideZ, backX, backZ, shoulder, flap, backBase - 0.02, side, memCore[i][0], memCore[i][1], ws);
                drawPoly(g, po, Theme.alpha(0xFFEA580C, 0.90f * df), Theme.alpha(0xFFFF9F1C, 0.95f * df), 2.0f);
                drawPoly(g, pm, Theme.alpha(0xFFB91C1C, 0.92f * df), 0, 0);
                drawPoly(g, pc, Theme.alpha(0xFF450A14, 0.90f * df), 0, 0);
                // Dark bone ribs + glowing orange tips
                float[] joint = wingPt(me, sideX, sideZ, backX, backZ, shoulder, flap, backBase - 0.02, side, 0.44, 0.46, ws);
                float[] tip1 = wingPt(me, sideX, sideZ, backX, backZ, shoulder, flap, backBase, side, 1.28, 0.30, ws);
                float[] tip2 = wingPt(me, sideX, sideZ, backX, backZ, shoulder, flap, backBase, side, 0.84, -0.22, ws);
                float[] tip3 = wingPt(me, sideX, sideZ, backX, backZ, shoulder, flap, backBase, side, 0.58, -0.46, ws);
                float[] root = wingPt(me, sideX, sideZ, backX, backZ, shoulder, flap, backBase - 0.02, side, 0.08, -0.06, ws);
                seg(g, root, joint, 4.2f, Theme.alpha(0xFF1A0E1B, 0.98f * df));
                seg(g, joint, tip1, 3.2f, Theme.alpha(0xFF1A0E1B, 0.96f * df));
                seg(g, joint, tip2, 2.4f, Theme.alpha(0xFF1A0E1B, 0.95f * df));
                seg(g, joint, tip3, 2.4f, Theme.alpha(0xFF1A0E1B, 0.95f * df));
                for (float[] tp : new float[][]{joint, tip1, tip2, tip3}) {
                    if (tp != null) g.circle(tp[0], tp[1], Math.max(2f, 3.4f * ws), Theme.alpha(0xFFFF8C1A, 0.95f * df));
                }
            } else if (style == 2) {
                // 2: Crimson Blades (sharp black mechanical mount + 3 sweeping black/crimson blades)
                double[][][] blades = {
                        {{0.20, 0.16}, {0.42, 0.28}, {1.38, 0.10}, {1.26, -0.02}, {0.36, 0.08}},
                        {{0.18, 0.04}, {0.44, 0.02}, {1.24, -0.26}, {1.12, -0.36}, {0.34, -0.08}},
                        {{0.16, -0.06}, {0.38, -0.14}, {1.06, -0.60}, {0.92, -0.68}, {0.26, -0.22}}
                };
                for (double[][] bl : blades) {
                    float[][] bp = new float[bl.length][];
                    for (int i = 0; i < bl.length; i++)
                        bp[i] = wingPt(me, sideX, sideZ, backX, backZ, shoulder, flap, backBase, side, bl[i][0], bl[i][1], ws);
                    drawPoly(g, bp, Theme.alpha(0xFFE11D48, 0.95f * df), Theme.alpha(0xFF0E0E12, 0.98f * df), 2.0f);
                    // Black upper spine of each blade
                    seg(g, bp[0], bp[1], 3.8f, Theme.alpha(0xFF0E0E12, 0.98f * df));
                    seg(g, bp[1], bp[2], 3.2f, Theme.alpha(0xFF0E0E12, 0.98f * df));
                }
                // Black armored shoulder hub with crimson core
                double[][] hub = {{0.06, 0.18}, {0.24, 0.24}, {0.30, -0.02}, {0.14, -0.18}, {0.06, -0.08}};
                float[][] hp = new float[hub.length][];
                for (int i = 0; i < hub.length; i++)
                    hp[i] = wingPt(me, sideX, sideZ, backX, backZ, shoulder, flap, backBase - 0.02, side, hub[i][0], hub[i][1], ws);
                drawPoly(g, hp, Theme.alpha(0xFF101015, 0.98f * df), Theme.alpha(0xFFE11D48, 0.85f * df), 1.4f);
                float[] core = wingPt(me, sideX, sideZ, backX, backZ, shoulder, flap, backBase - 0.03, side, 0.17, 0.04, ws);
                if (core != null) g.circle(core[0], core[1], Math.max(2f, 3.6f * ws), Theme.alpha(0xFFFF2455, 0.95f * df));
            } else {
                // 3: Ender Violet (wide matte obsidian feathered wings + glowing magenta rune edges & tips)
                double[][] outer = {{0.06, 0.04}, {0.38, 0.24}, {0.92, 0.44}, {1.62, 0.56}, {1.38, 0.26},
                        {1.48, 0.06}, {1.16, -0.08}, {1.18, -0.32}, {0.86, -0.22}, {0.78, -0.44}, {0.48, -0.24}, {0.20, -0.18}};
                double[][] inner = {{0.10, 0.04}, {0.40, 0.20}, {0.86, 0.34}, {1.36, 0.38}, {1.06, 0.12},
                        {0.84, -0.08}, {0.58, -0.18}, {0.26, -0.12}};
                float[][] po = new float[outer.length][];
                float[][] pi = new float[inner.length][];
                for (int i = 0; i < outer.length; i++) po[i] = wingPt(me, sideX, sideZ, backX, backZ, shoulder, flap, backBase, side, outer[i][0], outer[i][1], ws);
                for (int i = 0; i < inner.length; i++) pi[i] = wingPt(me, sideX, sideZ, backX, backZ, shoulder, flap, backBase - 0.01, side, inner[i][0], inner[i][1], ws);
                // Soft purple glow at feather tips
                if (po[3] != null) g.glow(po[3][0] - 8, po[3][1] - 8, 16, 16, 8, 16 * ws, Theme.alpha(0xFFD946EF, 0.30f * df));
                drawPoly(g, po, Theme.alpha(0xFF14111E, 0.94f * df), Theme.alpha(0xFFD946EF, 0.94f * df), 2.0f);
                drawPoly(g, pi, Theme.alpha(0xFF211A33, 0.88f * df), Theme.alpha(0xFFA855F7, 0.65f * df), 1.3f);
                // Glowing magenta veins along the main wing arm
                for (int i = 0; i < 3; i++) seg(g, po[i], po[i + 1], 2.5f, Theme.alpha(0xFFE879F9, 0.92f * df));
                for (int i = 4; i < po.length - 1; i += 2) seg(g, po[2], po[i], 1.2f, Theme.alpha(0xFFC026D3, 0.65f * df));
            }
            if (clippedFront) g.unclip();
        }
    }

    /** Screen-space effects: crosshair, hit marker, direction arrows. */
    public void overlay(Gfx g, GameState s, App app, double now, float w, float h) {
        if (!s.world) return;
        float x = w / 2, y = h / 2;
        int accent = app.theme().accent;
        if (app.on("crosshair") && !s.thirdPerson) {
            float r = app.value("crosshair", "size") / 2.2f;
            float t = Math.max(1.8f, r / 10f);
            int st = app.choice("crosshair", "style");
            int col = pick(CROSSHAIR_COLORS, app.choice("crosshair", "color"), accent);
            if (st == 0) {
                float gap = Math.max(2.5f, r * 0.28f);
                g.line(x - r, y, x - gap, y, t, col);
                g.line(x + gap, y, x + r, y, t, col);
                g.line(x, y - r, x, y - gap, t, col);
                g.line(x, y + gap, x, y + r, t, col);
            } else if (st == 1) {
                g.circle(x, y, Math.max(2f, r * 0.28f), col);
            } else if (st == 2) {
                g.ring(x, y, r, t, col);
                g.circle(x, y, Math.max(1.5f, t * 0.7f), col);
            } else {
                for (int i = -1; i <= 1; i += 2) for (int j = -1; j <= 1; j += 2) {
                    g.line(x + i * r, y + j * r, x + i * r * 0.48f, y + j * r, t, col);
                    g.line(x + i * r, y + j * r, x + i * r, y + j * r * 0.48f, t, col);
                }
            }
        }
        float since = (float) (now - hitAt);
        if (app.on("hitmarker") && since < 0.35f) {
            float r = app.value("hitmarker", "size"), in = r * 0.45f;
            int col = Theme.alpha(0xFFFFFF, 1 - since / 0.35f);
            for (int i = -1; i <= 1; i += 2) for (int j = -1; j <= 1; j += 2)
                g.line(x + i * in, y + j * in, x + i * r, y + j * r, 2, col);
        }
        if (app.on("arrows") && s.self != null) {
            float radius = app.value("arrows", "radius");
            for (GameState.Body p : s.visiblePlayers) {
                double bearing = Math.toDegrees(Math.atan2(-(p.x() - s.self.x()), p.z() - s.self.z()));
                double a = Math.toRadians(bearing - s.camYaw);
                float dx = (float) Math.sin(a), dy = (float) -Math.cos(a);
                float tx = x + dx * (radius + 16), ty = y + dy * (radius + 16);
                float bx = x + dx * radius, by = y + dy * radius;
                float lx = bx - dy * 8, ly = by + dx * 8;
                float rx2 = bx + dy * 8, ry2 = by - dx * 8;
                // Neon outer glow
                g.glow(tx - 6, ty - 6, 12, 12, 6, 12, Theme.alpha(accent, 0.45f));
                g.line(lx, ly, tx, ty, 5.2f, Theme.alpha(accent, 0.35f));
                g.line(rx2, ry2, tx, ty, 5.2f, Theme.alpha(accent, 0.35f));
                // Crisp neon chevron body + bright white core
                g.tri(tx, ty, lx, ly, rx2, ry2, Theme.alpha(accent, 0.90f));
                g.line(lx, ly, tx, ty, 2.2f, accent);
                g.line(rx2, ry2, tx, ty, 2.2f, accent);
                g.line(tx - dx * 3, ty - dy * 3, bx + dx * 2, by + dy * 2, 1.5f, 0xCCFFFFFF);
            }
        }
    }
}
