// Haze, an effect of the cinematics (cinematic.effect.HazeCpu is the same arithmetic on the CPU): a low fog lies on
// the floor of a hall seen from a point, in two sheets, one on the floor and one a little above it. Each pixel under
// the line of the vanishing point is a place of the floor, farther as it is nearer to that line; the fog is thick or
// thin by that place, so its clouds come to the view and pass under it as the view travels, as the floor does. The
// clouds drift aside with the time, lit by a light. The fog has one density for a block of 4 x 2 pixels, shown by the
// number of the pixels around that are lit (an ordered dither of 4 x 4), as the shades of the pictures of the
// original; it fills the dark, and fades over what the frame already lights. Past the pillars at the sides it falls into
// the dark, to nothing at the walls.
uniform sampler2D u_source;
uniform vec2 u_outputSize;
uniform float originX;
uniform float originY;
uniform float clock;
uniform float strength;
uniform float travel;
uniform float ground;
uniform float screen;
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

// Threshold of a place in the ordered dither of 2 x 2.
float bayer2(vec2 a)
{
    a = floor(a);
    return fract(a.x / 2.0 + a.y * a.y * 0.75);
}

// Density of the clouds at a place: the numbers of the four corners of its cell, blended smoothly.
float cloud(vec2 q)
{
    vec2 cell = floor(q);
    vec2 f = q - cell;
    f = f * f * (3.0 - 2.0 * f);
    float low = mix(hash(cell), hash(cell + vec2(1.0, 0.0)), f.x);
    float high = mix(hash(cell + vec2(0.0, 1.0)), hash(cell + vec2(1.0, 1.0)), f.x);
    return mix(low, high, f.y);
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
    vec2 pixel = floor(vec2(v_texCoord.x, 1.0 - v_texCoord.y) * u_outputSize);
    vec2 d = floor(pixel / vec2(4.0, 2.0)) * vec2(4.0, 2.0) + vec2(2.0, 1.0) - vec2(originX, originY);
    if (d.y > 0.0)
    {
        float haze = 0.0;
        for (int i = 0; i < 2; i++)
        {
            float sheet = float(i);
            float far = ground * (1.0 - sheet * 0.3) / d.y;
            float x = d.x * far / screen / 0.45 + sheet * 19.7 + clock * 0.09;
            float z = (far + travel) / 0.45 + sheet * 7.9 + sin(clock * 0.23 + sheet) * 0.25;
            haze += max(cloud(vec2(x, z)) - 0.42, 0.0);
        }
        haze *= clamp((d.y - 5.0) / 26.0, 0.0, 1.0) * fade(abs(d.x) * ground / d.y);
        float near = clamp(1.0 - length(d - vec2(lightX, lightY)) / lightReach, 0.0, 1.0);
        float dark = clamp(1.0 - max(color.r, max(color.g, color.b)) * 2.5, 0.0, 1.0);
        float light = strength * haze * 0.2 * (0.5 + 0.5 * near) * dark;
        float level = floor(light * 48.0 + bayer2(pixel * 0.5) * 0.25 + bayer2(pixel)) / 48.0;
        color += level * vec3(0.7, 0.6, 0.44);
    }
    gl_FragColor = vec4(clamp(color, 0.0, 1.0), 1.0);
}
