// Wind, an effect of the cinematics (cinematic.effect.WindCpu is the same arithmetic on the CPU): thin streaks of
// air leave the place of the effect in a fan around a direction, each at its own speed and on its own curve,
// stretching as it goes, bright at its head and fading along its tail, then start again.
uniform sampler2D u_source;
uniform vec2 u_outputSize;
uniform float originX;
uniform float originY;
uniform float clock;
uniform float strength;
uniform float dirX;
uniform float dirY;
uniform float fan;
uniform float reach;
varying vec2 v_texCoord;

// Number of a place, from 0 to 1, without a sine: the same on every renderer, and on the CPU (Shading.hash).
float hash(vec2 p)
{
    float a = fract(p.x * 0.1031);
    float b = fract(p.y * 0.1031);
    float s = a * (b + 33.33) + b * (a + 33.33) + a * (a + 33.33);
    return fract((a + s + b + s) * (a + s));
}

void main()
{
    vec3 color = texture2D(u_source, v_texCoord).rgb;
    vec2 d = vec2(v_texCoord.x, 1.0 - v_texCoord.y) * u_outputSize - vec2(originX, originY);
    float sum = 0.0;
    for (int i = 0; i < 24; i++)
    {
        float streak = float(i);
        float first = hash(vec2(streak, 1.0));
        float second = hash(vec2(streak, 2.0));
        float third = hash(vec2(streak, 3.0));
        float angle = (first - 0.5) * 2.0 * fan;
        float c = cos(angle);
        float s = sin(angle);
        vec2 dir = vec2(dirX * c - dirY * s, dirX * s + dirY * c);
        float run = fract(clock * (1.4 + 1.8 * second) + third);
        float head = (0.22 + 0.78 * run) * reach;
        float len = (0.16 + 0.3 * second) * reach * (0.4 + run);
        float way = d.x * dir.x + d.y * dir.y;
        float along = (head - way) / len;
        float side = d.y * dir.x - d.x * dir.y - (third - 0.5) * 0.55 * reach - (first - 0.5) * 0.45 * way * way / reach;
        if (along >= 0.0 && along <= 1.0 && abs(side) <= 0.7)
        {
            sum += (1.0 - along) * sin(3.14159 * run);
        }
    }
    color = mix(color, vec3(0.86, 0.9, 0.96), min(sum, 1.0) * strength * 0.8);
    gl_FragColor = vec4(clamp(color, 0.0, 1.0), 1.0);
}
