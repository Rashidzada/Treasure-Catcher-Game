package com.rashidzada.treasurecatcher;

import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;

import java.util.List;

/**
 * Renders the animated living meadow, dynamic day/sunset/night/aurora sky,
 * expressive customizable boy character, treasures, power-ups, bombs, and particles.
 */
public final class WorldRenderer {

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint strokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();
    private final RectF rectF = new RectF();

    // Sky theme palettes: [top, mid, horizon, farHill, nearHill, grassTop, grassBot]
    private static final int[][] THEMES = {
            // 0: Sunny Meadow
            {0xFF0284C7, 0xFF38BDF8, 0xFFBAE6FD, 0xFF2DD4BF, 0xFF34D399, 0xFF4ADE80, 0xFF15803D},
            // 1: Golden Sunset
            {0xFF312E81, 0xFFF97316, 0xFFFDE68A, 0xFF7C3AED, 0xFF10B981, 0xFF22C55E, 0xFF14532D},
            // 2: Starry Treasure Night
            {0xFF090D1F, 0xFF1E1B4B, 0xFF3730A3, 0xFF1E293B, 0xFF0F766E, 0xFF15803D, 0xFF052E16},
            // 3: Magic Aurora Dawn
            {0xFF0F172A, 0xFF0D9488, 0xFF818CF8, 0xFF1E3A5F, 0xFF059669, 0xFF34D399, 0xFF064E3B}
    };

    private static final int[] BASKET_GEM_COLORS = {
            0xFF38BDF8, 0xFFFACC15, 0xFFF43F5E, 0xFFA855F7, 0xFF10B981, 0xFFFB923C
    };

    public WorldRenderer() {
        strokePaint.setStyle(Paint.Style.STROKE);
        strokePaint.setStrokeCap(Paint.Cap.ROUND);
        strokePaint.setStrokeJoin(Paint.Join.ROUND);
    }

    public void drawWorld(Canvas c, float w, float h, float time, float themePos,
                          List<GameModels.Cloud> clouds,
                          List<GameModels.Bird> birds,
                          List<GameModels.Star> stars,
                          List<GameModels.Firefly> fireflies,
                          List<GameModels.GrassBlade> grassBlades,
                          boolean feverActive,
                          boolean slowMoActive) {
        int themeCount = THEMES.length;
        float wrapped = ((themePos % themeCount) + themeCount) % themeCount;
        int idxA = (int) Math.floor(wrapped);
        int idxB = (idxA + 1) % themeCount;
        float frac = wrapped - idxA;

        int skyTop = GameModels.lerpColor(THEMES[idxA][0], THEMES[idxB][0], frac);
        int skyMid = GameModels.lerpColor(THEMES[idxA][1], THEMES[idxB][1], frac);
        int skyBot = GameModels.lerpColor(THEMES[idxA][2], THEMES[idxB][2], frac);
        int farHill = GameModels.lerpColor(THEMES[idxA][3], THEMES[idxB][3], frac);
        int nearHill = GameModels.lerpColor(THEMES[idxA][4], THEMES[idxB][4], frac);
        int grassTop = GameModels.lerpColor(THEMES[idxA][5], THEMES[idxB][5], frac);
        int grassBot = GameModels.lerpColor(THEMES[idxA][6], THEMES[idxB][6], frac);

        float groundY = h * 0.80f;

        // 1. Sky Gradient
        paint.setStyle(Paint.Style.FILL);
        paint.setShader(new LinearGradient(0, 0, 0, groundY,
                new int[]{skyTop, skyMid, skyBot},
                new float[]{0f, 0.56f, 1f},
                Shader.TileMode.CLAMP));
        c.drawRect(0, 0, w, groundY + 4, paint);
        paint.setShader(null);

        // Compute night/aurora visibility
        float nightAlpha = computeThemeWeight(wrapped, 2f) + computeThemeWeight(wrapped, 3f) * 0.85f;
        float auroraAlpha = computeThemeWeight(wrapped, 3f);
        float daySunAlpha = computeThemeWeight(wrapped, 0f) + computeThemeWeight(wrapped, 1f);

        // 2. Twinkling Stars (at Night & Aurora)
        if (nightAlpha > 0.02f) {
            for (int i = 0; i < stars.size(); i++) {
                GameModels.Star s = stars.get(i);
                float twinkle = 0.45f + 0.55f * (float) Math.sin(time * 2.6f + s.twinklePhase);
                int alpha = Math.round(255 * Math.min(1f, nightAlpha) * twinkle);
                paint.setColor(Color.argb(alpha, 255, 252, 230));
                c.drawCircle(s.xNorm * w, s.yNorm * groundY * 0.72f, s.size * (w / 400f), paint);
            }
        }

        // 3. Aurora Ribbons (Theme 3)
        if (auroraAlpha > 0.02f) {
            drawAurora(c, w, groundY, time, auroraAlpha);
        }

        // 4. Sun or Crescent Moon
        if (daySunAlpha > 0.02f) {
            float sunsetWeight = computeThemeWeight(wrapped, 1f);
            float sunX = w * 0.80f;
            float sunY = h * (0.14f + sunsetWeight * 0.14f);
            float sunR = w * 0.085f;
            drawSun(c, sunX, sunY, sunR, time, daySunAlpha, sunsetWeight);
        }
        if (nightAlpha > 0.05f) {
            drawMoon(c, w * 0.82f, h * 0.15f, w * 0.068f, Math.min(1f, nightAlpha));
        }

        // 5. Fluffy Clouds
        int cloudTint = GameModels.lerpColor(0xE6FFFFFF, 0xCCFED7AA, computeThemeWeight(wrapped, 1f));
        cloudTint = GameModels.lerpColor(cloudTint, 0x6694A3B8, Math.min(1f, nightAlpha));
        paint.setColor(cloudTint);
        for (int i = 0; i < clouds.size(); i++) {
            GameModels.Cloud cl = clouds.get(i);
            drawCloud(c, cl.x, cl.y, cl.scale * (w / 420f));
        }

        // 6. Flying Birds (Day / Sunset)
        if (daySunAlpha > 0.15f) {
            strokePaint.setColor(Color.argb(Math.round(160 * daySunAlpha), 30, 41, 59));
            strokePaint.setStrokeWidth(Math.max(2f, w * 0.0055f));
            for (int i = 0; i < birds.size(); i++) {
                GameModels.Bird b = birds.get(i);
                float flap = (float) Math.sin(b.wingPhase) * 7f * b.scale;
                float span = 12f * b.scale * (w / 420f);
                path.reset();
                path.moveTo(b.x - span, b.y + flap);
                path.quadTo(b.x - span * 0.4f, b.y - span * 0.45f, b.x, b.y);
                path.quadTo(b.x + span * 0.4f, b.y - span * 0.45f, b.x + span, b.y + flap);
                c.drawPath(path, strokePaint);
            }
        }

        // 7. Far Rolling Mountains
        paint.setColor(farHill);
        path.reset();
        path.moveTo(0, groundY);
        path.cubicTo(w * 0.18f, groundY - h * 0.14f, w * 0.36f, groundY - h * 0.12f, w * 0.54f, groundY - h * 0.03f);
        path.cubicTo(w * 0.72f, groundY - h * 0.15f, w * 0.88f, groundY - h * 0.10f, w, groundY - h * 0.02f);
        path.lineTo(w, h);
        path.lineTo(0, h);
        path.close();
        c.drawPath(path, paint);

        // 8. Near Lush Hills
        paint.setColor(nearHill);
        path.reset();
        path.moveTo(0, groundY + h * 0.01f);
        path.quadTo(w * 0.28f, groundY - h * 0.075f, w * 0.58f, groundY + h * 0.005f);
        path.quadTo(w * 0.82f, groundY - h * 0.06f, w, groundY + h * 0.01f);
        path.lineTo(w, h);
        path.lineTo(0, h);
        path.close();
        c.drawPath(path, paint);

        // 9. Foreground Meadow Field
        paint.setShader(new LinearGradient(0, groundY, 0, h, grassTop, grassBot, Shader.TileMode.CLAMP));
        c.drawRect(0, groundY, w, h, paint);
        paint.setShader(null);

        // Soft sunlit ridge stripe
        paint.setColor(0x28FFFFFF);
        c.drawRect(0, groundY, w, groundY + h * 0.007f, paint);

        // 10. Swaying Grass Blades & Meadow Flowers
        float bladeScale = w / 420f;
        strokePaint.setStrokeWidth(Math.max(2f, 2.6f * bladeScale));
        for (int i = 0; i < grassBlades.size(); i++) {
            GameModels.GrassBlade gb = grassBlades.get(i);
            float gx = gb.xNorm * w;
            float gy = groundY + (i % 3) * (h * 0.012f);
            float sway = (float) Math.sin(time * 2.4f + gb.phase) * 5.5f * bladeScale;
            float bh = gb.height * bladeScale;
            strokePaint.setColor(i % 2 == 0 ? grassTop : nearHill);
            path.reset();
            path.moveTo(gx, gy);
            path.quadTo(gx + sway * 0.5f, gy - bh * 0.6f, gx + sway, gy - bh);
            c.drawPath(path, strokePaint);
            if (gb.hasFlower) {
                paint.setColor(gb.flowerColor);
                c.drawCircle(gx + sway, gy - bh, 3.6f * bladeScale, paint);
                paint.setColor(0xFFFEF08A);
                c.drawCircle(gx + sway, gy - bh, 1.5f * bladeScale, paint);
            }
        }

        // 11. Fireflies (Night / Aurora)
        if (nightAlpha > 0.12f) {
            for (int i = 0; i < fireflies.size(); i++) {
                GameModels.Firefly f = fireflies.get(i);
                float pulse = 0.4f + 0.6f * (float) Math.sin(time * 4f + f.phase);
                int a = Math.round(210 * Math.min(1f, nightAlpha) * pulse);
                paint.setColor(Color.argb(a / 3, 253, 224, 71));
                c.drawCircle(f.x, f.y, 11f * bladeScale, paint);
                paint.setColor(Color.argb(a, 254, 249, 195));
                c.drawCircle(f.x, f.y, 3.2f * bladeScale, paint);
            }
        }

        // 12. Subtle Slow-Mo Cool Tint or Fever Golden Edge Glow
        if (slowMoActive) {
            paint.setColor(0x228B5CF6);
            c.drawRect(0, 0, w, h, paint);
        }
        if (feverActive) {
            float pulse = 0.5f + 0.5f * (float) Math.sin(time * 8f);
            strokePaint.setColor(Color.argb(Math.round(90 + 80 * pulse), 250, 204, 21));
            strokePaint.setStrokeWidth(w * 0.025f);
            c.drawRect(0, 0, w, h, strokePaint);
        }
    }

    private float computeThemeWeight(float wrappedPos, float target) {
        float d = Math.abs(wrappedPos - target);
        if (d > THEMES.length * 0.5f) d = THEMES.length - d;
        return Math.max(0f, 1f - d);
    }

    private void drawSun(Canvas c, float cx, float cy, float r, float time, float alpha, float sunset) {
        c.save();
        c.translate(cx, cy);
        int coreColor = GameModels.lerpColor(0xFFFDE047, 0xFFFB923C, sunset);
        int glowColor = GameModels.lerpColor(0x88FEF08A, 0x88F97316, sunset);

        // Rotating soft sunbeams
        c.save();
        c.rotate(time * 10f);
        paint.setColor(Color.argb(Math.round(52 * alpha), 254, 240, 138));
        for (int i = 0; i < 8; i++) {
            c.rotate(45f);
            path.reset();
            path.moveTo(-r * 0.16f, -r * 1.15f);
            path.lineTo(0, -r * 2.15f);
            path.lineTo(r * 0.16f, -r * 1.15f);
            path.close();
            c.drawPath(path, paint);
        }
        c.restore();

        // Radial Glow
        paint.setShader(new RadialGradient(0, 0, r * 2.5f,
                new int[]{
                        Color.argb(Math.round(230 * alpha), Color.red(glowColor), Color.green(glowColor), Color.blue(glowColor)),
                        Color.argb(0, 253, 224, 71)
                },
                new float[]{0.2f, 1f}, Shader.TileMode.CLAMP));
        c.drawCircle(0, 0, r * 2.5f, paint);
        paint.setShader(null);

        // Core disc
        paint.setColor(Color.argb(Math.round(255 * alpha), Color.red(coreColor), Color.green(coreColor), Color.blue(coreColor)));
        c.drawCircle(0, 0, r, paint);
        c.restore();
    }

    private void drawMoon(Canvas c, float cx, float cy, float r, float alpha) {
        c.save();
        c.translate(cx, cy);
        paint.setShader(new RadialGradient(0, 0, r * 2.4f,
                Color.argb(Math.round(110 * alpha), 224, 242, 254),
                0x00E0F2FE, Shader.TileMode.CLAMP));
        c.drawCircle(0, 0, r * 2.4f, paint);
        paint.setShader(null);

        paint.setColor(Color.argb(Math.round(245 * alpha), 254, 249, 195));
        c.drawCircle(0, 0, r, paint);
        paint.setColor(Color.argb(Math.round(245 * alpha), 15, 23, 42));
        c.drawCircle(r * 0.42f, -r * 0.18f, r * 0.86f, paint);
        c.restore();
    }

    private void drawAurora(Canvas c, float w, float groundY, float time, float alpha) {
        paint.setStyle(Paint.Style.FILL);
        for (int band = 0; band < 2; band++) {
            float baseY = groundY * (0.20f + band * 0.13f);
            path.reset();
            path.moveTo(0, baseY);
            for (int x = 0; x <= 10; x++) {
                float px = w * (x / 10f);
                float py = baseY + (float) Math.sin(time * 0.9f + x * 0.7f + band * 2f) * (groundY * 0.06f);
                path.lineTo(px, py);
            }
            path.lineTo(w, baseY + groundY * 0.16f);
            path.lineTo(0, baseY + groundY * 0.16f);
            path.close();
            int cTop = band == 0 ? Color.argb(Math.round(70 * alpha), 52, 211, 153)
                    : Color.argb(Math.round(60 * alpha), 168, 85, 247);
            paint.setShader(new LinearGradient(0, baseY - 20, 0, baseY + groundY * 0.16f,
                    cTop, 0x00000000, Shader.TileMode.CLAMP));
            c.drawPath(path, paint);
            paint.setShader(null);
        }
    }

    private void drawCloud(Canvas c, float x, float y, float s) {
        c.drawCircle(x, y, 22f * s, paint);
        c.drawCircle(x + 22f * s, y - 9f * s, 27f * s, paint);
        c.drawCircle(x + 48f * s, y - 2f * s, 21f * s, paint);
        rectF.set(x - 16f * s, y - 2f * s, x + 64f * s, y + 21f * s);
        c.drawRoundRect(rectF, 12f * s, 12f * s, paint);
    }

    // =========================================================================
    // ANIMATED BOY CHARACTER
    // =========================================================================

    public void drawBoy(Canvas c, GameModels.PlayerState p, GameModels.Outfit outfit,
                        float unitScale, float basketScale, float time, boolean waveHello) {
        float bounceY = p.catchAnim > 0f ? -(float) Math.sin(p.catchAnim * Math.PI) * 18f * unitScale : 0f;
        float legSwing = p.isMoving ? (float) Math.sin(p.walkCycle) * 12f : 0f;
        float squashX = p.catchAnim > 0f ? 1f + (float) Math.sin(p.catchAnim * Math.PI) * 0.10f : 1f;
        float squashY = p.catchAnim > 0f ? 1f - (float) Math.sin(p.catchAnim * Math.PI) * 0.06f : 1f;
        float leanDeg = Math.max(-10f, Math.min(10f, p.vx / 130f));

        c.save();
        c.translate(p.x, p.y + bounceY);

        // Ground contact shadow (shrinks slightly as boy hops)
        float shadowFactor = Math.max(0.7f, 1f + bounceY / (65f * unitScale));
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(0x3E000000);
        rectF.set(-38f * unitScale * shadowFactor, 40f * unitScale - bounceY,
                38f * unitScale * shadowFactor, 54f * unitScale - bounceY);
        c.drawOval(rectF, paint);

        // Magnet field aura
        if (p.magnetTimer > 0f) {
            float pulse = (time * 2.5f) % 1f;
            strokePaint.setColor(Color.argb(Math.round(180 * (1f - pulse)), 236, 72, 153));
            strokePaint.setStrokeWidth(3.5f * unitScale);
            c.drawCircle(0, -10f * unitScale, (45f + pulse * 48f) * unitScale, strokePaint);
        }

        // Fever golden aura
        if (p.feverGlow > 0.05f) {
            paint.setShader(new RadialGradient(0, -8f * unitScale, 68f * unitScale,
                    Color.argb(Math.round(130 * p.feverGlow), 250, 204, 21),
                    0x00FACC15, Shader.TileMode.CLAMP));
            c.drawCircle(0, -8f * unitScale, 68f * unitScale, paint);
            paint.setShader(null);
        }

        // Hurt blink transparency
        if (p.hurtAnim > 0f && ((int) (p.hurtAnim * 18f)) % 2 == 0) {
            paint.setAlpha(150);
        }

        c.rotate(leanDeg);
        c.scale(unitScale * squashX * p.facing, unitScale * squashY);

        // Flowing Cape (for Royal Prince & Golden Legend)
        if (outfit.hasCape) {
            float flutter = (float) Math.sin(time * 9f) * 5f + (p.isMoving ? 10f : 2f);
            paint.setColor(outfit.id == 4 ? 0xFFFDE047 : 0xFFDC2626);
            path.reset();
            path.moveTo(-14, -10);
            path.lineTo(-28 - flutter, 26);
            path.lineTo(-4, 24);
            path.close();
            c.drawPath(path, paint);
        }

        // Legs
        strokePaint.setColor(outfit.pantsColor);
        strokePaint.setStrokeWidth(10.5f);
        c.drawLine(-8, 17, -10 - legSwing, 38, strokePaint);
        c.drawLine(8, 17, 10 + legSwing, 38, strokePaint);

        // Sneakers with crisp white soles
        paint.setColor(outfit.shoeColor);
        rectF.set(-19 - legSwing, 34, 1 - legSwing, 45);
        c.drawOval(rectF, paint);
        rectF.set(1 + legSwing, 34, 21 + legSwing, 45);
        c.drawOval(rectF, paint);
        paint.setColor(Color.WHITE);
        c.drawRect(-16 - legSwing, 42, -1 - legSwing, 45, paint);
        c.drawRect(4 + legSwing, 42, 19 + legSwing, 45, paint);

        // Torso / Shirt
        paint.setColor(outfit.shirtColor);
        rectF.set(-19, -13, 19, 22);
        c.drawRoundRect(rectF, 12, 12, paint);
        paint.setColor(outfit.stripeColor);
        c.drawRect(-18.5f, 1, 18.5f, 7.5f, paint);

        // Arms
        float basketLift = p.catchAnim > 0f ? -7f : 0f;
        strokePaint.setColor(0xFFFED7AA);
        strokePaint.setStrokeWidth(8.5f);
        c.drawLine(-15, -4, -30 * basketScale, 5 + basketLift, strokePaint);
        if (waveHello) {
            float waveAngle = (float) Math.sin(time * 7f) * 10f;
            c.drawLine(15, -4, 30, -24 + waveAngle, strokePaint);
            paint.setColor(0xFFFED7AA);
            c.drawCircle(30, -24 + waveAngle, 5.5f, paint);
        } else {
            c.drawLine(15, -4, 30 * basketScale, 5 + basketLift, strokePaint);
        }

        // Catching Treasure Basket (scaled by difficulty!)
        float bw = 38f * basketScale;
        float by = -9f + basketLift;

        // Visible stacked glittering gems inside the basket!
        int visibleGems = Math.min(7, p.basketGemCount);
        for (int g = 0; g < visibleGems; g++) {
            float gx = -bw * 0.56f + (g / 6f) * (bw * 1.12f);
            float gy = by - 2f - (g % 2) * 4.5f;
            paint.setColor(BASKET_GEM_COLORS[g % BASKET_GEM_COLORS.length]);
            c.drawCircle(gx, gy, 5.5f, paint);
            paint.setColor(0xCCFFFFFF);
            c.drawCircle(gx - 1.5f, gy - 1.5f, 1.8f, paint);
        }

        // Basket body
        paint.setShader(new LinearGradient(0, by, 0, by + 24, 0xFFD97706, 0xFF92400E, Shader.TileMode.CLAMP));
        path.reset();
        path.moveTo(-bw, by);
        path.lineTo(bw, by);
        path.lineTo(bw * 0.78f, by + 24);
        path.lineTo(-bw * 0.78f, by + 24);
        path.close();
        c.drawPath(path, paint);
        paint.setShader(null);

        // Basket weave pattern
        strokePaint.setColor(0x55451A03);
        strokePaint.setStrokeWidth(2f);
        c.drawLine(-bw * 0.90f, by + 8, bw * 0.90f, by + 8, strokePaint);
        c.drawLine(-bw * 0.84f, by + 16, bw * 0.84f, by + 16, strokePaint);
        c.drawLine(-bw * 0.40f, by + 2, -bw * 0.32f, by + 22, strokePaint);
        c.drawLine(0, by + 2, 0, by + 22, strokePaint);
        c.drawLine(bw * 0.40f, by + 2, bw * 0.32f, by + 22, strokePaint);

        // Golden Basket Rim
        paint.setColor(0xFFFDE047);
        rectF.set(-bw - 3, by - 4.5f, bw + 3, by + 3.5f);
        c.drawRoundRect(rectF, 4.5f, 4.5f, paint);
        strokePaint.setColor(0xFFB45309);
        strokePaint.setStrokeWidth(2f);
        c.drawRoundRect(rectF, 4.5f, 4.5f, strokePaint);

        // Head & Cute Ears
        paint.setColor(0xFFFDBA74);
        c.drawCircle(-20, -29, 5f, paint);
        c.drawCircle(20, -29, 5f, paint);

        paint.setColor(0xFFFED7AA);
        c.drawCircle(0, -30, 22f, paint);

        // Rosy Cheeks
        paint.setColor(0x66FB7185);
        c.drawCircle(-11, -24, 4.8f, paint);
        c.drawCircle(12, -24, 4.8f, paint);

        // Eyes (look toward nearest treasure, blink naturally, happy ^ ^ on catch, X X on hurt)
        if (p.hurtAnim > 0.35f) {
            strokePaint.setColor(0xFF0F172A);
            strokePaint.setStrokeWidth(2.6f);
            c.drawLine(-10, -34, -4, -28, strokePaint);
            c.drawLine(-4, -34, -10, -28, strokePaint);
            c.drawLine(6, -34, 12, -28, strokePaint);
            c.drawLine(12, -34, 6, -28, strokePaint);
        } else if (p.catchAnim > 0.25f) {
            strokePaint.setColor(0xFF0F172A);
            strokePaint.setStrokeWidth(2.8f);
            rectF.set(-11, -35, -3, -27);
            c.drawArc(rectF, 180, 180, false, strokePaint);
            rectF.set(5, -35, 13, -27);
            c.drawArc(rectF, 180, 180, false, strokePaint);
        } else if (p.blinkDuration > 0f) {
            strokePaint.setColor(0xFF0F172A);
            strokePaint.setStrokeWidth(2.5f);
            c.drawLine(-10, -31, -4, -31, strokePaint);
            c.drawLine(6, -31, 12, -31, strokePaint);
        } else {
            // Eye whites
            paint.setColor(Color.WHITE);
            c.drawCircle(-7, -31, 4.6f, paint);
            c.drawCircle(9, -31, 4.6f, paint);
            // Pupils looking upward/towards treasure
            float gx = p.gazeX * p.facing * 1.6f;
            float gy = p.gazeY * 1.6f;
            paint.setColor(0xFF0F172A);
            c.drawCircle(-7 + gx, -31 + gy, 2.7f, paint);
            c.drawCircle(9 + gx, -31 + gy, 2.7f, paint);
            // Catchlight sparkle
            paint.setColor(Color.WHITE);
            c.drawCircle(-6 + gx, -32.2f + gy, 1.1f, paint);
            c.drawCircle(10 + gx, -32.2f + gy, 1.1f, paint);
        }

        // Scholar Glasses
        if (outfit.hasGlasses) {
            strokePaint.setColor(0xFF1E293B);
            strokePaint.setStrokeWidth(2.4f);
            c.drawCircle(-7, -31, 6.8f, strokePaint);
            c.drawCircle(9, -31, 6.8f, strokePaint);
            c.drawLine(0, -31, 2, -31, strokePaint);
        }

        // Expressive Mouth
        strokePaint.setColor(0xFF7C2D12);
        strokePaint.setStrokeWidth(2.5f);
        if (p.hurtAnim > 0.35f) {
            paint.setColor(0xFF7C2D12);
            c.drawCircle(1, -21, 3.8f, paint);
        } else if (p.catchAnim > 0.15f) {
            paint.setColor(0xFFE11D48);
            rectF.set(-5, -26, 7, -15);
            c.drawArc(rectF, 0, 180, true, paint);
            c.drawArc(rectF, 0, 180, false, strokePaint);
        } else {
            rectF.set(-5, -27, 7, -18);
            c.drawArc(rectF, 20, 140, false, strokePaint);
        }

        // Headgear (Cap / Royal Crown / Ninja Headband)
        if (outfit.hasCrownCap) {
            // Hair tuft underneath
            paint.setColor(0xFF451A03);
            rectF.set(-22, -52, 22, -26);
            c.drawArc(rectF, 180, 180, true, paint);
            // Royal Golden Crown
            paint.setColor(0xFFFACC15);
            path.reset();
            path.moveTo(-16, -44);
            path.lineTo(-17, -61);
            path.lineTo(-7, -52);
            path.lineTo(0, -66);
            path.lineTo(7, -52);
            path.lineTo(17, -61);
            path.lineTo(16, -44);
            path.close();
            c.drawPath(path, paint);
            strokePaint.setColor(0xFFB45309);
            strokePaint.setStrokeWidth(2f);
            c.drawPath(path, strokePaint);
            paint.setColor(0xFFA855F7);
            c.drawCircle(0, -51, 3.3f, paint);
        } else if (outfit.hasHeadband) {
            // Dark ninja hair + glowing teal headband with fluttering tails
            paint.setColor(0xFF0F172A);
            rectF.set(-23, -55, 23, -25);
            c.drawArc(rectF, 180, 180, true, paint);
            paint.setColor(0xFF14B8A6);
            rectF.set(-22, -43, 22, -36);
            c.drawRoundRect(rectF, 3, 3, paint);
            float ribbon = (float) Math.sin(time * 10f) * 4f;
            strokePaint.setColor(0xFF14B8A6);
            strokePaint.setStrokeWidth(4.5f);
            c.drawLine(-20, -40, -34, -36 + ribbon, strokePaint);
            c.drawLine(-20, -39, -32, -30 - ribbon, strokePaint);
        } else {
            // Cool Baseball Cap
            paint.setColor(outfit.capColor);
            rectF.set(-22.5f, -57, 22.5f, -15);
            c.drawArc(rectF, 180, 180, true, paint);
            paint.setColor(outfit.capBrimColor);
            rectF.set(-5, -42, 31, -31);
            c.drawOval(rectF, paint);
            paint.setColor(0xFFFDE047);
            c.drawCircle(0, -56, 4f, paint);
        }

        // Protective Bubble Shield
        if (p.shieldActive) {
            float pulse = 1f + 0.04f * (float) Math.sin(time * 6f);
            paint.setColor(0x3006B6D4);
            c.drawCircle(0, -8, 56f * pulse, paint);
            strokePaint.setColor(0xCC67E8F9);
            strokePaint.setStrokeWidth(3.2f);
            c.drawCircle(0, -8, 56f * pulse, strokePaint);
            // Glossy bubble highlight
            paint.setColor(0x66FFFFFF);
            rectF.set(-34, -46, -12, -26);
            c.drawOval(rectF, paint);
        }

        c.restore();
        paint.setAlpha(255);
    }

    // =========================================================================
    // FALLING ITEMS & REUSABLE ITEM ICONS
    // =========================================================================

    public void drawFallingItem(Canvas c, GameModels.FallingItem item, float time) {
        c.save();
        c.translate(item.x, item.y);

        // Soft glowing aura
        float r = item.radius;
        int gc = item.type.glowColor;
        paint.setStyle(Paint.Style.FILL);
        paint.setShader(new RadialGradient(0, 0, r * 1.85f,
                Color.argb(165, Color.red(gc), Color.green(gc), Color.blue(gc)),
                Color.argb(0, Color.red(gc), Color.green(gc), Color.blue(gc)),
                Shader.TileMode.CLAMP));
        c.drawCircle(0, 0, r * 1.85f, paint);
        paint.setShader(null);

        // Bomb warning pulse ring
        if (item.type == GameModels.ItemType.BOMB) {
            float p = 0.5f + 0.5f * (float) Math.sin(time * 12f + item.shimmerPhase);
            strokePaint.setColor(Color.argb(Math.round(80 + 130 * p), 239, 68, 68));
            strokePaint.setStrokeWidth(2.6f);
            c.drawCircle(0, 0, r * (1.28f + 0.14f * p), strokePaint);
        }

        c.rotate((float) Math.toDegrees(item.rotation));
        drawItemIcon(c, item.type, r, time + item.shimmerPhase);
        c.restore();
    }

    /**
     * Draws any treasure, power-up, or bomb centered at (0,0) with radius r.
     * Used both in gameplay and in the How-To-Play legend!
     */
    public void drawItemIcon(Canvas c, GameModels.ItemType type, float r, float animTime) {
        paint.setStyle(Paint.Style.FILL);
        switch (type) {
            case DIAMOND: {
                paint.setColor(0xFF0284C7);
                path.reset();
                path.moveTo(0, -r);
                path.lineTo(r * 0.92f, -r * 0.18f);
                path.lineTo(0, r);
                path.lineTo(-r * 0.92f, -r * 0.18f);
                path.close();
                c.drawPath(path, paint);

                paint.setColor(0xFF38BDF8);
                path.reset();
                path.moveTo(0, -r);
                path.lineTo(r * 0.55f, -r * 0.18f);
                path.lineTo(0, r);
                path.lineTo(-r * 0.55f, -r * 0.18f);
                path.close();
                c.drawPath(path, paint);

                paint.setColor(0xFFE0F2FE);
                path.reset();
                path.moveTo(0, -r);
                path.lineTo(r * 0.45f, -r * 0.22f);
                path.lineTo(0, r * 0.08f);
                path.lineTo(-r * 0.45f, -r * 0.22f);
                path.close();
                c.drawPath(path, paint);

                strokePaint.setColor(Color.WHITE);
                strokePaint.setStrokeWidth(Math.max(1.5f, r * 0.09f));
                path.reset();
                path.moveTo(0, -r);
                path.lineTo(r * 0.92f, -r * 0.18f);
                path.lineTo(0, r);
                path.lineTo(-r * 0.92f, -r * 0.18f);
                path.close();
                c.drawPath(path, strokePaint);
                break;
            }
            case GOLD_COIN: {
                float spinScale = 0.55f + 0.45f * Math.abs((float) Math.cos(animTime * 3.0f));
                c.save();
                c.scale(spinScale, 1f);
                paint.setShader(new RadialGradient(-r * 0.3f, -r * 0.3f, r * 1.2f,
                        new int[]{0xFFFEF08A, 0xFFF59E0B, 0xFFB45309},
                        new float[]{0f, 0.55f, 1f}, Shader.TileMode.CLAMP));
                c.drawCircle(0, 0, r * 0.94f, paint);
                paint.setShader(null);
                strokePaint.setColor(0xFFFEF9C3);
                strokePaint.setStrokeWidth(Math.max(2f, r * 0.12f));
                c.drawCircle(0, 0, r * 0.88f, strokePaint);
                // Inner star
                drawStarShape(c, 0, 0, r * 0.48f, r * 0.22f, 0xFFFEF9C3);
                c.restore();
                break;
            }
            case RUBY_GEM: {
                paint.setColor(0xFFE11D48);
                path.reset();
                path.moveTo(-r * 0.54f, -r * 0.82f);
                path.lineTo(r * 0.54f, -r * 0.82f);
                path.lineTo(r * 0.92f, -r * 0.12f);
                path.lineTo(0, r * 0.96f);
                path.lineTo(-r * 0.92f, -r * 0.12f);
                path.close();
                c.drawPath(path, paint);

                paint.setColor(0xFFFDA4AF);
                path.reset();
                path.moveTo(-r * 0.40f, -r * 0.68f);
                path.lineTo(r * 0.40f, -r * 0.68f);
                path.lineTo(0, -r * 0.05f);
                path.close();
                c.drawPath(path, paint);

                strokePaint.setColor(0xFFFFE4E6);
                strokePaint.setStrokeWidth(Math.max(1.5f, r * 0.09f));
                c.drawPath(path, strokePaint);
                break;
            }
            case CROWN: {
                paint.setShader(new LinearGradient(0, -r, 0, r * 0.7f, 0xFFFEF08A, 0xFFEAB308, Shader.TileMode.CLAMP));
                path.reset();
                path.moveTo(-r * 0.88f, r * 0.58f);
                path.lineTo(-r * 0.92f, -r * 0.45f);
                path.lineTo(-r * 0.38f, r * 0.04f);
                path.lineTo(0, -r * 0.82f);
                path.lineTo(r * 0.38f, r * 0.04f);
                path.lineTo(r * 0.92f, -r * 0.45f);
                path.lineTo(r * 0.88f, r * 0.58f);
                path.close();
                c.drawPath(path, paint);
                paint.setShader(null);
                strokePaint.setColor(0xFF9333EA);
                strokePaint.setStrokeWidth(Math.max(1.8f, r * 0.11f));
                c.drawPath(path, strokePaint);
                paint.setColor(0xFFA855F7);
                c.drawCircle(0, r * 0.22f, r * 0.20f, paint);
                paint.setColor(0xFFEF4444);
                c.drawCircle(-r * 0.48f, r * 0.26f, r * 0.13f, paint);
                c.drawCircle(r * 0.48f, r * 0.26f, r * 0.13f, paint);
                break;
            }
            case EMERALD_ORB: {
                paint.setShader(new RadialGradient(-r * 0.32f, -r * 0.32f, r * 1.15f,
                        new int[]{0xFFA7F3D0, 0xFF10B981, 0xFF047857},
                        new float[]{0f, 0.55f, 1f}, Shader.TileMode.CLAMP));
                c.drawCircle(0, 0, r * 0.92f, paint);
                paint.setShader(null);
                paint.setColor(0xAAFFFFFF);
                c.drawCircle(-r * 0.30f, -r * 0.30f, r * 0.22f, paint);
                strokePaint.setColor(0xFFD1FAE5);
                strokePaint.setStrokeWidth(Math.max(1.5f, r * 0.09f));
                c.drawCircle(0, 0, r * 0.90f, strokePaint);
                break;
            }
            case TREASURE_CHEST: {
                // Wooden chest with golden trim and glowing lid seam
                paint.setColor(0xFF92400E);
                rectF.set(-r * 0.88f, -r * 0.62f, r * 0.88f, r * 0.72f);
                c.drawRoundRect(rectF, r * 0.24f, r * 0.24f, paint);
                // Lid highlight
                paint.setColor(0xFFB45309);
                rectF.set(-r * 0.88f, -r * 0.62f, r * 0.88f, -r * 0.04f);
                c.drawRoundRect(rectF, r * 0.24f, r * 0.24f, paint);
                // Golden straps & glowing treasure line
                paint.setColor(0xFFFACC15);
                c.drawRect(-r * 0.88f, -r * 0.10f, r * 0.88f, r * 0.08f, paint);
                c.drawRect(-r * 0.54f, -r * 0.62f, -r * 0.36f, r * 0.72f, paint);
                c.drawRect(r * 0.36f, -r * 0.62f, r * 0.54f, r * 0.72f, paint);
                // Golden clasp
                paint.setColor(0xFFFEF08A);
                rectF.set(-r * 0.22f, -r * 0.18f, r * 0.22f, r * 0.26f);
                c.drawRoundRect(rectF, r * 0.08f, r * 0.08f, paint);
                break;
            }
            case MAGNET: {
                // U-shaped Horseshoe Magnet
                strokePaint.setColor(0xFFEC4899);
                strokePaint.setStrokeWidth(r * 0.42f);
                rectF.set(-r * 0.56f, -r * 0.62f, r * 0.56f, r * 0.56f);
                c.drawArc(rectF, 0, 180, false, strokePaint);
                c.drawLine(-r * 0.56f, -r * 0.05f, -r * 0.56f, -r * 0.52f, strokePaint);
                c.drawLine(r * 0.56f, -r * 0.05f, r * 0.56f, -r * 0.52f, strokePaint);
                // Silver tips
                paint.setColor(0xFFE2E8F0);
                c.drawRect(-r * 0.78f, -r * 0.72f, -r * 0.34f, -r * 0.36f, paint);
                c.drawRect(r * 0.34f, -r * 0.72f, r * 0.78f, -r * 0.36f, paint);
                break;
            }
            case SHIELD: {
                paint.setColor(0xFF06B6D4);
                path.reset();
                path.moveTo(0, -r * 0.92f);
                path.lineTo(r * 0.80f, -r * 0.52f);
                path.lineTo(r * 0.68f, r * 0.28f);
                path.lineTo(0, r * 0.95f);
                path.lineTo(-r * 0.68f, r * 0.28f);
                path.lineTo(-r * 0.80f, -r * 0.52f);
                path.close();
                c.drawPath(path, paint);
                strokePaint.setColor(0xFFCFFAFE);
                strokePaint.setStrokeWidth(Math.max(2f, r * 0.12f));
                c.drawPath(path, strokePaint);
                drawStarShape(c, 0, 0, r * 0.36f, r * 0.16f, Color.WHITE);
                break;
            }
            case EXTRA_HEART: {
                float beat = 1f + 0.07f * (float) Math.sin(animTime * 7f);
                c.save();
                c.scale(beat, beat);
                drawHeartShape(c, 0, 0, r * 0.95f, 0xFFEF4444);
                paint.setColor(0x99FFFFFF);
                c.drawCircle(-r * 0.30f, -r * 0.26f, r * 0.18f, paint);
                c.restore();
                break;
            }
            case SLOW_MO: {
                paint.setColor(0xFF7C3AED);
                c.drawCircle(0, 0, r * 0.90f, paint);
                paint.setColor(0xFFEDE9FE);
                c.drawCircle(0, 0, r * 0.68f, paint);
                strokePaint.setColor(0xFFDDD6FE);
                strokePaint.setStrokeWidth(Math.max(2f, r * 0.10f));
                c.drawCircle(0, 0, r * 0.90f, strokePaint);
                // Clock hands
                strokePaint.setColor(0xFF4C1D95);
                strokePaint.setStrokeWidth(Math.max(2f, r * 0.12f));
                c.drawLine(0, 0, 0, -r * 0.45f, strokePaint);
                c.drawLine(0, 0, r * 0.35f, r * 0.15f, strokePaint);
                break;
            }
            case BOMB: {
                paint.setShader(new RadialGradient(-r * 0.28f, -r * 0.20f, r * 1.15f,
                        0xFF475569, 0xFF0F172A, Shader.TileMode.CLAMP));
                c.drawCircle(0, r * 0.10f, r * 0.86f, paint);
                paint.setShader(null);
                // Specular highlight
                paint.setColor(0x6694A3B8);
                c.drawCircle(-r * 0.28f, -r * 0.18f, r * 0.22f, paint);
                // Metal cap
                paint.setColor(0xFF64748B);
                rectF.set(-r * 0.26f, -r * 0.84f, r * 0.26f, -r * 0.60f);
                c.drawRoundRect(rectF, r * 0.08f, r * 0.08f, paint);
                // Fuse
                strokePaint.setColor(0xFFD97706);
                strokePaint.setStrokeWidth(Math.max(2f, r * 0.14f));
                path.reset();
                path.moveTo(0, -r * 0.80f);
                path.quadTo(r * 0.35f, -r * 1.15f, r * 0.62f, -r * 0.92f);
                c.drawPath(path, strokePaint);
                // Sputtering live spark
                float sp = 0.8f + 0.35f * (float) Math.sin(animTime * 22f);
                paint.setColor(0xFFEF4444);
                c.drawCircle(r * 0.62f, -r * 0.92f, r * 0.28f * sp, paint);
                paint.setColor(0xFFFEF08A);
                c.drawCircle(r * 0.62f, -r * 0.92f, r * 0.14f * sp, paint);
                break;
            }
        }
    }

    public void drawHeartShape(Canvas c, float cx, float cy, float size, int color) {
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(color);
        path.reset();
        path.moveTo(cx, cy + size * 0.80f);
        path.cubicTo(cx - size * 1.15f, cy + size * 0.10f,
                cx - size * 0.95f, cy - size * 0.88f,
                cx, cy - size * 0.32f);
        path.cubicTo(cx + size * 0.95f, cy - size * 0.88f,
                cx + size * 1.15f, cy + size * 0.10f,
                cx, cy + size * 0.80f);
        path.close();
        c.drawPath(path, paint);
    }

    public void drawStarShape(Canvas c, float cx, float cy, float outerR, float innerR, int color) {
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(color);
        path.reset();
        for (int i = 0; i < 10; i++) {
            double ang = Math.PI * i / 5.0 - Math.PI / 2.0;
            float rad = (i % 2 == 0) ? outerR : innerR;
            float px = cx + (float) Math.cos(ang) * rad;
            float py = cy + (float) Math.sin(ang) * rad;
            if (i == 0) path.moveTo(px, py);
            else path.lineTo(px, py);
        }
        path.close();
        c.drawPath(path, paint);
    }

    // =========================================================================
    // PARTICLES & FLOATING TEXTS
    // =========================================================================

    public void drawParticles(Canvas c, List<GameModels.Particle> particles) {
        paint.setStyle(Paint.Style.FILL);
        for (int i = 0; i < particles.size(); i++) {
            GameModels.Particle pt = particles.get(i);
            float alphaFrac = Math.max(0f, Math.min(1f, pt.life / Math.max(0.01f, pt.maxLife)));
            int col = Color.argb(Math.round(255 * alphaFrac),
                    Color.red(pt.color), Color.green(pt.color), Color.blue(pt.color));
            if (pt.isStar) {
                drawStarShape(c, pt.x, pt.y, pt.size * 1.35f, pt.size * 0.55f, col);
            } else if (pt.isConfetti) {
                c.save();
                c.translate(pt.x, pt.y);
                c.rotate(pt.rotation);
                paint.setColor(col);
                c.drawRect(-pt.size, -pt.size * 0.5f, pt.size, pt.size * 0.5f, paint);
                c.restore();
            } else {
                paint.setColor(col);
                c.drawCircle(pt.x, pt.y, pt.size * alphaFrac + 1f, paint);
            }
        }
    }

    public void drawFloatingTexts(Canvas c, List<GameModels.FloatingText> texts, float dp) {
        paint.setStyle(Paint.Style.FILL);
        paint.setTextAlign(Paint.Align.CENTER);
        paint.setFakeBoldText(true);
        strokePaint.setTextAlign(Paint.Align.CENTER);
        strokePaint.setFakeBoldText(true);

        for (int i = 0; i < texts.size(); i++) {
            GameModels.FloatingText ft = texts.get(i);
            float alphaFrac = Math.max(0f, Math.min(1f, ft.life / Math.max(0.01f, ft.maxLife)));
            int alpha = Math.round(255 * alphaFrac);
            float ts = 20f * dp * ft.scale * (0.92f + 0.16f * (1f - alphaFrac));
            paint.setTextSize(ts);
            strokePaint.setTextSize(ts);
            strokePaint.setStrokeWidth(4.5f * dp);
            strokePaint.setColor(Color.argb(alpha, 15, 23, 42));
            paint.setColor(Color.argb(alpha, Color.red(ft.color), Color.green(ft.color), Color.blue(ft.color)));
            c.drawText(ft.text, ft.x, ft.y, strokePaint);
            c.drawText(ft.text, ft.x, ft.y, paint);
        }
    }
}
