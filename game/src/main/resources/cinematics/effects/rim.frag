// Rim, an effect of the cinematics (cinematic.effect.RimCpu is the same arithmetic on the CPU): the lit border of the
// clouds, found by its colours, the top one of its ramp and those next to it, glows: crests of light run along it
// while it breathes and dims between them, and it lights the pixels beside it.
uniform sampler2D u_source;
uniform vec2 u_outputSize;
uniform float originX;
uniform float originY;
uniform float clock;
uniform float strength;
uniform float red;
uniform float green;
uniform float blue;
varying vec2 v_texCoord;

// How much of the border a colour is: 1 for the top colours of the ramp, 0 from its dark ones.
float border(vec3 color)
{
    return clamp(((color.r - color.b) / max(red - blue, 0.1) - 0.4) * 3.0, 0.0, 1.0);
}

void main()
{
    vec3 color = texture2D(u_source, v_texCoord).rgb;
    float rim = border(color);
    float halo = 0.0;
    for (int j = -3; j <= 3; j++)
    {
        for (int i = -3; i <= 3; i++)
        {
            vec2 beside = vec2(float(i), float(j));
            float away = dot(beside, beside);
            vec2 place = v_texCoord + beside / u_outputSize;
            if (away > 0.5 && away < 10.5 && place.x > 0.0 && place.x < 1.0 && place.y > 0.0 && place.y < 1.0)
            {
                halo += border(texture2D(u_source, place).rgb) * (1.0 - away / 11.0);
            }
        }
    }
    if (rim + halo > 0.0)
    {
        vec2 d = vec2(v_texCoord.x, 1.0 - v_texCoord.y) * u_outputSize - vec2(originX, originY);
        float phase = d.x * 0.055 - d.y * 0.04 + sin(d.x * 0.021 + d.y * 0.05) * 1.2;
        float crest = 0.5 + 0.5 * sin(phase - clock * 3.0);
        float breath = 0.5 + 0.5 * sin(d.x * 0.012 + clock * 1.3);
        float light = 0.75 * crest * crest * crest + 0.25 * breath;
        color *= 1.0 - strength * 0.35 * rim * (1.0 - light) * vec3(0.6, 1.0, 1.0);
        color = mix(color, vec3(1.0, 0.88, 0.56), strength * 0.85 * rim * light);
        float glow = strength * 0.6 * clamp(halo * 0.09, 0.0, 1.0) * (1.0 - rim) * light;
        color += max(vec3(red, green, blue) - color, 0.0) * glow;
    }
    gl_FragColor = vec4(clamp(color, 0.0, 1.0), 1.0);
}
