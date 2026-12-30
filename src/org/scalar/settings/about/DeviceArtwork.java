/*
 * Copyright (C) 2026 Project Scalar
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package org.scalar.settings.about;

/** The picture behind the panes of {@link DevicePanesView}. Colors are squared until the end. */
final class DeviceArtwork {

    static final String SHADER = """
            uniform float2 size;
            uniform float split;
            uniform float2 tilt;
            uniform float sway;
            uniform float ribs;
            uniform float night;

            half3 mixStep(half3 a, half3 b, half from, half to, half x) {
                return mix(a, b, saturate((x - from) / (to - from)));
            }

            // Distance to the rim in dp, positive inside
            float depth(float2 q) {
                q -= float2(358, 262);
                return length(q) * (1 / length(q / float2(462, 308)) - 1);
            }

            half3 inside(half d, half turn) {
                half r = saturate(1 - d / 165);
                half cool = max(-turn, 0);
                half warm = max(turn, 0);
                half3 deep = half3(0.0006, 0.048, 0.302);
                half3 blue = half3(0.0010, 0.080, 0.424);
                half3 sky = half3(0.0015, 0.166, 0.579);
                deep = mix(deep, half3(0.022, 0.012, 0.360), cool * 0.9);
                blue = mix(blue, half3(0.045, 0.032, 0.560), cool * 0.9);
                sky = mix(sky, half3(0.095, 0.130, 0.880), cool * 0.9);
                deep = mix(deep, half3(0.001, 0.130, 0.210), warm * 0.9);
                blue = mix(blue, half3(0.001, 0.200, 0.300), warm * 0.9);
                sky = mix(sky, half3(0.004, 0.360, 0.420), warm * 0.9);
                half3 c = mixStep(deep, blue, 0.0, 0.45, r);
                c = mixStep(c, sky, 0.45, 0.78, r);
                c = mixStep(c, mix(half3(0.148, 0.659, 0.771), half3(0.360, 0.520, 1.0), cool),
                        0.78, 0.89, r);
                c = mixStep(c, half3(0.744, 0.953, 0.677), 0.89, 0.955, r);
                c = mixStep(c, half3(0.034, 0.685, 0.370), 0.955, 1.0, r);
                half3 far = mix(half3(0.001, 0.220, 0.327), deep, abs(turn) * 0.6);
                return mix(c, far, 0.85 * smoothstep(120, 400, d));
            }

            half3 outside(half d) {
                return night > 0
                        ? half3(0.001, 0.016, 0.034) + half3(0.001, 0.105, 0.162) * exp(d / 42)
                        : half3(0.945, 0.976, 0.992);
            }

            half4 main(float2 p) {
                float2 q = float2(p.x / size.x * 328, (p.y - split) / (size.y - split) * 200);

                float u = p.x / size.x;
                float across = ribs * (u + 0.16 * tilt.x * u * (1 - u)) + tilt.x * 1.5;
                float rib = floor(across);
                half f = half(across - rib);
                half g = 2 * f - 1;
                half turn = half(clamp(tilt.x + sway * (rib + 0.5) / ribs, -1, 1));
                half bend = 1.5 * g * (0.45 + 0.55 * abs(g)) - 0.5 * g - turn * 1.6;
                // Fade the bend out next to a seam, or it gets jagged
                half seam = saturate(min(f, 1 - f) * half(size.x / ribs));
                q.x += bend * seam * 328 / ribs + tilt.x * 28;
                q.y += tilt.y * 14;

                half d = half(depth(q));
                half3 c = mix(outside(min(d, 0)), inside(max(d, 0), turn), saturate(d * 2 + 0.5));

                half back = 1 - f;
                half sheen = half(u) * 2 - 1.3 + (turn + 0.6 * half(tilt.y)) * 1.7;
                half shine = saturate(1 - sheen * sheen * 11);
                c += shine * shine * saturate(half(length(tilt)))
                        * (0.15 + 0.85 * back * back * back) * (c + half3(0.005, 0.02, 0.03));

                half lit = saturate(1 - f * 10);
                half shade = saturate(1 - back * 5.5);
                c *= 1 + 0.12 * lit * lit * (3 - 2 * lit) - 0.20 * shade * shade * (3 - 2 * shade);

                float grain = fract(52.9829189
                        * fract(dot(floor(p), float2(0.06711056, 0.00583715))));
                return half4(sqrt(saturate(c)) + half(grain - 0.5) * 0.03, 1);
            }
            """;

    private DeviceArtwork() {
    }
}
