// Rays, an effect of the cinematics (cinematic.effect.RaysCpu is the same arithmetic on the CPU): around the place
// of the light, inside an oval lying along the rays, the lit pixels of the frame grow brighter and dimmer by waves
// that travel along the rays, each ray on its own time. Only the warm pixels, which the picture already lights, are
// changed: the light moves on its own lines.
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
    float fall = 1.0 - (u * u + v * v);
    if (fall > 0.0)
    {
        float warm = clamp((color.r - color.b) * 3.0, 0.0, 1.0);
        float pale = clamp((color.g - 0.3) * 3.0, 0.0, 1.0) * clamp(1.0 - abs(color.r - color.g) * 8.0, 0.0, 1.0);
        float lit = mix(warm, pale, tone);
        float shift = sin(v * 13.0 + clock * 0.9) * 1.7;
        float along = sin(abs(u) * 9.0 - clock * 2.6 + shift);
        float across = sin(v * 23.0 - clock * 1.7 + u * 5.0);
        float shimmer = 0.5 + 0.3 * along + 0.2 * across;
        float gain = strength * fall * lit * (shimmer - 0.35) * 0.9;
        float more = max(gain, 0.0);
        color = color * (1.0 + gain) + more * mix(vec3(0.3, 0.16, 0.04), vec3(0.14, 0.14, 0.18), tone);
    }
    gl_FragColor = vec4(clamp(color, 0.0, 1.0), 1.0);
}
