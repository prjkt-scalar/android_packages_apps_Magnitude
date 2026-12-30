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

import android.content.res.Resources;
import android.graphics.BitmapFactory;
import android.graphics.BitmapShader;
import android.graphics.Color;
import android.graphics.RuntimeShader;
import android.graphics.Shader;

import com.android.settings.R;

/**
 * AGSL for the release banners, drawn on a 656 x 464 grid.
 *
 * <p>Colors are stored squared, so that blending only costs a sqrt instead of a pow.
 */
final class ReleaseArtwork {

    private static final String HEAD = """
            uniform float2 size;
            uniform float2 tilt;
            uniform float sway;
            uniform float2 touch;
            uniform float clear;
            uniform float hold;
            uniform float ribs;
            uniform float night;
            uniform float reveal;

            half3 pick(half3 dark, half3 light) {
                return night > 0 ? dark : light;
            }

            half3 mixStep(half3 a, half3 b, half from, half to, half3 x) {
                return mix(a, b, saturate((x - from) / (to - from)));
            }

            half cleared(float2 p, float amount) {
                return half(smoothstep(0.0, 0.35, amount * 1.35 - distance(p, touch) / size.x));
            }

            // Thickness of a blade, seen from the side it turns away from
            half wall(half f, half turn) {
                half near = turn > 0 ? 1 - f : f;
                half width = 0.34 * abs(turn) + 0.001;
                return saturate((width - near) * half(size.x / ribs))
                        * (0.35 + 0.65 * near / width);
            }

            half4 blade(half3 c, float2 p, float across) {
                float grain = fract(52.9829189
                        * fract(dot(floor(p), float2(0.06711056, 0.00583715))));
                c = sqrt(saturate(c)) + half(grain - 0.5) * 0.03;
                float rib = floor(across);
                half open = half(saturate(reveal * 3 - min(rib / ribs, 1) * 2));
                return half4(c, 1) * half(step(across - rib, open) * step(0.001, open));
            }
            """;

    private static final String SUN = """
            float light(float2 q) {
                return distance(q, float2(328, -44)) / (463.6 + 72 * abs(tilt.x));
            }

            half3 artwork(half3 r, half tilt) {
                half cool = min(tilt, 0);
                half warm = max(tilt, 0);
                half3 c = mix(half3(0.790, 0.023, 0.002), half3(0.923, 0.041, 0.002),
                        saturate(r * 2));
                c = mixStep(c, half3(1.000, 0.126, 0.012), 0.5, 0.76, r);
                c = mix(c, tilt < 0 ? half3(0.590, 0.000, 0.060) : half3(1.000, 0.184, 0.000),
                        abs(tilt) * (0.95 - 0.35 * saturate(r)));
                c = mixStep(c, half3(1.0, 0.477 + 0.177 * tilt, 0.283 - 0.105 * warm),
                        0.76, 0.87, r);
                c = mixStep(c, half3(0.413 + 0.350 * cool, 0.565 - 0.283 * cool, 1.0),
                        0.87, 0.94, r);
                return mixStep(c, half3(0.035, 0.179 - 0.591 * cool, 1.0 + 0.277 * cool),
                        0.94, 1.0, r);
            }

            half3 ground(half glow) {
                return pick(half3(0.005, 0.018, 0.058) + glow * half3(0.005, 0.049, 0.280),
                        half3(0.590, 0.714, 1.0));
            }

            half4 main(float2 p) {
                float2 q = p / size * float2(656, 464);
                half lean = half(length(tilt));

                half glass = 1 - cleared(p, max(clear, hold));
                float u = p.x / size.x;
                float across = ribs * (u + 0.16 * tilt.x * u * (1 - u)) + tilt.x * 1.5;
                float rib = floor(across);
                half f = half(across - rib);
                half g = 2 * f - 1;
                half turn = half(clamp(tilt.x + sway * (rib + 0.5) / ribs, -1, 1));
                half bend = g * (0.45 + 0.55 * abs(g)) * (1 + 0.9 * abs(turn)) - turn * 1.6;
                // Fade the bend out next to a seam, or it gets jagged
                half seam = saturate(min(f, 1 - f) * half(size.x / ribs));
                float r = light(float2(q.x + bend * seam * glass * 656 / ribs + tilt.x * 150,
                        q.y + tilt.y * 70));

                half split = 0.016 * lean * glass;
                half side = half(mix(across, rib + 0.5, float(glass)) / ribs * 2 - 1);
                half hue = half(clamp(turn * (1 + 0.45 * side) + tilt.y * side * 1.1, -1, 1));
                half3 c = artwork(half3(half(r) + split, half(r), half(r) - split), hue);

                half glow = 1 / (1 + 7 * half(max(r - 1, 0)));
                c = mix(c, ground(glow * glow), half(smoothstep(0.998, 1.002, r)));

                half sheen = side - 0.3 + (turn + 0.6 * half(tilt.y)) * 1.7;
                half shine = saturate(1 - sheen * sheen * 11);
                half back = 1 - f;
                c += shine * shine * saturate(lean) * glass
                        * (0.07 + 0.42 * back * back * back) * half3(1.0, 0.72, 0.5);

                half lit = saturate(1 - f * 10);
                half shade = saturate(1 - back * 5.5);
                c *= 1 + glass * (0.09 * lit * lit * (3 - 2 * lit)
                        - 0.16 * shade * shade * (3 - 2 * shade));
                c *= 1 - 0.62 * glass * wall(f, turn);
                return blade(c, p, across);
            }
            """;

    private static final String ICE = """
            half4 main(float2 p) {
                float2 q = p / size * float2(656, 464);
                half clean = cleared(p, clear);

                float across = ribs * p.x / size.x + tilt.x * 1.5;
                float rib = floor(across);
                half f = half(across - rib);
                half g = (2 * f - 1) * (1 - clean);
                half turn = half(clamp(tilt.x + sway * (rib + 0.5) / ribs, -1, 1));
                half seam = saturate(min(f, 1 - f) * half(size.x / ribs));
                // Keep the arc off the wordmark
                float2 slide = float2(turn * 150, tilt.y * 90);
                q += float2(g * seam * 11, g * g * 10) + min(slide, slide * 0.25);

                float v = (distance(q, float2(-20, 764)) - 848) / 224;
                float x = q.x - 328;
                float slope = 0.0042 * x;
                float graph = (36 + 0.0021 * x * x - q.y) / (190 * sqrt(1 + slope * slope));
                half3 e = half3(half(mix(v, graph, hold)) * (1 - 0.55 * clean));
                half cool = saturate(-turn);
                half warm = saturate(turn);

                half3 c;
                if (night > 0) {
                    half3 room = half3(0.005, 0.016, 0.028);
                    half3 glow = half3(0.119, 0.634, 0.731) + cool * half3(0.10, -0.38, 0.25)
                            + warm * half3(0.02, 0.14, -0.42);
                    c = mixStep(room, glow * half3(0.03, 0.11, 0.16), -0.70, -0.24, e);
                    c = mixStep(c, glow, -0.24, -0.05, e);
                    c = mixStep(c, half3(1), -0.05, 0.05, e);
                    c = mixStep(c, half3(0.878, 0.908, 0.871), 0.05, 0.18, e);
                    c = mixStep(c, mix(glow, half3(1), 0.25), 0.18, 0.52, e);
                    c = mixStep(c, glow * 0.45, 0.52, 1.2, e);
                    c = mix(c, room, saturate((e.x - 0.10) / 0.45) * half(hold));
                } else {
                    half3 pale = half3(0.498, 0.886, 0.857) + cool * half3(0.06, -0.20, 0.13)
                            + warm * half3(0.10, 0.08, -0.30);
                    half3 sky = half3(0.148, 0.634, 0.704) + cool * half3(0.12, -0.28, 0.25)
                            + warm * half3(0.05, 0.12, -0.38);
                    c = mixStep(pale, sky, -1.86, -0.71, e);
                    c = mixStep(c, pale, -0.26, -0.06, e);
                    c = mixStep(c, half3(1), -0.06, 0.03, e);
                    c = mixStep(c, sky * 0.7, 0.10, 0.24, e);
                    c = mixStep(c, half3(0.002, 0.130, 0.236), 0.24, 0.44, e);
                    c = mixStep(c, half3(0.001, 0.025, 0.052), 0.44, 0.74, e);
                }
                half shade = saturate((g - 0.72) * 3.6);
                c *= 1 - 0.30 * shade * shade - 0.05 * (g + 1);
                c *= 1 - 0.55 * (1 - clean) * wall(f, turn);
                return blade(c, p, across);
            }
            """;

    // The Starry Night by Vincent van Gogh, public domain. The cypress is a layer of its own.
    private static final String STARRY_NIGHT = """
            uniform shader painting;
            uniform shader cypress;

            float2 spin(float2 q, float2 center, float radius, float angle) {
                float2 d = q - center;
                angle *= exp(-dot(d, d) / (radius * radius));
                float s = sin(angle);
                float c = cos(angle);
                return center + float2(c * d.x - s * d.y, s * d.x + c * d.y);
            }

            half4 main(float2 p) {
                float zoom = 940 / size.x;
                float2 q = (p - size * 0.5) * zoom + float2(600, 442);
                float2 look = tilt * float2(79, 50);

                // The ground moves less than the sky
                float2 sky = q + look * (0.5 * smoothstep(517.0, 917.0, q.y) - 0.35);
                float turn = tilt.x + sway;
                sky = spin(sky, float2(604, 326), 158, turn * 0.75);
                sky = spin(sky, float2(830, 448), 79, -turn);
                float press = max(clear, hold);
                sky = spin(sky, (touch - size * 0.5) * zoom + float2(600, 442),
                        50 + 217 * press, press * 2.2);

                half3 c = painting.eval(sky).rgb;
                half relief = dot(c - painting.eval(sky + tilt * 2).rgb, half3(0.33));
                c *= 1 + clamp(1.5 * relief, -0.35, 0.35);

                float2 at = q + look * 0.75 - float2(125, 26);
                c *= 1 - 0.6 * saturate(2 * half(length(tilt))) * cypress.eval(at + look * 0.35).a;
                half4 front = cypress.eval(at);
                c = c * (1 - front.a) + front.rgb;

                // Only the bright strokes behind the text turn blue
                float2 name = (p / size - float2(0.5, 0.54)) * float2(2.3, 4.2);
                float around = dot(name, name);
                half bright = saturate(dot(c, half3(0.45, 0.45, 0.1)) * 1.6 - 0.25);
                c *= mix(half3(1), half3(0.22, 0.42, 0.85), bright * half(exp(-around * around)));
                return blade(c * c, p, ribs * p.x / size.x);
            }
            """;

    private static final int DARK_INK = 0xFF0B0E0C;

    private static final int ICE_BANNER = 1;
    private static final int STARRY_NIGHT_BANNER = 2;
    static final int COUNT = 3;

    private ReleaseArtwork() {
    }

    static RuntimeShader createShader(Resources res, int banner) {
        final RuntimeShader shader = new RuntimeShader(HEAD + switch (banner) {
            case ICE_BANNER -> ICE;
            case STARRY_NIGHT_BANNER -> STARRY_NIGHT;
            default -> SUN;
        });
        if (banner == STARRY_NIGHT_BANNER) {
            shader.setInputShader("painting", createInput(res,
                    R.drawable.magnitude_starry_night, Shader.TileMode.MIRROR));
            shader.setInputShader("cypress", createInput(res,
                    R.drawable.magnitude_starry_night_cypress, Shader.TileMode.DECAL));
        }
        return shader;
    }

    private static BitmapShader createInput(Resources res, int id, Shader.TileMode mode) {
        final BitmapShader input =
                new BitmapShader(BitmapFactory.decodeResource(res, id), mode, mode);
        input.setFilterMode(BitmapShader.FILTER_MODE_LINEAR);
        return input;
    }

    static int getInk(int banner, boolean night) {
        return night || banner != ICE_BANNER ? Color.WHITE : DARK_INK;
    }
}
