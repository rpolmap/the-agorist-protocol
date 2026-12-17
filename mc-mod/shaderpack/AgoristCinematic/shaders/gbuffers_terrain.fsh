
#version 330 compatibility

uniform sampler2D gtexture;
uniform float alphaTestRef;
uniform vec3 shadowLightPosition;

in vec2 texcoord;
in vec2 lmcoord;
in vec4 glcolor;
in vec3 viewNormal;

/* RENDERTARGETS: 0,2 */
layout(location = 0) out vec4 fragColor;
// Block-light level, read by composite.fsh so lit places show through the fog.
layout(location = 1) out vec4 lightMask;

void main() {
    vec4 albedo = texture(gtexture, texcoord) * glcolor;
    if (albedo.a < alphaTestRef) discard;

    float blockLight = clamp(lmcoord.x, 0.0, 1.0);
    float skyLight = clamp(lmcoord.y, 0.0, 1.0);

    // Torches, lanterns and other lit blocks. A gentle curve lets the pools reach further.
    float glow = pow(blockLight, 1.25);

    // Dim night fill: unlit ground is dark blue but still readable.
    vec3 ambient = mix(
        vec3(0.16, 0.19, 0.26),
        vec3(0.30, 0.35, 0.46),
        skyLight
    );

    vec3 warmLight = vec3(1.0, 0.62, 0.30) * glow * 1.25;

    vec3 lightDirection = normalize(shadowLightPosition);
    float directional = max(dot(normalize(viewNormal), lightDirection), 0.0);
    vec3 daylight = vec3(0.08, 0.10, 0.14) * directional * skyLight;

    vec3 lighting = min(ambient + warmLight + daylight, vec3(1.25));

    lightMask = vec4(glow, 0.0, 0.0, 1.0);
    fragColor = vec4(albedo.rgb * lighting, albedo.a);
}
