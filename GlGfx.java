package dev.ggvisuals.mc;

import dev.ggvisuals.core.Font;
import dev.ggvisuals.core.Gfx;
import java.nio.ByteBuffer;
import java.nio.FloatBuffer;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import org.lwjgl.opengl.GL33C;
import org.lwjgl.system.MemoryUtil;

/**
 * Independent renderer on raw OpenGL: own shader, buffers and font texture.
 * It draws onto the finished frame and restores every state it touches.
 */
final class GlGfx extends Gfx {
    private static final int STRIDE = 13;
    private float[] data = new float[1 << 16];
    private int n;
    private record Cut(int first, int[] clip) {}
    private final List<Cut> cuts = new ArrayList<>();
    private int program, vao, vbo, texture, screenLoc, width, height;
    private FloatBuffer upload;

    GlGfx(Font font) { super(font); }

    void begin(int w, int h) {
        width = w;
        height = h;
        n = 0;
        cuts.clear();
        cuts.add(new Cut(0, null));
    }

    private void vertex(float x, float y, float u, float v, int c, float a, float b, float d, float e, float mode) {
        if (n + STRIDE > data.length) data = Arrays.copyOf(data, data.length * 2);
        data[n++] = x; data[n++] = y; data[n++] = u; data[n++] = v;
        data[n++] = (c >> 16 & 255) / 255f; data[n++] = (c >> 8 & 255) / 255f;
        data[n++] = (c & 255) / 255f; data[n++] = (c >>> 24) / 255f;
        data[n++] = a; data[n++] = b; data[n++] = d; data[n++] = e; data[n++] = mode;
    }

    @Override
    protected void box(float x, float y, float w, float h, float r, float soft, float border, int top, int bottom) {
        if (w <= 0 || h <= 0) return;
        float hw = w / 2, hh = h / 2, e = soft + 1, cx = x + hw, cy = y + hh;
        float mode = soft > 0 ? 1 : border > 0 ? 2 : 0, extra = soft > 0 ? soft : border;
        r = Math.min(r, Math.min(hw, hh));
        float[][] q = {{-hw - e, -hh - e}, {hw + e, -hh - e}, {hw + e, hh + e}, {-hw - e, -hh - e}, {hw + e, hh + e}, {-hw - e, hh + e}};
        for (float[] p : q) vertex(cx + p[0], cy + p[1], p[0], p[1], p[1] < 0 ? top : bottom, hw, hh, r, extra, mode);
    }

    @Override
    protected void segPx(float x1, float y1, float x2, float y2, float half, int color) {
        float dx = x2 - x1, dy = y2 - y1, len = (float) Math.hypot(dx, dy);
        if (len < 0.001f) return;
        float ux = dx / len, uy = dy / len, hw = len / 2 + half, cx = (x1 + x2) / 2, cy = (y1 + y2) / 2;
        float ex = hw + 1, ey = half + 1;
        float[][] q = {{-ex, -ey}, {ex, -ey}, {ex, ey}, {-ex, -ey}, {ex, ey}, {-ex, ey}};
        for (float[] p : q) vertex(cx + ux * p[0] - uy * p[1], cy + uy * p[0] + ux * p[1], p[0], p[1], color, hw, half, half, 0, 0);
    }

    @Override
    protected void triPx(float x1, float y1, float x2, float y2, float x3, float y3, int c) {
        vertex(x1, y1, 0, 0, c, 0, 0, 0, 0, 3);
        vertex(x2, y2, 0, 0, c, 0, 0, 0, 0, 3);
        vertex(x3, y3, 0, 0, c, 0, 0, 0, 0, 3);
    }

    @Override
    protected void glyph(float x, float y, float w, float h, Font.Glyph g, float pxRange, int c) {
        float u0 = g.x() / (float) font.width, v0 = g.y() / (float) font.height;
        float u1 = (g.x() + g.w()) / (float) font.width, v1 = (g.y() + g.h()) / (float) font.height;
        vertex(x, y, u0, v0, c, 0, 0, 0, pxRange, 4);
        vertex(x + w, y, u1, v0, c, 0, 0, 0, pxRange, 4);
        vertex(x + w, y + h, u1, v1, c, 0, 0, 0, pxRange, 4);
        vertex(x, y, u0, v0, c, 0, 0, 0, pxRange, 4);
        vertex(x + w, y + h, u1, v1, c, 0, 0, 0, pxRange, 4);
        vertex(x, y + h, u0, v1, c, 0, 0, 0, pxRange, 4);
    }

    @Override
    protected void clipPx(float x, float y, float w, float h) {
        cuts.add(new Cut(n / STRIDE, new int[]{(int) x, (int) (height - y - h), Math.max(0, (int) w), Math.max(0, (int) h)}));
    }

    @Override
    public void unclip() { cuts.add(new Cut(n / STRIDE, null)); }

    private static int compile(int type, String source) {
        int s = GL33C.glCreateShader(type);
        GL33C.glShaderSource(s, source);
        GL33C.glCompileShader(s);
        if (GL33C.glGetShaderi(s, GL33C.GL_COMPILE_STATUS) == 0)
            throw new IllegalStateException("GG Visuals shader: " + GL33C.glGetShaderInfoLog(s));
        return s;
    }

    private void init() {
        int vs = compile(GL33C.GL_VERTEX_SHADER, """
                #version 330 core
                layout(location=0) in vec2 pos;
                layout(location=1) in vec2 uv;
                layout(location=2) in vec4 color;
                layout(location=3) in vec4 shape;
                layout(location=4) in float mode;
                uniform vec2 screen;
                out vec2 vUv; out vec4 vColor; out vec4 vShape; out float vMode;
                void main() {
                    vUv = uv; vColor = color; vShape = shape; vMode = mode;
                    gl_Position = vec4(pos.x / screen.x * 2.0 - 1.0, 1.0 - pos.y / screen.y * 2.0, 0.0, 1.0);
                }""");
        int fs = compile(GL33C.GL_FRAGMENT_SHADER, """
                #version 330 core
                in vec2 vUv; in vec4 vColor; in vec4 vShape; in float vMode;
                uniform sampler2D atlas;
                out vec4 frag;
                void main() {
                    float a = 1.0;
                    int m = int(vMode + 0.5);
                    if (m < 3) {
                        vec2 q = abs(vUv) - vShape.xy + vShape.z;
                        float d = length(max(q, 0.0)) + min(max(q.x, q.y), 0.0) - vShape.z;
                        if (m == 0) a = clamp(0.5 - d, 0.0, 1.0);
                        else if (m == 1) { float f = 1.0 - clamp(d / vShape.w, 0.0, 1.0); a = f * f * clamp(d + 1.0, 0.0, 1.0); }
                        else a = clamp(0.5 - d, 0.0, 1.0) * clamp(d + vShape.w + 0.5, 0.0, 1.0);
                    } else if (m == 4) {
                        a = clamp((texture(atlas, vUv).r - 0.5) * vShape.w + 0.5, 0.0, 1.0);
                    }
                    frag = vec4(vColor.rgb, vColor.a * a);
                }""");
        program = GL33C.glCreateProgram();
        GL33C.glAttachShader(program, vs);
        GL33C.glAttachShader(program, fs);
        GL33C.glLinkProgram(program);
        if (GL33C.glGetProgrami(program, GL33C.GL_LINK_STATUS) == 0)
            throw new IllegalStateException("GG Visuals link: " + GL33C.glGetProgramInfoLog(program));
        GL33C.glDeleteShader(vs);
        GL33C.glDeleteShader(fs);
        screenLoc = GL33C.glGetUniformLocation(program, "screen");
        GL33C.glUseProgram(program);
        GL33C.glUniform1i(GL33C.glGetUniformLocation(program, "atlas"), 0);

        vao = GL33C.glGenVertexArrays();
        vbo = GL33C.glGenBuffers();
        GL33C.glBindVertexArray(vao);
        GL33C.glBindBuffer(GL33C.GL_ARRAY_BUFFER, vbo);
        int[] sizes = {2, 2, 4, 4, 1};
        long offset = 0;
        for (int i = 0; i < sizes.length; i++) {
            GL33C.glEnableVertexAttribArray(i);
            GL33C.glVertexAttribPointer(i, sizes[i], GL33C.GL_FLOAT, false, STRIDE * 4, offset);
            offset += sizes[i] * 4L;
        }

        int[] unpack = {GL33C.GL_UNPACK_ALIGNMENT, GL33C.GL_UNPACK_ROW_LENGTH, GL33C.GL_UNPACK_SKIP_ROWS, GL33C.GL_UNPACK_SKIP_PIXELS};
        int[] saved = new int[unpack.length];
        for (int i = 0; i < unpack.length; i++) saved[i] = GL33C.glGetInteger(unpack[i]);
        int pbo = GL33C.glGetInteger(GL33C.GL_PIXEL_UNPACK_BUFFER_BINDING);
        GL33C.glBindBuffer(GL33C.GL_PIXEL_UNPACK_BUFFER, 0);
        GL33C.glPixelStorei(GL33C.GL_UNPACK_ALIGNMENT, 1);
        for (int i = 1; i < unpack.length; i++) GL33C.glPixelStorei(unpack[i], 0);
        texture = GL33C.glGenTextures();
        GL33C.glBindTexture(GL33C.GL_TEXTURE_2D, texture);
        ByteBuffer pixels = MemoryUtil.memAlloc(font.alpha.length);
        pixels.put(font.alpha).flip();
        GL33C.glTexImage2D(GL33C.GL_TEXTURE_2D, 0, GL33C.GL_R8, font.width, font.height, 0, GL33C.GL_RED,
                GL33C.GL_UNSIGNED_BYTE, pixels);
        MemoryUtil.memFree(pixels);
        GL33C.glTexParameteri(GL33C.GL_TEXTURE_2D, GL33C.GL_TEXTURE_MIN_FILTER, GL33C.GL_LINEAR);
        GL33C.glTexParameteri(GL33C.GL_TEXTURE_2D, GL33C.GL_TEXTURE_MAG_FILTER, GL33C.GL_LINEAR);
        for (int i = 0; i < unpack.length; i++) GL33C.glPixelStorei(unpack[i], saved[i]);
        GL33C.glBindBuffer(GL33C.GL_PIXEL_UNPACK_BUFFER, pbo);
    }

    private static void toggle(int cap, boolean on) {
        if (on) GL33C.glEnable(cap);
        else GL33C.glDisable(cap);
    }

    void end() {
        if (n == 0) return;
        int oldProgram = GL33C.glGetInteger(GL33C.GL_CURRENT_PROGRAM);
        int oldVao = GL33C.glGetInteger(GL33C.GL_VERTEX_ARRAY_BINDING);
        int oldVbo = GL33C.glGetInteger(GL33C.GL_ARRAY_BUFFER_BINDING);
        int oldUnit = GL33C.glGetInteger(GL33C.GL_ACTIVE_TEXTURE);
        GL33C.glActiveTexture(GL33C.GL_TEXTURE0);
        int oldTexture = GL33C.glGetInteger(GL33C.GL_TEXTURE_BINDING_2D);
        int oldSampler = GL33C.glGetInteger(GL33C.GL_SAMPLER_BINDING);
        int oldFbo = GL33C.glGetInteger(GL33C.GL_DRAW_FRAMEBUFFER_BINDING);
        int[] viewport = new int[4], scissor = new int[4], mask = new int[4];
        GL33C.glGetIntegerv(GL33C.GL_VIEWPORT, viewport);
        GL33C.glGetIntegerv(GL33C.GL_SCISSOR_BOX, scissor);
        GL33C.glGetIntegerv(GL33C.GL_COLOR_WRITEMASK, mask);
        boolean blend = GL33C.glIsEnabled(GL33C.GL_BLEND), depth = GL33C.glIsEnabled(GL33C.GL_DEPTH_TEST),
                cull = GL33C.glIsEnabled(GL33C.GL_CULL_FACE), clip = GL33C.glIsEnabled(GL33C.GL_SCISSOR_TEST);
        int srcRgb = GL33C.glGetInteger(GL33C.GL_BLEND_SRC_RGB), dstRgb = GL33C.glGetInteger(GL33C.GL_BLEND_DST_RGB),
                srcA = GL33C.glGetInteger(GL33C.GL_BLEND_SRC_ALPHA), dstA = GL33C.glGetInteger(GL33C.GL_BLEND_DST_ALPHA);

        if (program == 0) init();
        GL33C.glBindFramebuffer(GL33C.GL_DRAW_FRAMEBUFFER, 0);
        GL33C.glViewport(0, 0, width, height);
        GL33C.glEnable(GL33C.GL_BLEND);
        GL33C.glBlendFuncSeparate(GL33C.GL_SRC_ALPHA, GL33C.GL_ONE_MINUS_SRC_ALPHA, GL33C.GL_ONE, GL33C.GL_ONE_MINUS_SRC_ALPHA);
        GL33C.glDisable(GL33C.GL_DEPTH_TEST);
        GL33C.glDisable(GL33C.GL_CULL_FACE);
        GL33C.glColorMask(true, true, true, true);
        GL33C.glUseProgram(program);
        GL33C.glUniform2f(screenLoc, width, height);
        GL33C.glBindSampler(0, 0);
        GL33C.glBindTexture(GL33C.GL_TEXTURE_2D, texture);
        GL33C.glBindVertexArray(vao);
        GL33C.glBindBuffer(GL33C.GL_ARRAY_BUFFER, vbo);
        if (upload == null || upload.capacity() < n) {
            if (upload != null) MemoryUtil.memFree(upload);
            upload = MemoryUtil.memAllocFloat(data.length);
        }
        upload.clear();
        upload.put(data, 0, n).flip();
        GL33C.glBufferData(GL33C.GL_ARRAY_BUFFER, upload, GL33C.GL_STREAM_DRAW);
        for (int i = 0; i < cuts.size(); i++) {
            Cut c = cuts.get(i);
            int last = i + 1 < cuts.size() ? cuts.get(i + 1).first() : n / STRIDE;
            if (last <= c.first()) continue;
            toggle(GL33C.GL_SCISSOR_TEST, c.clip() != null);
            if (c.clip() != null) GL33C.glScissor(c.clip()[0], c.clip()[1], c.clip()[2], c.clip()[3]);
            GL33C.glDrawArrays(GL33C.GL_TRIANGLES, c.first(), last - c.first());
        }

        GL33C.glBindBuffer(GL33C.GL_ARRAY_BUFFER, oldVbo);
        GL33C.glBindVertexArray(oldVao);
        GL33C.glBindTexture(GL33C.GL_TEXTURE_2D, oldTexture);
        GL33C.glBindSampler(0, oldSampler);
        GL33C.glActiveTexture(oldUnit);
        GL33C.glUseProgram(oldProgram);
        GL33C.glBindFramebuffer(GL33C.GL_DRAW_FRAMEBUFFER, oldFbo);
        GL33C.glViewport(viewport[0], viewport[1], viewport[2], viewport[3]);
        GL33C.glScissor(scissor[0], scissor[1], scissor[2], scissor[3]);
        GL33C.glColorMask(mask[0] != 0, mask[1] != 0, mask[2] != 0, mask[3] != 0);
        GL33C.glBlendFuncSeparate(srcRgb, dstRgb, srcA, dstA);
        toggle(GL33C.GL_BLEND, blend);
        toggle(GL33C.GL_DEPTH_TEST, depth);
        toggle(GL33C.GL_CULL_FACE, cull);
        toggle(GL33C.GL_SCISSOR_TEST, clip);
    }
}
