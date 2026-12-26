// Breaths of wind, an effect of the cinematics (cinematic.effect.BreezeCpu is the same arithmetic on the CPU), those
// of the sixth world (view.ambience.WindDrawing): long thin lines run to the left along a slow wave of the air, by
// pieces of 4 pixels, fading at both ends. Each lives a short time, then comes back elsewhere after a pause, or stays
// away while the wind is low.
uniform sampler2D u_source;
uniform vec2 u_outputSize;
uniform float originX;
uniform float originY;
uniform float clock;
uniform float strength;
uniform float width;
uniform float height;
uniform float lines;
uniform float wind;
uniform float flight;
varying vec2 v_texCoord;

// Rest of the division of a whole number by 289.
float wrap(float x)
{
    return x - floor((x + 0.5) / 289.0) * 289.0;
}

// Another place for each whole number from 0 to 288.
float permute(float x)
{
    return wrap((x * 34.0 + 1.0) * x);
}

// Number of a line in one of its lives, from 0 to 1. Every step is a whole number that a float holds, so it is the same
// on every renderer to the last digit, and on the CPU (Shading.number): a line one row away would show.
float number(float line, float count)
{
    return permute(wrap(permute(line) + wrap(count))) / 289.0;
}

void main()
{
    vec3 color = texture2D(u_source, v_texCoord).rgb;
    vec2 d = floor(vec2(v_texCoord.x, 1.0 - v_texCoord.y) * u_outputSize) - vec2(originX, originY);
    for (int i = 0; i < 24; i++)
    {
        float line = float(i) * 11.0;
        float turn = 2.8 + 0.4 * number(line, 1.0);
        float shift = number(line, 2.0);
        float count = floor(clock / turn + shift);
        float life = 1.4 + 1.4 * number(line + 1.0, count);
        float time = (clock / turn + shift - count) * turn - (turn - life) * number(line + 2.0, count);
        float breath = (count - shift) * turn / 7.5;
        float part = fract(breath);
        float force = mix(number(71.0, floor(breath)),
                          number(71.0, floor(breath) + 1.0),
                          part * part * (3.0 - 2.0 * part));
        if (float(i) < lines && time > 0.0 && time < life && number(line + 3.0, count) < 0.6 + 0.4 * force)
        {
            float speed = wind * (0.3 + 1.4 * force) * (1.0 + 0.5 * number(line + 4.0, count)) + flight;
            float span = 60.0 + 90.0 * number(line + 5.0, count);
            float middle = width * number(line + 6.0, count) - speed * (time - life * 0.5);
            float head = floor(middle - span * 0.5 + 0.5);
            float pieces = floor(span / 4.0);
            float piece = floor((d.x - head) / 4.0);
            float angle = 6.2832 / (110.0 + 150.0 * number(line + 7.0, count));
            float wave = 7.0 * number(line + 8.0, count) * sin((head + piece * 4.0 + flight * clock) * angle);
            float row = floor(height * number(line + 9.0, count) + wave + 0.5);
            if (piece >= 0.0 && piece < pieces && d.y == row)
            {
                float shown = sin(3.14159 * time / life) * sin(3.14159 * (piece + 0.5) / pieces);
                float air = 0.5 * (1.0 - 0.5 * number(line + 10.0, count));
                color = mix(color, vec3(0.8667, 1.0, 1.0), air * shown * strength);
            }
        }
    }
    gl_FragColor = vec4(clamp(color, 0.0, 1.0), 1.0);
}
