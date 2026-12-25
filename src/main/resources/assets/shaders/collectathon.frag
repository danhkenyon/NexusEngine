#version 330 core
in vec3 vColor;
uniform vec4 uTint;
out vec4 FragColor;
void main() {
    FragColor = vec4(vColor * uTint.rgb, uTint.a);
}
