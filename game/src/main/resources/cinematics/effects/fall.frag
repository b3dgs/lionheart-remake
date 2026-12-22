// Fall, an effect of the cinematics (cinematic.effect.FallCpu is the same arithmetic on the CPU): the dust of a door
// shut for long, shaken off as it opens. Motes of one or two pixels leave the lintel over the door and the seam
// between its halves, each after its own delay, fall faster and faster while they sway, and fade. The place of the
// effect is the middle of the lintel.
uniform sampler2D u_source;
uniform vec2 u_outputSize;
uniform float originX;
uniform float originY;
uniform float clock;
uniform float strength;
uniform float age;
uniform float width;
uniform float height;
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
    for (int i = 0; i < 72; i++)
    {
        float mote = float(i);
        float first = hash(vec2(mote, 1.0));
        float second = hash(vec2(mote, 2.0));
        float fourth = hash(vec2(mote, 4.0));
        float time = age - hash(vec2(mote, 3.0)) * 0.6;
        float lintel = fourth <= 0.6 ? 1.0 : 0.0;
        if (time > 0.0)
        {
            float x = (first - 0.5) * mix(6.0, 2.0 * width, lintel) + sin(time * 3.0 + first * 6.2832) * 3.0 * time;
            float y = (1.0 - lintel) * second * height * 0.8 + time * (8.0 + 26.0 * second) + 30.0 * time * time;
            float size = 0.5 + (second >= 0.7 ? 0.5 : 0.0);
            if (max(abs(d.x - x), abs(d.y - y)) <= size)
            {
                sum += min(time * 8.0, 1.0) * clamp(1.0 - time / (1.0 + 0.9 * fourth), 0.0, 1.0);
            }
        }
    }
    color += min(sum, 1.0) * strength * vec3(0.3, 0.27, 0.2);
    gl_FragColor = vec4(clamp(color, 0.0, 1.0), 1.0);
}
