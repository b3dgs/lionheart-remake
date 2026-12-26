// Dust blown from the ground, an effect of the cinematics (cinematic.effect.BlownCpu is the same arithmetic on the
// CPU): a gust raises small clouds, motes of dust and crumbs of earth from the ground under it and carries them to the
// left, fast then slower. The clouds spread and thin out, the dust goes up, the earth falls back.
uniform sampler2D u_source;
uniform vec2 u_outputSize;
uniform float originX;
uniform float originY;
uniform float clock;
uniform float strength;
uniform float age;
uniform float lasts;
uniform float amount;
uniform float width;
varying vec2 v_texCoord;

// Number of a place, from 0 to 1, without a sine: the same on every renderer, and on the CPU (Shading.hash).
float hash(vec2 p)
{
    float a = fract(p.x * 0.1031);
    float b = fract(p.y * 0.1031);
    float s = a * (b + 33.33) + b * (a + 33.33) + a * (a + 33.33);
    return fract((a + s + b + s) * (a + s));
}

// Threshold of a place in the ordered dither of 2 x 2.
float bayer2(vec2 a)
{
    a = floor(a);
    return fract(a.x / 2.0 + a.y * a.y * 0.75);
}

// Part of its life a grain has lived: under 0 before the gust raises it, over 1 once it is gone.
float lived(float grain)
{
    float life = (0.35 + 0.25 * hash(vec2(grain, 4.0))) * lasts;
    return (age - hash(vec2(grain, 3.0)) * 0.3 * lasts) / life;
}

// Place of a grain on the ground, then moved to the left: x, and the way made in y, from 0 to 1.
vec2 blow(float grain, float time)
{
    float way = time * (2.0 - time);
    float x = (hash(vec2(grain, 1.0)) - 0.5) * 2.0 * width;
    return vec2(x - (0.3 + 0.7 * hash(vec2(grain, 2.0))) * 110.0 * (0.4 + 0.6 * amount) * way, way);
}

void main()
{
    vec3 color = texture2D(u_source, v_texCoord).rgb;
    vec2 pixel = vec2(v_texCoord.x, 1.0 - v_texCoord.y) * u_outputSize;
    vec2 d = pixel - vec2(originX, originY);
    float dither = bayer2(pixel * 0.5) * 0.25 + bayer2(pixel);
    for (int i = 0; i < 14; i++)
    {
        float grain = float(i) + 200.0;
        float time = lived(grain);
        if (float(i) + 0.5 < amount * 14.0 && time > 0.0 && time < 1.0)
        {
            vec2 place = blow(grain, time);
            float y = 18.0 * hash(vec2(grain, 5.0)) - 26.0 * place.y * hash(vec2(grain, 6.0));
            float size = 5.0 + 15.0 * place.y;
            float away = length(vec2(d.x - place.x, (d.y - y) * 1.8)) / size;
            float thick = clamp(1.0 - away, 0.0, 1.0) * min(time * 6.0, 1.0) * (1.0 - time * time);
            if (thick > dither)
            {
                color = mix(color, vec3(0.6, 0.47, 0.34), strength * 0.6);
            }
        }
    }
    for (int i = 0; i < 110; i++)
    {
        float grain = float(i);
        float time = lived(grain);
        if (grain + 0.5 < amount * 110.0 && time > 0.0 && time < 1.0)
        {
            vec2 place = blow(grain, time);
            float y = 18.0 * hash(vec2(grain, 5.0));
            float lift = 48.0 * (0.25 + 0.75 * hash(vec2(grain, 6.0)));
            float earth = hash(vec2(grain, 7.0)) < 0.3 ? 1.0 : 0.0;
            y -= lift * mix(place.y, 2.4 * time * (1.0 - time), earth);
            if (max(abs(d.x - place.x), abs(d.y - y)) <= 0.5 + 0.5 * earth)
            {
                float shown = min(time * 8.0, 1.0) * min((1.0 - time) * 2.5, 1.0);
                color = mix(color, mix(vec3(0.76, 0.62, 0.45), vec3(0.4, 0.28, 0.18), earth), shown * strength * 0.85);
            }
        }
    }
    gl_FragColor = vec4(clamp(color, 0.0, 1.0), 1.0);
}
