#version 330

uniform sampler2D InSampler;

layout(std140) uniform GradeConfig {
    vec4 Tone;   // contrast, saturation, warmth, vignette
};

in vec2 texCoord;
out vec4 fragColor;

void main() {
    vec3 c = texture(InSampler, texCoord).rgb;
    c = (c - 0.5) * Tone.x + 0.5;
    c = mix(vec3(dot(c, vec3(0.2126, 0.7152, 0.0722))), c, Tone.y);
    c += vec3(0.08, 0.02, -0.08) * Tone.z;
    vec2 d = texCoord - 0.5;
    c *= 1.0 - Tone.w * smoothstep(0.15, 0.5, dot(d, d));
    fragColor = vec4(clamp(c, 0.0, 1.0), 1.0);
}
