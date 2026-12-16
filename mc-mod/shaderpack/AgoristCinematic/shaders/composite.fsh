#version 330 compatibility

uniform sampler2D colortex0;
uniform float viewWidth;
uniform float viewHeight;

in vec2 texcoord;

layout(location = 0) out vec4 fragColor;

float luminance(vec3 color) {
    return dot(color, vec3(0.2126, 0.7152, 0.0722));
}

void main() {
    vec4 scene = texture(colortex0, texcoord);
    vec3 color = scene.rgb;

    // Cinematic contrast.
    color = (color - 0.5) * 1.12 + 0.5;

    // Cool shadows.
    float shadows = 1.0 - smoothstep(
        0.04,
        0.55,
        luminance(color)
    );

    color *= mix(
        vec3(1.0),
        vec3(0.83, 0.91, 1.08),
        shadows * 0.35
    );

    // Subtle warm highlights.
    float highlights = smoothstep(
        0.48,
        0.95,
        luminance(color)
    );

    color += vec3(0.035, 0.016, 0.004) * highlights;

    // Aspect-correct vignette.
    vec2 centered = texcoord - 0.5;
    centered.x *= viewWidth / max(viewHeight, 1.0);

    float vignette = 1.0 - 0.20 * smoothstep(
        0.20,
        0.85,
        length(centered)
    );

    color *= vignette;

    fragColor = vec4(max(color, vec3(0.0)), scene.a);
}
