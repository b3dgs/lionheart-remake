// Candle, an effect of the cinematics (cinematic.effect.CandleCpu is the same arithmetic on the CPU): the flame
// above the place of the wick dances, each of its lines pushed aside by a wave that climbs it, and grows and shrinks
// with its flicker; the warm pixels of the whole frame, lit by it, follow the flicker; a glow of a few dithered
// levels is added around it.
uniform sampler2D u_source;
uniform vec2 u_outputSize;
uniform float originX;
uniform float originY;
uniform float clock;
uniform float strength;
uniform float size;
uniform float flicker;
varying vec2 v_texCoord;

// Threshold of a place in the ordered dither of 2 x 2.
float bayer2(vec2 a)
{
    a = floor(a);
    return fract(a.x / 2.0 + a.y * a.y * 0.75);
}

void main()
{
    vec2 p = vec2(v_texCoord.x, 1.0 - v_texCoord.y) * u_outputSize;
    vec2 origin = vec2(originX, originY);
    vec2 d = p - origin;
    float localX = d.x / size;
    float h = -d.y / size;
    float pulse = flicker * 2.0 - 1.0;
    vec2 q = p;
    if (h > -0.1 && h < 1.7 && abs(localX) < 0.9)
    {
        float lift = max(h, 0.0);
        float sx = localX - sin(lift * 4.5 - clock * 11.0) * 0.2 * lift;
        float sy = lift / (1.0 + 0.2 * pulse) + min(h, 0.0);
        q = clamp(origin + vec2(sx, -sy) * size, vec2(0.0), u_outputSize - 1.0);
    }
    q = floor(q) + 0.5;
    vec3 color = texture2D(u_source, vec2(q.x, u_outputSize.y - q.y) / u_outputSize).rgb;
    float warm = clamp((color.r - color.b) * 3.0, 0.0, 1.0);
    color *= 1.0 + strength * pulse * (0.05 + 0.2 * warm);
    float reach = size * 6.0 * (1.0 + 0.12 * pulse);
    float near = max(0.0, 1.0 - length(d + vec2(0.0, 0.5 * size)) / reach);
    float glow = strength * (0.5 + 0.15 * pulse) * near * near * near;
    vec2 pixel = floor(p);
    glow = floor(glow * 12.0 + bayer2(pixel * 0.5) * 0.25 + bayer2(pixel)) / 12.0;
    color += glow * vec3(1.0, 0.6, 0.2);
    gl_FragColor = vec4(clamp(color, 0.0, 1.0), 1.0);
}
