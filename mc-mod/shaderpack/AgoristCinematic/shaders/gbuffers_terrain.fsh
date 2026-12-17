
#version 330 compatibility

uniform sampler2D gtexture;
uniform float alphaTestRef;
uniform vec3 shadowLightPosition;

in vec2 texcoord;
in vec2 lmcoord;
in vec4 glcolor;
in vec3 viewNormal;

/* RENDERTARGETS: 0 */
layout(location = 0) out vec4 fragColor;

void main() {
    vec4 albedo = texture(gtexture, texcoord) * glcolor;
    if (albedo.a < alphaTestRef) discard;

    float blockLight = clamp(lmcoord.x, 0.0, 1.0);
    float skyLight = clamp(lmcoord.y, 0.0, 1.0);

    // Block light (torches, lanterns and other lit blocks) is the
    // dominant environmental light source.
    blockLight = pow(blockLight, 1.55);
    skyLight = pow(skyLight, 2.65);

    // Extremely low ambient fill: unlit spaces should be almost black.
    vec3 ambient = mix(
        vec3(0.0025, 0.0035, 0.006),
        vec3(0.012, 0.016, 0.023),
        skyLight
    );

    // Warm, saturated pools of light from placed light sources.
    vec3 warmLight = vec3(1.0, 0.39, 0.12) * blockLight * 1.75;

    // Keep directional daylight subdued so it never washes out the night.
    vec3 lightDirection = normalize(shadowLightPosition);
    float directional = max(dot(normalize(viewNormal), lightDirection), 0.0);
    vec3 daylight = vec3(0.025, 0.032, 0.048) * directional * skyLight;

    vec3 lighting = ambient + warmLight + daylight;
    lighting = min(lighting, vec3(1.15));

    fragColor = vec4(albedo.rgb * lighting, albedo.a);
}
