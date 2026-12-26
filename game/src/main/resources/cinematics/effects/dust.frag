// Dust, an effect of the cinematics (cinematic.effect.DustCpu is the same arithmetic on the CPU): motes of one or
// two pixels float just over the floor of a hall seen from a point, in a few sheets across the view at different
// distances. Each sheet comes nearer as the view travels, its motes spreading from the vanishing point and sinking
// out of the view as the floor does, then starts again far away; the motes drift and twinkle, lit by a light. Past the
// pillars at the sides they fall into the dark, to none at the walls.
uniform sampler2D u_source;
uniform vec2 u_outputSize;
uniform float originX;
uniform float originY;
uniform float clock;
uniform float strength;
uniform float travel;
uniform float ground;
uniform float lightX;
uniform float lightY;
uniform float lightReach;
uniform float side;
uniform float wall;
varying vec2 v_texCoord;

// Number of a place, from 0 to 1, without a sine: the same on every renderer, and on the CPU (Shading.hash).
float hash(vec2 p)
{
    float a = fract(p.x * 0.1031);
    float b = fract(p.y * 0.1031);
    float s = a * (b + 33.33) + b * (a + 33.33) + a * (a + 33.33);
    return fract((a + s + b + s) * (a + s));
}

// Share of a light left at a place of the floor from the middle of the hall: it ends smoothly from the pillars to the
// walls.
float fade(float away)
{
    float left = clamp((wall - away) / max(wall - side, 1.0), 0.0, 1.0);
    return left * left * (3.0 - 2.0 * left);
}

void main()
{
    vec3 color = texture2D(u_source, v_texCoord).rgb;
    vec2 d = vec2(v_texCoord.x, 1.0 - v_texCoord.y) * u_outputSize - vec2(originX, originY);
    float sum = 0.0;
    for (int i = 0; i < 6; i++)
    {
        float sheet = float(i);
        float come = fract((travel + sheet * 5.4 / 6.0) / 5.4);
        float far = 7.0 - come * 5.4;
        float shift = sheet * 7.3 + sin(clock * 0.31 + sheet * 1.7) * 0.15;
        vec2 q = d * far / 30.0 + vec2(shift, 0.0);
        vec2 cell = floor(q);
        float first = hash(vec2(cell.x + sheet * 31.0, cell.y));
        float second = hash(vec2(cell.x + 57.0, cell.y + sheet * 13.0));
        float third = hash(vec2(cell.x + 11.0 + sheet * 5.0, cell.y + 91.0));
        vec2 off = (q - cell - (0.2 + 0.6 * vec2(first, second))) * 30.0 / far;
        float height = ground - (cell.y + 0.2 + 0.6 * second) * 30.0;
        if (third >= 0.62 && height >= 0.0 && height <= 80.0 && max(abs(off.x), abs(off.y)) <= 0.5 + come * 0.75)
        {
            float way = min(come * 5.0, 1.0) * min((1.0 - come) * 4.0, 1.0);
            sum += way * (0.6 + 0.4 * sin(clock * (1.5 + first * 2.0) + second * 6.2832));
        }
    }
    float near = clamp(1.0 - length(d - vec2(lightX, lightY)) / lightReach, 0.0, 1.0);
    sum *= fade(abs(d.x) * ground / max(d.y, 1.0));
    color += strength * sum * (0.5 + 0.5 * near) * vec3(0.21, 0.18, 0.12);
    gl_FragColor = vec4(clamp(color, 0.0, 1.0), 1.0);
}
