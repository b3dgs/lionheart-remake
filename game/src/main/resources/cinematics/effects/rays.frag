// Rays, an effect of the cinematics (cinematic.effect.RaysCpu is the same arithmetic on the CPU): around the place
// of the light, inside an oval lying along the rays, shafts of light brighten in turn while a light runs along them.
// The pixels the picture already lights go to the colour of the light, and dim between two shafts: the warm ones for
// the sun, the grey ones for a pale light, whose shafts also show, fainter, on what they cross but the black and the
// warm pixels.
uniform sampler2D u_source;
uniform vec2 u_outputSize;
uniform float originX;
uniform float originY;
uniform float clock;
uniform float strength;
uniform float dirX;
uniform float dirY;
uniform float reach;
uniform float spread;
uniform float tone;
varying vec2 v_texCoord;

void main()
{
    vec3 color = texture2D(u_source, v_texCoord).rgb;
    vec2 d = vec2(v_texCoord.x, 1.0 - v_texCoord.y) * u_outputSize - vec2(originX, originY);
    float u = (d.x * dirX + d.y * dirY) / reach;
    float v = (d.y * dirX - d.x * dirY) / spread;
    float fall = clamp((1.0 - (u * u + v * v)) * 2.0, 0.0, 1.0) * strength;
    if (fall > 0.0)
    {
        float warm = clamp((color.r - color.b - 0.1) * 2.5, 0.0, 1.0);
        float pale = clamp((color.g - 0.15) * 2.5, 0.0, 1.0)
                     * clamp(1.0 - abs(color.r - color.g) * 8.0, 0.0, 1.0)
                     * clamp(1.0 - (color.r - color.b) * 8.0, 0.0, 1.0);
        float lit = mix(warm, pale, tone);
        float beam = 0.5 + 0.5 * sin(v * 9.0 - clock * 1.5 + sin(v * 4.0 + clock * 0.7) * 1.4);
        float flow = 0.5 + 0.5 * sin(abs(u) * 6.0 - clock * 3.8 + sin(v * 13.0 + clock * 0.9) * 1.7);
        float shimmer = beam * (0.4 + 0.6 * flow);
        float seen = clamp(max(color.r, max(color.g, color.b)) * 4.0 - 0.4, 0.0, 1.0) * (1.0 - warm) * tone;
        float gain = fall * (lit * max(shimmer - 0.2, 0.0) + seen * beam * shimmer * 0.22);
        float loss = fall * lit * max(0.2 - shimmer, 0.0);
        color = mix(color, mix(vec3(1.0, 0.84, 0.46), vec3(0.78, 0.8, 1.0), tone), gain);
        color *= 1.0 - loss * vec3(mix(0.6, 1.0, tone), 1.0, 1.0);
    }
    gl_FragColor = vec4(clamp(color, 0.0, 1.0), 1.0);
}
