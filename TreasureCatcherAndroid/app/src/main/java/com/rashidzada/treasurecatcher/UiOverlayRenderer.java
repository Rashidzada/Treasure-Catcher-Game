package com.rashidzada.treasurecatcher;

import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;

import java.util.ArrayList;
import java.util.List;

/**
 * Draws all tactile arcade UI: Gameplay HUD, Home Screen, Outfits Shop,
 * Student Missions, How-To-Play Legend, Settings, Developer Info Card,
 * Pause Menu, and Game Over Celebration Screen.
 */
public final class UiOverlayRenderer {

    public static final class HitButton {
        public final String id;
        public final RectF rect;

        public HitButton(String id, float left, float top, float right, float bottom) {
            this.id = id;
            this.rect = new RectF(left, top, right, bottom);
        }
    }

    public static final class HudSnapshot {
        public int score;
        public int bestScore;
        public int lives;
        public int maxLives = 3;
        public int level;
        public int combo;
        public int sessionCoins;
        public int sessionCaught;
        public int sessionMaxCombo;
        public boolean feverActive;
        public boolean isNewBest;
        public float magnetTimer;
        public boolean shieldActive;
        public float slowMoTimer;
        public float levelBannerTimer;
        public String levelBannerText;
        public String missionToastText;
        public float missionToastTimer;
        public boolean leftPressed;
        public boolean rightPressed;
    }

    private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint strokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint textStrokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF tmpRect = new RectF();
    private final List<HitButton> activeButtons = new ArrayList<>();

    private final Typeface boldTypeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD);
    private final Typeface normalTypeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL);

    public UiOverlayRenderer() {
        strokePaint.setStyle(Paint.Style.STROKE);
        textStrokePaint.setStyle(Paint.Style.STROKE);
        textStrokePaint.setStrokeJoin(Paint.Join.ROUND);
    }

    public void clearHitTargets() {
        activeButtons.clear();
    }

    public String hitTest(float x, float y) {
        // Reverse order so top-most drawn button wins
        for (int i = activeButtons.size() - 1; i >= 0; i--) {
            HitButton b = activeButtons.get(i);
            if (b.rect.contains(x, y)) {
                return b.id;
            }
        }
        return null;
    }

    private void addButton(String id, float l, float t, float r, float b) {
        activeButtons.add(new HitButton(id, l, t, r, b));
    }

    // =========================================================================
    // GAMEPLAY HUD
    // =========================================================================

    public void drawGameplayHud(Canvas c, float w, float h, float dp, float time,
                                HudSnapshot hud, GameStorage storage, WorldRenderer worldRenderer) {
        float topPad = Math.max(24f * dp, h * 0.036f);
        float sidePad = 12f * dp;
        float pillH = 48f * dp;

        // Score Pill (Top-Left)
        float scoreW = Math.min(w * 0.34f, 134f * dp);
        drawGlassPill(c, sidePad, topPad, sidePad + scoreW, topPad + pillH, 16f * dp, 0xAA0F172A, 0x55FFFFFF, dp);
        drawText(c, "SCORE", sidePad + 12f * dp, topPad + 15f * dp, 9.5f * dp, 0xFFFDE047, Paint.Align.LEFT, true);
        drawText(c, String.valueOf(hud.score), sidePad + 12f * dp, topPad + 37f * dp, 20f * dp, Color.WHITE, Paint.Align.LEFT, true);

        // Best + Level Pill (Middle-Left)
        float bestL = sidePad + scoreW + 8f * dp;
        float bestW = Math.min(w * 0.27f, 106f * dp);
        drawGlassPill(c, bestL, topPad, bestL + bestW, topPad + pillH, 16f * dp, 0xAA0F172A, 0x44FFFFFF, dp);
        drawText(c, "BEST • LV " + hud.level, bestL + 10f * dp, topPad + 15f * dp, 9.2f * dp, 0xFF7DD3FC, Paint.Align.LEFT, true);
        drawText(c, String.valueOf(Math.max(hud.score, hud.bestScore)), bestL + 10f * dp, topPad + 37f * dp, 17.5f * dp, Color.WHITE, Paint.Align.LEFT, true);

        // Right Action Buttons: Pause & Sound
        float btnSize = 42f * dp;
        float pauseR = w - sidePad;
        float pauseL = pauseR - btnSize;
        float pauseT = topPad + (pillH - btnSize) * 0.5f;
        drawGlassPill(c, pauseL, pauseT, pauseR, pauseT + btnSize, 13f * dp, 0xBB0F172A, 0x66FFFFFF, dp);
        // Pause bars
        fillPaint.setColor(Color.WHITE);
        c.drawRoundRect(pauseL + btnSize * 0.32f, pauseT + btnSize * 0.28f,
                pauseL + btnSize * 0.44f, pauseT + btnSize * 0.72f, 2f * dp, 2f * dp, fillPaint);
        c.drawRoundRect(pauseL + btnSize * 0.56f, pauseT + btnSize * 0.28f,
                pauseL + btnSize * 0.68f, pauseT + btnSize * 0.72f, 2f * dp, 2f * dp, fillPaint);
        addButton("hud_pause", pauseL - 4f * dp, pauseT - 4f * dp, pauseR + 4f * dp, pauseT + btnSize + 4f * dp);

        // Sound quick toggle button next to pause
        float sndR = pauseL - 7f * dp;
        float sndL = sndR - btnSize;
        drawGlassPill(c, sndL, pauseT, sndR, pauseT + btnSize, 13f * dp, 0xBB0F172A, 0x66FFFFFF, dp);
        drawText(c, storage.isSoundFxEnabled() ? "♪" : "✕", (sndL + sndR) * 0.5f, pauseT + btnSize * 0.67f,
                19f * dp, storage.isSoundFxEnabled() ? 0xFFFDE047 : 0xFF94A3B8, Paint.Align.CENTER, true);
        addButton("hud_sound", sndL - 4f * dp, pauseT - 4f * dp, sndR + 4f * dp, pauseT + btnSize + 4f * dp);

        // Second HUD Row: Hearts (left) + Coins (center) + Combo / Fever (right)
        float row2Top = topPad + pillH + 8f * dp;
        float row2H = 30f * dp;

        // Hearts pill
        float heartPillW = 92f * dp;
        drawGlassPill(c, sidePad, row2Top, sidePad + heartPillW, row2Top + row2H, 12f * dp, 0x990F172A, 0x44FFFFFF, dp);
        for (int i = 0; i < hud.maxLives; i++) {
            float hx = sidePad + 20f * dp + i * 26f * dp;
            float hy = row2Top + row2H * 0.50f;
            int col = (i < hud.lives) ? 0xFFEF4444 : 0xFF475569;
            worldRenderer.drawHeartShape(c, hx, hy, 9.5f * dp, col);
        }

        // Session Coins Pill
        float coinL = sidePad + heartPillW + 8f * dp;
        float coinW = 86f * dp;
        drawGlassPill(c, coinL, row2Top, coinL + coinW, row2Top + row2H, 12f * dp, 0x990F172A, 0x44FDE047, dp);
        c.save();
        c.translate(coinL + 16f * dp, row2Top + row2H * 0.5f);
        worldRenderer.drawItemIcon(c, GameModels.ItemType.GOLD_COIN, 8.5f * dp, time);
        c.restore();
        drawText(c, "+" + hud.sessionCoins, coinL + 30f * dp, row2Top + row2H * 0.68f, 13f * dp, 0xFFFDE047, Paint.Align.LEFT, true);

        // Combo / FEVER Badge (Right)
        if (hud.combo >= 2 || hud.feverActive) {
            float pulse = 1f + 0.06f * (float) Math.sin(time * 10f);
            String comboTxt = hud.feverActive ? ("FEVER x" + Math.min(hud.combo, 10) + "!") : ("COMBO x" + Math.min(hud.combo, 5));
            float badgeW = hud.feverActive ? 118f * dp : 96f * dp;
            float badgeR = w - sidePad;
            float badgeL = badgeR - badgeW;
            c.save();
            c.scale(pulse, pulse, (badgeL + badgeR) * 0.5f, row2Top + row2H * 0.5f);
            int bg = hud.feverActive ? 0xE6F59E0B : 0xCC0F172A;
            int border = hud.feverActive ? 0xFFFEF08A : 0xFFF59E0B;
            drawGlassPill(c, badgeL, row2Top, badgeR, row2Top + row2H, 12f * dp, bg, border, dp);
            drawText(c, comboTxt, (badgeL + badgeR) * 0.5f, row2Top + row2H * 0.69f,
                    12.5f * dp, hud.feverActive ? 0xFF451A03 : 0xFFFDE047, Paint.Align.CENTER, true);
            c.restore();
        }

        // Active Power-Up Chips (Row 3)
        float chipY = row2Top + row2H + 8f * dp;
        float chipX = sidePad;
        if (hud.magnetTimer > 0f) {
            float cw = 92f * dp;
            drawGlassPill(c, chipX, chipY, chipX + cw, chipY + 24f * dp, 10f * dp, 0xCCBE185D, 0xFFFBCFE8, dp);
            drawText(c, String.format("MAGNET %.1fs", hud.magnetTimer), chipX + cw * 0.5f, chipY + 16.5f * dp, 10.5f * dp, Color.WHITE, Paint.Align.CENTER, true);
            chipX += cw + 6f * dp;
        }
        if (hud.shieldActive) {
            float cw = 82f * dp;
            drawGlassPill(c, chipX, chipY, chipX + cw, chipY + 24f * dp, 10f * dp, 0xCC0E7490, 0xFFCFFAFE, dp);
            drawText(c, "SHIELD ON", chipX + cw * 0.5f, chipY + 16.5f * dp, 10.5f * dp, Color.WHITE, Paint.Align.CENTER, true);
            chipX += cw + 6f * dp;
        }
        if (hud.slowMoTimer > 0f) {
            float cw = 90f * dp;
            drawGlassPill(c, chipX, chipY, chipX + cw, chipY + 24f * dp, 10f * dp, 0xCC6D28D9, 0xFFDDD6FE, dp);
            drawText(c, String.format("SLOW %.1fs", hud.slowMoTimer), chipX + cw * 0.5f, chipY + 16.5f * dp, 10.5f * dp, Color.WHITE, Paint.Align.CENTER, true);
        }

        // Level-Up / Fever Center Banner
        if (hud.levelBannerTimer > 0f && hud.levelBannerText != null) {
            float a = Math.min(1f, hud.levelBannerTimer * 1.6f);
            float by = h * 0.28f;
            float bw = Math.min(w * 0.80f, 290f * dp);
            drawGlassPill(c, (w - bw) * 0.5f, by - 24f * dp, (w + bw) * 0.5f, by + 24f * dp,
                    18f * dp, Color.argb(Math.round(215 * a), 15, 23, 42),
                    Color.argb(Math.round(255 * a), 250, 204, 21), dp);
            drawText(c, hud.levelBannerText, w * 0.5f, by + 7f * dp, 17f * dp,
                    Color.argb(Math.round(255 * a), 254, 240, 138), Paint.Align.CENTER, true);
        }

        // Mission Complete Toast Banner
        if (hud.missionToastTimer > 0f && hud.missionToastText != null) {
            float a = Math.min(1f, hud.missionToastTimer * 1.5f);
            float ty = h * 0.20f;
            float tw = Math.min(w * 0.86f, 320f * dp);
            drawGlassPill(c, (w - tw) * 0.5f, ty - 20f * dp, (w + tw) * 0.5f, ty + 20f * dp,
                    14f * dp, Color.argb(Math.round(230 * a), 22, 163, 74),
                    Color.argb(Math.round(255 * a), 254, 240, 138), dp);
            drawText(c, hud.missionToastText, w * 0.5f, ty + 6f * dp, 13.5f * dp,
                    Color.argb(Math.round(255 * a), 255, 255, 255), Paint.Align.CENTER, true);
        }

        // Optional Bottom Left/Right Tactile Arcade Buttons
        if (storage.isArrowButtonsEnabled()) {
            float bW = 72f * dp;
            float bH = 54f * dp;
            float bBottom = h - 18f * dp;
            float bTop = bBottom - bH;

            drawArcadeButton(c, sidePad, bTop, sidePad + bW, bBottom, "◀",
                    hud.leftPressed ? 0xFF2563EB : 0xCC3B82F6, 0xCC1D4ED8, Color.WHITE, dp, 22f * dp, hud.leftPressed);
            addButton("ctrl_left", sidePad, bTop - 8f * dp, sidePad + bW + 8f * dp, bBottom + 8f * dp);

            drawArcadeButton(c, w - sidePad - bW, bTop, w - sidePad, bBottom, "▶",
                    hud.rightPressed ? 0xFF2563EB : 0xCC3B82F6, 0xCC1D4ED8, Color.WHITE, dp, 22f * dp, hud.rightPressed);
            addButton("ctrl_right", w - sidePad - bW - 8f * dp, bTop - 8f * dp, w - sidePad, bBottom + 8f * dp);

            // Subtle helper hint in center bottom
            drawText(c, "Drag anywhere or tap arrows", w * 0.5f, bBottom - 18f * dp, 10.5f * dp, 0xAAFFFFFF, Paint.Align.CENTER, false);
        }
    }

    // =========================================================================
    // HOME / TITLE SCREEN
    // =========================================================================

    public void drawHomeScreen(Canvas c, float w, float h, float dp, float time,
                               GameStorage storage, WorldRenderer worldRenderer) {
        // Gentle top scrim for crisp title contrast while keeping the living meadow & boy visible!
        fillPaint.setShader(new LinearGradient(0, 0, 0, h,
                new int[]{0x880F172A, 0x220F172A, 0x990F172A},
                new float[]{0f, 0.55f, 1f}, Shader.TileMode.CLAMP));
        c.drawRect(0, 0, w, h, fillPaint);
        fillPaint.setShader(null);

        float topPad = Math.max(24f * dp, h * 0.038f);
        float sidePad = 14f * dp;

        // Top Bar: Student Rank Badge (left) & Coin Bank (right)
        GameModels.StudentRank rank = GameModels.StudentRank.fromTotalCaught(storage.getTotalCaught());
        float rankW = Math.min(w * 0.54f, 198f * dp);
        drawGlassPill(c, sidePad, topPad, sidePad + rankW, topPad + 38f * dp, 14f * dp, 0xBB0F172A, rank.badgeColor, dp);
        drawText(c, "★ " + rank.title, sidePad + 12f * dp, topPad + 17f * dp, 11.5f * dp, rank.badgeColor, Paint.Align.LEFT, true);
        drawText(c, "Best Score: " + storage.getBestScore(), sidePad + 12f * dp, topPad + 31f * dp, 10f * dp, 0xFFE2E8F0, Paint.Align.LEFT, false);

        float coinW = 104f * dp;
        drawGlassPill(c, w - sidePad - coinW, topPad, w - sidePad, topPad + 38f * dp, 14f * dp, 0xBB0F172A, 0xFFFACC15, dp);
        c.save();
        c.translate(w - sidePad - coinW + 19f * dp, topPad + 19f * dp);
        worldRenderer.drawItemIcon(c, GameModels.ItemType.GOLD_COIN, 10f * dp, time);
        c.restore();
        drawText(c, String.valueOf(storage.getCoins()), w - sidePad - 14f * dp, topPad + 25f * dp, 16f * dp, 0xFFFDE047, Paint.Align.RIGHT, true);

        // Sleek Exit Game Pill (Top-Right below Coins)
        float exitW = 76f * dp;
        float exitH = 26f * dp;
        float exitL = w - sidePad - exitW;
        float exitT = topPad + 44f * dp;
        drawArcadeButton(c, exitL, exitT, w - sidePad, exitT + exitH,
                "✕ EXIT", 0xFFEF4444, 0xFFB91C1C, Color.WHITE, dp, 10.5f * dp, false);
        addButton("app_exit", exitL - 4f * dp, exitT - 4f * dp, w - sidePad + 4f * dp, exitT + exitH + 4f * dp);

        // Animated Emblem + Title
        float titleY = h * 0.165f;
        float bob = (float) Math.sin(time * 3.0f) * 5f * dp;

        c.save();
        c.translate(w * 0.5f - 42f * dp, titleY - 26f * dp + bob * 0.8f);
        worldRenderer.drawItemIcon(c, GameModels.ItemType.DIAMOND, 16f * dp, time);
        c.restore();
        c.save();
        c.translate(w * 0.5f, titleY - 34f * dp - bob * 0.6f);
        worldRenderer.drawItemIcon(c, GameModels.ItemType.CROWN, 19f * dp, time);
        c.restore();
        c.save();
        c.translate(w * 0.5f + 42f * dp, titleY - 26f * dp + bob * 0.8f);
        worldRenderer.drawItemIcon(c, GameModels.ItemType.RUBY_GEM, 16f * dp, time);
        c.restore();

        drawOutlinedTitle(c, "TREASURE", w * 0.5f, titleY + 24f * dp, Math.min(40f * dp, w * 0.105f), 0xFFFDE047, 0xFF78350F, dp);
        drawOutlinedTitle(c, "CATCHER", w * 0.5f, titleY + 62f * dp, Math.min(36f * dp, w * 0.095f), Color.WHITE, 0xFF0369A1, dp);

        // Difficulty Selector Card
        float diffTop = h * 0.31f;
        float cardW = Math.min(w - 28f * dp, 350f * dp);
        float cardL = (w - cardW) * 0.5f;
        drawGlassPill(c, cardL, diffTop, cardL + cardW, diffTop + 62f * dp, 18f * dp, 0xB80F172A, 0x44FFFFFF, dp);
        drawText(c, "SELECT MODE", w * 0.5f, diffTop + 15f * dp, 9.5f * dp, 0xFFCBD5E1, Paint.Align.CENTER, true);

        GameModels.Difficulty currentDiff = storage.getDifficulty();
        GameModels.Difficulty[] diffs = GameModels.Difficulty.values();
        float segPad = 8f * dp;
        float segGap = 6f * dp;
        float segW = (cardW - segPad * 2 - segGap * 2) / 3f;
        float segT = diffTop + 21f * dp;
        float segB = diffTop + 55f * dp;
        for (int i = 0; i < diffs.length; i++) {
            GameModels.Difficulty d = diffs[i];
            float sl = cardL + segPad + i * (segW + segGap);
            boolean sel = (d == currentDiff);
            int bg = sel ? d.accentColor : 0x44334155;
            int border = sel ? Color.WHITE : 0x33FFFFFF;
            drawGlassPill(c, sl, segT, sl + segW, segB, 11f * dp, bg, border, dp);
            drawText(c, d.label, sl + segW * 0.5f, segT + 15.5f * dp, 11.5f * dp, Color.WHITE, Paint.Align.CENTER, true);
            drawText(c, d.subtitle, sl + segW * 0.5f, segT + 27.5f * dp, 8.8f * dp, sel ? 0xFFFEF9C3 : 0xFFCBD5E1, Paint.Align.CENTER, false);
            addButton("diff_" + d.name(), sl, segT, sl + segW, segB);
        }

        // Big Juicy PLAY NOW Button (placed comfortably in lower-mid, leaving the waving boy visible!)
        float playW = Math.min(w * 0.78f, 290f * dp);
        float playH = 58f * dp;
        float playL = (w - playW) * 0.5f;
        float playT = h * 0.435f;
        float playPulse = 1f + 0.025f * (float) Math.sin(time * 4.5f);
        c.save();
        c.scale(playPulse, playPulse, w * 0.5f, playT + playH * 0.5f);
        drawArcadeButton(c, playL, playT, playL + playW, playT + playH,
                "▶  PLAY GAME", 0xFFFBBF24, 0xFFB45309, 0xFF451A03, dp, 21f * dp, false);
        c.restore();
        addButton("home_play", playL, playT, playL + playW, playT + playH);

        // Quick Action Menu Row (Outfits, Missions, Guide, Settings)
        float rowT = playT + playH + 14f * dp;
        float rowH = 44f * dp;
        float menuW = Math.min(w - 24f * dp, 360f * dp);
        float menuL = (w - menuW) * 0.5f;
        float gap = 7f * dp;
        float itemW = (menuW - gap * 3) / 4f;

        String[] labels = {"OUTFITS", "MISSIONS", "GUIDE", "SETTINGS"};
        String[] ids = {"home_shop", "home_missions", "home_guide", "home_settings"};
        int[] btnColors = {0xFF8B5CF6, 0xFF10B981, 0xFF0EA5E9, 0xFF475569};
        int[] btnShadows = {0xFF5B21B6, 0xFF047857, 0xFF0369A1, 0xFF1E293B};
        for (int i = 0; i < 4; i++) {
            float bl = menuL + i * (itemW + gap);
            drawArcadeButton(c, bl, rowT, bl + itemW, rowT + rowH,
                    labels[i], btnColors[i], btnShadows[i], Color.WHITE, dp, 10.5f * dp, false);
            addButton(ids[i], bl, rowT, bl + itemW, rowT + rowH);
        }

        // Prominent, Proud Developer Credit Footer Card (Tappable!)
        float devW = Math.min(w - 24f * dp, 354f * dp);
        float devH = 54f * dp;
        float devL = (w - devW) * 0.5f;
        float devB = h - 14f * dp;
        float devT = devB - devH;
        drawGlassPill(c, devL, devT, devL + devW, devB, 16f * dp, 0xD80F172A, 0xFFFACC15, dp);
        drawText(c, GameModels.DEV_CREDIT_LINE, w * 0.5f, devT + 22f * dp, 12.5f * dp, 0xFFFDE047, Paint.Align.CENTER, true);
        drawText(c, "Contact: " + GameModels.DEV_PHONE + "  •  Tap for Info", w * 0.5f, devT + 41f * dp, 11f * dp, 0xFFE2E8F0, Paint.Align.CENTER, false);
        addButton("home_developer", devL, devT, devL + devW, devB);
    }

    // =========================================================================
    // PAUSE OVERLAY
    // =========================================================================

    public void drawPauseOverlay(Canvas c, float w, float h, float dp, GameStorage storage) {
        fillPaint.setColor(0xA60F172A);
        c.drawRect(0, 0, w, h, fillPaint);

        float cardW = Math.min(w - 40f * dp, 310f * dp);
        float cardH = 368f * dp;
        float cl = (w - cardW) * 0.5f;
        float ct = (h - cardH) * 0.5f;

        drawModalCard(c, cl, ct, cl + cardW, ct + cardH, 0xFF38BDF8, dp);
        drawText(c, "GAME PAUSED", w * 0.5f, ct + 40f * dp, 24f * dp, 0xFF0F172A, Paint.Align.CENTER, true);

        float btnL = cl + 22f * dp;
        float btnR = cl + cardW - 22f * dp;
        float y = ct + 64f * dp;

        drawArcadeButton(c, btnL, y, btnR, y + 48f * dp, "▶  RESUME", 0xFF22C55E, 0xFF15803D, Color.WHITE, dp, 16f * dp, false);
        addButton("pause_resume", btnL, y, btnR, y + 48f * dp);

        y += 58f * dp;
        drawArcadeButton(c, btnL, y, btnR, y + 46f * dp, "↻  RESTART", 0xFFFBBF24, 0xFFB45309, 0xFF451A03, dp, 15.5f * dp, false);
        addButton("pause_restart", btnL, y, btnR, y + 46f * dp);

        y += 56f * dp;
        String soundLabel = "SOUND: " + (storage.isSoundFxEnabled() ? "ON" : "OFF");
        drawArcadeButton(c, btnL, y, btnR, y + 44f * dp, soundLabel, 0xFF3B82F6, 0xFF1D4ED8, Color.WHITE, dp, 14f * dp, false);
        addButton("pause_sound", btnL, y, btnR, y + 44f * dp);

        y += 54f * dp;
        drawArcadeButton(c, btnL, y, btnR, y + 42f * dp, "HOME MENU", 0xFF64748B, 0xFF334155, Color.WHITE, dp, 14f * dp, false);
        addButton("pause_home", btnL, y, btnR, y + 42f * dp);

        y += 54f * dp;
        drawArcadeButton(c, btnL, y, btnR, y + 44f * dp, "✕  CLOSE GAME", 0xFFEF4444, 0xFFB91C1C, Color.WHITE, dp, 14.5f * dp, false);
        addButton("app_exit", btnL, y, btnR, y + 44f * dp);
    }

    // =========================================================================
    // GAME OVER CELEBRATION SCREEN
    // =========================================================================

    public void drawGameOverOverlay(Canvas c, float w, float h, float dp, float time,
                                    HudSnapshot hud, GameStorage storage, WorldRenderer worldRenderer) {
        fillPaint.setColor(0xB80F172A);
        c.drawRect(0, 0, w, h, fillPaint);

        float cardW = Math.min(w - 28f * dp, 344f * dp);
        float cardH = Math.min(h - 46f * dp, 476f * dp);
        float cl = (w - cardW) * 0.5f;
        float ct = (h - cardH) * 0.5f;

        drawModalCard(c, cl, ct, cl + cardW, ct + cardH, hud.isNewBest ? 0xFFFACC15 : 0xFFF43F5E, dp);

        // Header Crown / Starburst
        c.save();
        c.translate(w * 0.5f, ct + 34f * dp);
        worldRenderer.drawItemIcon(c, hud.isNewBest ? GameModels.ItemType.CROWN : GameModels.ItemType.DIAMOND, 20f * dp, time);
        c.restore();

        drawText(c, hud.isNewBest ? "NEW HIGH SCORE!" : "GREAT RUN!", w * 0.5f, ct + 74f * dp, 24f * dp,
                hud.isNewBest ? 0xFFD97706 : 0xFF0F172A, Paint.Align.CENTER, true);
        drawText(c, hud.isNewBest ? "Unstoppable treasure hunter!" : "Can you beat your record?",
                w * 0.5f, ct + 94f * dp, 12.5f * dp, 0xFF64748B, Paint.Align.CENTER, false);

        // Score & Best Box
        float boxL = cl + 18f * dp;
        float boxR = cl + cardW - 18f * dp;
        float boxT = ct + 108f * dp;
        float boxB = boxT + 78f * dp;
        fillPaint.setColor(0xFFF1F5F9);
        tmpRect.set(boxL, boxT, boxR, boxB);
        c.drawRoundRect(tmpRect, 16f * dp, 16f * dp, fillPaint);
        strokePaint.setColor(0xFFE2E8F0);
        strokePaint.setStrokeWidth(1.5f * dp);
        c.drawRoundRect(tmpRect, 16f * dp, 16f * dp, strokePaint);

        float midX = (boxL + boxR) * 0.5f;
        fillPaint.setColor(0xFFCBD5E1);
        c.drawRect(midX - 1f, boxT + 12f * dp, midX + 1f, boxB - 12f * dp, fillPaint);

        drawText(c, "SCORE", (boxL + midX) * 0.5f, boxT + 22f * dp, 11f * dp, 0xFF64748B, Paint.Align.CENTER, true);
        drawText(c, String.valueOf(hud.score), (boxL + midX) * 0.5f, boxT + 58f * dp, 29f * dp, 0xFFD97706, Paint.Align.CENTER, true);

        drawText(c, "BEST", (midX + boxR) * 0.5f, boxT + 22f * dp, 11f * dp, 0xFF64748B, Paint.Align.CENTER, true);
        drawText(c, String.valueOf(storage.getBestScore()), (midX + boxR) * 0.5f, boxT + 58f * dp, 29f * dp, 0xFF0284C7, Paint.Align.CENTER, true);

        // Mini Stats Row: Caught, Coins Earned, Best Combo
        float statsY = boxB + 24f * dp;
        float colW = (boxR - boxL) / 3f;
        drawMiniStat(c, boxL + colW * 0.5f, statsY, "CAUGHT", String.valueOf(hud.sessionCaught), 0xFF059669, dp);
        drawMiniStat(c, boxL + colW * 1.5f, statsY, "COINS", "+" + hud.sessionCoins, 0xFFD97706, dp);
        drawMiniStat(c, boxL + colW * 2.5f, statsY, "MAX COMBO", "x" + Math.max(1, hud.sessionMaxCombo), 0xFF7C3AED, dp);

        // Student Rank Progress Bar
        GameModels.StudentRank rank = GameModels.StudentRank.fromTotalCaught(storage.getTotalCaught());
        float rankY = statsY + 38f * dp;
        drawText(c, "RANK: " + rank.title.toUpperCase(), boxL, rankY, 11f * dp, 0xFF334155, Paint.Align.LEFT, true);
        drawText(c, storage.getTotalCaught() + "/" + rank.nextCaught + " Gems", boxR, rankY, 10.5f * dp, 0xFF64748B, Paint.Align.RIGHT, false);

        float barT = rankY + 7f * dp;
        float barH = 10f * dp;
        fillPaint.setColor(0xFFE2E8F0);
        tmpRect.set(boxL, barT, boxR, barT + barH);
        c.drawRoundRect(tmpRect, 5f * dp, 5f * dp, fillPaint);
        float progW = (boxR - boxL) * rank.progressFraction(storage.getTotalCaught());
        fillPaint.setColor(rank.badgeColor);
        tmpRect.set(boxL, barT, boxL + Math.max(10f * dp, progW), barT + barH);
        c.drawRoundRect(tmpRect, 5f * dp, 5f * dp, fillPaint);

        // Play Again Button
        float playT = barT + 26f * dp;
        drawArcadeButton(c, boxL, playT, boxR, playT + 52f * dp,
                "↻  PLAY AGAIN", 0xFFFBBF24, 0xFFB45309, 0xFF451A03, dp, 18.5f * dp, false);
        addButton("over_replay", boxL, playT, boxR, playT + 52f * dp);

        // Outfits, Home & Close Game Buttons
        float subT = playT + 62f * dp;
        float btnGap = 8f * dp;
        float thirdW = (boxR - boxL - btnGap * 2f) / 3f;
        drawArcadeButton(c, boxL, subT, boxL + thirdW, subT + 42f * dp,
                "OUTFITS", 0xFF8B5CF6, 0xFF5B21B6, Color.WHITE, dp, 12f * dp, false);
        addButton("over_shop", boxL, subT, boxL + thirdW, subT + 42f * dp);

        float homeL = boxL + thirdW + btnGap;
        drawArcadeButton(c, homeL, subT, homeL + thirdW, subT + 42f * dp,
                "HOME", 0xFF3B82F6, 0xFF1D4ED8, Color.WHITE, dp, 12f * dp, false);
        addButton("over_home", homeL, subT, homeL + thirdW, subT + 42f * dp);

        float exitL = homeL + thirdW + btnGap;
        drawArcadeButton(c, exitL, subT, boxR, subT + 42f * dp,
                "✕ EXIT", 0xFFEF4444, 0xFFB91C1C, Color.WHITE, dp, 12f * dp, false);
        addButton("app_exit", exitL, subT, boxR, subT + 42f * dp);

        // Developer Credit at Footer of Game Over Card
        drawText(c, GameModels.DEV_CREDIT_LINE + " • " + GameModels.DEV_PHONE,
                w * 0.5f, ct + cardH - 12f * dp, 10f * dp, 0xFF475569, Paint.Align.CENTER, true);
    }

    private void drawMiniStat(Canvas c, float cx, float y, String label, String val, int valColor, float dp) {
        drawText(c, label, cx, y, 9.5f * dp, 0xFF64748B, Paint.Align.CENTER, true);
        drawText(c, val, cx, y + 20f * dp, 16.5f * dp, valColor, Paint.Align.CENTER, true);
    }

    // =========================================================================
    // MODALS (SHOP, MISSIONS, HOW TO PLAY, SETTINGS, DEVELOPER)
    // =========================================================================

    public void drawModal(Canvas c, float w, float h, float dp, float time,
                          GameModels.ModalType modal, GameStorage storage,
                          GameModels.Mission[] missions, WorldRenderer worldRenderer) {
        fillPaint.setColor(0xC20F172A);
        c.drawRect(0, 0, w, h, fillPaint);

        float cardW = Math.min(w - 24f * dp, 360f * dp);
        float cardH = Math.min(h - 48f * dp, 520f * dp);
        if (modal == GameModels.ModalType.DEVELOPER) cardH = Math.min(h - 60f * dp, 390f * dp);
        if (modal == GameModels.ModalType.SETTINGS) cardH = Math.min(h - 60f * dp, 380f * dp);
        if (modal == GameModels.ModalType.MISSIONS) cardH = Math.min(h - 60f * dp, 410f * dp);

        float cl = (w - cardW) * 0.5f;
        float ct = (h - cardH) * 0.5f;

        int accent = 0xFF38BDF8;
        if (modal == GameModels.ModalType.SHOP) accent = 0xFF8B5CF6;
        else if (modal == GameModels.ModalType.MISSIONS) accent = 0xFF10B981;
        else if (modal == GameModels.ModalType.DEVELOPER) accent = 0xFFFACC15;

        drawModalCard(c, cl, ct, cl + cardW, ct + cardH, accent, dp);

        // Close Button (top-right inside card)
        float closeS = 32f * dp;
        float closeR = cl + cardW - 14f * dp;
        float closeT = ct + 14f * dp;
        fillPaint.setColor(0xFFE2E8F0);
        c.drawCircle(closeR - closeS * 0.5f, closeT + closeS * 0.5f, closeS * 0.5f, fillPaint);
        drawText(c, "✕", closeR - closeS * 0.5f, closeT + closeS * 0.70f, 16f * dp, 0xFF334155, Paint.Align.CENTER, true);
        addButton("modal_close", closeR - closeS - 6f * dp, closeT - 6f * dp, closeR + 6f * dp, closeT + closeS + 6f * dp);

        switch (modal) {
            case SHOP:
                drawShopModalContent(c, cl, ct, cardW, cardH, dp, time, storage, worldRenderer);
                break;
            case MISSIONS:
                drawMissionsModalContent(c, cl, ct, cardW, cardH, dp, missions);
                break;
            case HOW_TO_PLAY:
                drawGuideModalContent(c, cl, ct, cardW, cardH, dp, time, worldRenderer);
                break;
            case SETTINGS:
                drawSettingsModalContent(c, cl, ct, cardW, cardH, dp, storage);
                break;
            case DEVELOPER:
                drawDeveloperModalContent(c, cl, ct, cardW, cardH, dp, time, worldRenderer);
                break;
            default:
                break;
        }
    }

    private void drawShopModalContent(Canvas c, float cl, float ct, float cw, float ch, float dp,
                                      float time, GameStorage storage, WorldRenderer worldRenderer) {
        drawText(c, "HERO OUTFITS", cl + 18f * dp, ct + 36f * dp, 20f * dp, 0xFF0F172A, Paint.Align.LEFT, true);
        drawText(c, "Coins: " + storage.getCoins() + "  (Earn by catching gems!)",
                cl + 18f * dp, ct + 54f * dp, 11.5f * dp, 0xFFD97706, Paint.Align.LEFT, true);

        int selectedId = storage.getSelectedOutfitId();
        float pad = 14f * dp;
        float rowTop = ct + 68f * dp;
        float availH = ch - 84f * dp;
        float rowH = Math.min(78f * dp, (availH - 4 * 8f * dp) / 5f);

        for (int i = 0; i < GameModels.OUTFITS.length; i++) {
            GameModels.Outfit o = GameModels.OUTFITS[i];
            float rt = rowTop + i * (rowH + 8f * dp);
            float rb = rt + rowH;
            boolean unlocked = storage.isOutfitUnlocked(o.id);
            boolean equipped = (o.id == selectedId);

            fillPaint.setColor(equipped ? 0xFFEDE9FE : 0xFFF8FAFC);
            tmpRect.set(cl + pad, rt, cl + cw - pad, rb);
            c.drawRoundRect(tmpRect, 14f * dp, 14f * dp, fillPaint);
            strokePaint.setColor(equipped ? 0xFF7C3AED : 0xFFE2E8F0);
            strokePaint.setStrokeWidth((equipped ? 2.5f : 1.2f) * dp);
            c.drawRoundRect(tmpRect, 14f * dp, 14f * dp, strokePaint);

            // Outfit Color Swatch Preview (mini head & shirt badge)
            float px = cl + pad + 26f * dp;
            float py = (rt + rb) * 0.5f;
            fillPaint.setColor(o.shirtColor);
            c.drawCircle(px, py + 6f * dp, 14f * dp, fillPaint);
            fillPaint.setColor(0xFFFED7AA);
            c.drawCircle(px, py - 6f * dp, 11f * dp, fillPaint);
            fillPaint.setColor(o.capColor);
            tmpRect.set(px - 11f * dp, py - 18f * dp, px + 11f * dp, py - 5f * dp);
            c.drawArc(tmpRect, 180, 180, true, fillPaint);

            // Name & Subtitle
            drawText(c, o.name, cl + pad + 50f * dp, rt + rowH * 0.44f, 14f * dp, 0xFF0F172A, Paint.Align.LEFT, true);
            drawText(c, o.subtitle, cl + pad + 50f * dp, rt + rowH * 0.74f, 11f * dp, 0xFF64748B, Paint.Align.LEFT, false);

            // Action Pill Button on Right
            float btnW = 86f * dp;
            float btnH = 34f * dp;
            float bl = cl + cw - pad - btnW - 8f * dp;
            float bt = py - btnH * 0.5f;
            if (equipped) {
                drawArcadeButton(c, bl, bt, bl + btnW, bt + btnH, "EQUIPPED", 0xFF22C55E, 0xFF15803D, Color.WHITE, dp, 11f * dp, false);
            } else if (unlocked) {
                drawArcadeButton(c, bl, bt, bl + btnW, bt + btnH, "WEAR", 0xFF3B82F6, 0xFF1D4ED8, Color.WHITE, dp, 12f * dp, false);
            } else {
                boolean canAfford = storage.getCoins() >= o.cost;
                drawArcadeButton(c, bl, bt, bl + btnW, bt + btnH, o.cost + " COINS",
                        canAfford ? 0xFFF59E0B : 0xFF94A3B8,
                        canAfford ? 0xFFB45309 : 0xFF64748B,
                        canAfford ? 0xFF451A03 : Color.WHITE, dp, 11f * dp, false);
            }
            addButton("shop_outfit_" + o.id, bl - 4f * dp, rt, cl + cw - pad, rb);
        }
    }

    private void drawMissionsModalContent(Canvas c, float cl, float ct, float cw, float ch, float dp,
                                          GameModels.Mission[] missions) {
        drawText(c, "STUDENT MISSIONS", cl + 18f * dp, ct + 36f * dp, 20f * dp, 0xFF0F172A, Paint.Align.LEFT, true);
        drawText(c, "Complete goals to win bonus Coins!", cl + 18f * dp, ct + 54f * dp, 11.5f * dp, 0xFF059669, Paint.Align.LEFT, true);

        float pad = 16f * dp;
        float top = ct + 72f * dp;
        float rowH = 88f * dp;

        for (int i = 0; i < missions.length; i++) {
            GameModels.Mission m = missions[i];
            float rt = top + i * (rowH + 12f * dp);
            float rb = rt + rowH;

            fillPaint.setColor(0xFFF8FAFC);
            tmpRect.set(cl + pad, rt, cl + cw - pad, rb);
            c.drawRoundRect(tmpRect, 14f * dp, 14f * dp, fillPaint);
            strokePaint.setColor(0xFFCBD5E1);
            strokePaint.setStrokeWidth(1.3f * dp);
            c.drawRoundRect(tmpRect, 14f * dp, 14f * dp, strokePaint);

            drawText(c, m.getTitle(), cl + pad + 12f * dp, rt + 28f * dp, 14.5f * dp, 0xFF0F172A, Paint.Align.LEFT, true);
            drawText(c, "+" + m.reward + " Coins", cl + cw - pad - 12f * dp, rt + 28f * dp, 12.5f * dp, 0xFFD97706, Paint.Align.RIGHT, true);

            // Progress bar
            float barL = cl + pad + 12f * dp;
            float barR = cl + cw - pad - 12f * dp;
            float barT = rt + 44f * dp;
            float barH = 12f * dp;
            fillPaint.setColor(0xFFE2E8F0);
            tmpRect.set(barL, barT, barR, barT + barH);
            c.drawRoundRect(tmpRect, 6f * dp, 6f * dp, fillPaint);

            float fillW = (barR - barL) * m.getFraction();
            if (fillW > 2f) {
                fillPaint.setColor(0xFF10B981);
                tmpRect.set(barL, barT, barL + Math.max(12f * dp, fillW), barT + barH);
                c.drawRoundRect(tmpRect, 6f * dp, 6f * dp, fillPaint);
            }

            drawText(c, m.progress + " / " + m.target, barL, rt + 74f * dp, 11f * dp, 0xFF64748B, Paint.Align.LEFT, true);
        }

        drawText(c, "New missions appear automatically after each reward!",
                cl + cw * 0.5f, ct + ch - 18f * dp, 11f * dp, 0xFF64748B, Paint.Align.CENTER, false);
    }

    private void drawGuideModalContent(Canvas c, float cl, float ct, float cw, float ch, float dp,
                                       float time, WorldRenderer worldRenderer) {
        drawText(c, "HOW TO PLAY", cl + 18f * dp, ct + 36f * dp, 20f * dp, 0xFF0F172A, Paint.Align.LEFT, true);
        drawText(c, "Slide anywhere or use arrows. Build combos for FEVER!",
                cl + 18f * dp, ct + 54f * dp, 11f * dp, 0xFF475569, Paint.Align.LEFT, false);

        GameModels.ItemType[] items = {
                GameModels.ItemType.EMERALD_ORB,
                GameModels.ItemType.GOLD_COIN,
                GameModels.ItemType.RUBY_GEM,
                GameModels.ItemType.DIAMOND,
                GameModels.ItemType.CROWN,
                GameModels.ItemType.TREASURE_CHEST,
                GameModels.ItemType.MAGNET,
                GameModels.ItemType.SHIELD,
                GameModels.ItemType.EXTRA_HEART,
                GameModels.ItemType.SLOW_MO,
                GameModels.ItemType.BOMB
        };
        String[] desc = {
                "+30 pts", "+50 pts", "+75 pts", "+100 pts", "+150 pts", "+250 pts!",
                "Pulls Gems", "Blocks Bomb", "+1 Life", "Slows Drop", "-1 Life!"
        };

        float pad = 14f * dp;
        float top = ct + 68f * dp;
        int cols = 2;
        float gap = 8f * dp;
        float cellW = (cw - pad * 2 - gap) / cols;
        float cellH = Math.min(62f * dp, (ch - 88f * dp - 5 * gap) / 6f);

        for (int i = 0; i < items.length; i++) {
            int col = i % cols;
            int row = i / cols;
            float x = cl + pad + col * (cellW + gap);
            float y = top + row * (cellH + gap);

            boolean isBomb = items[i] == GameModels.ItemType.BOMB;
            fillPaint.setColor(isBomb ? 0xFFFEF2F2 : (items[i].isPowerUp ? 0xFFF5F3FF : 0xFFF8FAFC));
            tmpRect.set(x, y, x + cellW, y + cellH);
            c.drawRoundRect(tmpRect, 12f * dp, 12f * dp, fillPaint);
            strokePaint.setColor(isBomb ? 0xFFFCA5A5 : 0xFFE2E8F0);
            strokePaint.setStrokeWidth(1.2f * dp);
            c.drawRoundRect(tmpRect, 12f * dp, 12f * dp, strokePaint);

            c.save();
            c.translate(x + 24f * dp, y + cellH * 0.5f);
            worldRenderer.drawItemIcon(c, items[i], 14.5f * dp, time);
            c.restore();

            drawText(c, items[i].displayName, x + 46f * dp, y + cellH * 0.44f, 11.5f * dp, 0xFF0F172A, Paint.Align.LEFT, true);
            drawText(c, desc[i], x + 46f * dp, y + cellH * 0.76f, 11f * dp,
                    isBomb ? 0xFFDC2626 : (items[i].isPowerUp ? 0xFF7C3AED : 0xFF0284C7), Paint.Align.LEFT, true);
        }
    }

    private void drawSettingsModalContent(Canvas c, float cl, float ct, float cw, float ch, float dp,
                                          GameStorage storage) {
        drawText(c, "SETTINGS", cl + 18f * dp, ct + 36f * dp, 21f * dp, 0xFF0F172A, Paint.Align.LEFT, true);
        drawText(c, "Customize your game experience", cl + 18f * dp, ct + 54f * dp, 11.5f * dp, 0xFF64748B, Paint.Align.LEFT, false);

        float pad = 16f * dp;
        float top = ct + 74f * dp;
        float rowH = 56f * dp;
        float gap = 12f * dp;

        drawToggleRow(c, cl + pad, top, cl + cw - pad, top + rowH,
                "Sound Effects", "Catch chimes & celebrations", storage.isSoundFxEnabled(), "set_sfx", dp);
        top += rowH + gap;
        drawToggleRow(c, cl + pad, top, cl + cw - pad, top + rowH,
                "Background Music", "Cheerful arcade melody", storage.isMusicEnabled(), "set_music", dp);
        top += rowH + gap;
        drawToggleRow(c, cl + pad, top, cl + cw - pad, top + rowH,
                "Vibration Feedback", "Gentle buzz on catch & bomb", storage.isVibrationEnabled(), "set_vib", dp);
        top += rowH + gap;
        drawToggleRow(c, cl + pad, top, cl + cw - pad, top + rowH,
                "On-Screen Arrows", "Show Left / Right arcade buttons", storage.isArrowButtonsEnabled(), "set_arrows", dp);
    }

    private void drawToggleRow(Canvas c, float l, float t, float r, float b,
                               String title, String sub, boolean enabled, String id, float dp) {
        fillPaint.setColor(0xFFF8FAFC);
        tmpRect.set(l, t, r, b);
        c.drawRoundRect(tmpRect, 14f * dp, 14f * dp, fillPaint);
        strokePaint.setColor(0xFFE2E8F0);
        strokePaint.setStrokeWidth(1.2f * dp);
        c.drawRoundRect(tmpRect, 14f * dp, 14f * dp, strokePaint);

        drawText(c, title, l + 14f * dp, t + 24f * dp, 14f * dp, 0xFF0F172A, Paint.Align.LEFT, true);
        drawText(c, sub, l + 14f * dp, t + 42f * dp, 10.5f * dp, 0xFF64748B, Paint.Align.LEFT, false);

        float pillW = 62f * dp;
        float pillH = 30f * dp;
        float pl = r - 12f * dp - pillW;
        float pt = (t + b - pillH) * 0.5f;
        drawArcadeButton(c, pl, pt, pl + pillW, pt + pillH, enabled ? "ON" : "OFF",
                enabled ? 0xFF22C55E : 0xFF94A3B8,
                enabled ? 0xFF15803D : 0xFF64748B, Color.WHITE, dp, 12f * dp, false);
        addButton(id, l, t, r, b);
    }

    private void drawDeveloperModalContent(Canvas c, float cl, float ct, float cw, float ch, float dp,
                                           float time, WorldRenderer worldRenderer) {
        float cx = cl + cw * 0.5f;

        // Golden Badge Emblem
        fillPaint.setColor(0xFFFEF3C7);
        c.drawCircle(cx, ct + 62f * dp, 36f * dp, fillPaint);
        strokePaint.setColor(0xFFF59E0B);
        strokePaint.setStrokeWidth(3f * dp);
        c.drawCircle(cx, ct + 62f * dp, 36f * dp, strokePaint);

        c.save();
        c.translate(cx, ct + 62f * dp);
        worldRenderer.drawItemIcon(c, GameModels.ItemType.CROWN, 22f * dp, time);
        c.restore();

        drawText(c, "DEVELOPER INFO", cx, ct + 122f * dp, 12f * dp, 0xFF0284C7, Paint.Align.CENTER, true);
        drawText(c, "Built by Software Eng.", cx, ct + 148f * dp, 16f * dp, 0xFF475569, Paint.Align.CENTER, true);
        drawText(c, "Rashid Zada", cx, ct + 180f * dp, 26f * dp, 0xFF0F172A, Paint.Align.CENTER, true);

        // Contact Number Highlight Box
        float boxL = cl + 22f * dp;
        float boxR = cl + cw - 22f * dp;
        float boxT = ct + 198f * dp;
        float boxB = boxT + 56f * dp;
        fillPaint.setColor(0xFFF0F9FF);
        tmpRect.set(boxL, boxT, boxR, boxB);
        c.drawRoundRect(tmpRect, 14f * dp, 14f * dp, fillPaint);
        strokePaint.setColor(0xFF38BDF8);
        strokePaint.setStrokeWidth(1.8f * dp);
        c.drawRoundRect(tmpRect, 14f * dp, 14f * dp, strokePaint);

        drawText(c, "CONTACT NUMBER", cx, boxT + 20f * dp, 10f * dp, 0xFF0284C7, Paint.Align.CENTER, true);
        drawText(c, GameModels.DEV_PHONE, cx, boxT + 44f * dp, 21f * dp, 0xFF0F172A, Paint.Align.CENTER, true);

        // Call & Copy Buttons
        float btnT = boxB + 18f * dp;
        float halfW = (boxR - boxL - 10f * dp) * 0.5f;
        drawArcadeButton(c, boxL, btnT, boxL + halfW, btnT + 46f * dp,
                "CALL NOW", 0xFF22C55E, 0xFF15803D, Color.WHITE, dp, 13.5f * dp, false);
        addButton("dev_call", boxL, btnT, boxL + halfW, btnT + 46f * dp);

        drawArcadeButton(c, boxL + halfW + 10f * dp, btnT, boxR, btnT + 46f * dp,
                "COPY NUMBER", 0xFF3B82F6, 0xFF1D4ED8, Color.WHITE, dp, 13f * dp, false);
        addButton("dev_copy", boxL + halfW + 10f * dp, btnT, boxR, btnT + 46f * dp);

        drawText(c, "Treasure Catcher • Native Java Android Edition",
                cx, ct + ch - 18f * dp, 11f * dp, 0xFF64748B, Paint.Align.CENTER, false);
    }

    // =========================================================================
    // SHARED DRAWING PRIMITIVES
    // =========================================================================

    private void drawGlassPill(Canvas c, float l, float t, float r, float b,
                               float radius, int fillColor, int borderColor, float dp) {
        fillPaint.setStyle(Paint.Style.FILL);
        fillPaint.setColor(fillColor);
        tmpRect.set(l, t, r, b);
        c.drawRoundRect(tmpRect, radius, radius, fillPaint);

        strokePaint.setColor(borderColor);
        strokePaint.setStrokeWidth(1.6f * dp);
        c.drawRoundRect(tmpRect, radius, radius, strokePaint);
    }

    private void drawModalCard(Canvas c, float l, float t, float r, float b, int borderColor, float dp) {
        // Soft drop shadow
        fillPaint.setColor(0x44000000);
        tmpRect.set(l, t + 6f * dp, r, b + 8f * dp);
        c.drawRoundRect(tmpRect, 24f * dp, 24f * dp, fillPaint);

        // Crisp white card body
        fillPaint.setColor(0xFAFFFFFF);
        tmpRect.set(l, t, r, b);
        c.drawRoundRect(tmpRect, 24f * dp, 24f * dp, fillPaint);

        strokePaint.setColor(borderColor);
        strokePaint.setStrokeWidth(3.5f * dp);
        c.drawRoundRect(tmpRect, 24f * dp, 24f * dp, strokePaint);
    }

    private void drawArcadeButton(Canvas c, float l, float t, float r, float b, String label,
                                  int topColor, int shadowColor, int textColor, float dp,
                                  float textSize, boolean pressed) {
        float depth = pressed ? 1.5f * dp : 4.5f * dp;
        float radius = (b - t) * 0.42f;
        float offsetY = pressed ? 2.5f * dp : 0f;

        // 3D base shadow
        fillPaint.setStyle(Paint.Style.FILL);
        fillPaint.setColor(shadowColor);
        tmpRect.set(l, t + depth, r, b + depth);
        c.drawRoundRect(tmpRect, radius, radius, fillPaint);

        // Main glossy button face
        fillPaint.setColor(topColor);
        tmpRect.set(l, t + offsetY, r, b + offsetY);
        c.drawRoundRect(tmpRect, radius, radius, fillPaint);

        // Top gloss highlight
        fillPaint.setColor(0x38FFFFFF);
        tmpRect.set(l + 4f * dp, t + offsetY + 2.5f * dp, r - 4f * dp, t + offsetY + (b - t) * 0.42f);
        c.drawRoundRect(tmpRect, radius * 0.6f, radius * 0.6f, fillPaint);

        // Crisp border
        strokePaint.setColor(0xAAFFFFFF);
        strokePaint.setStrokeWidth(1.8f * dp);
        tmpRect.set(l, t + offsetY, r, b + offsetY);
        c.drawRoundRect(tmpRect, radius, radius, strokePaint);

        // Centered Label
        textPaint.setTypeface(boldTypeface);
        textPaint.setTextSize(textSize);
        textPaint.setColor(textColor);
        textPaint.setTextAlign(Paint.Align.CENTER);
        Paint.FontMetrics fm = textPaint.getFontMetrics();
        float textY = (t + b) * 0.5f + offsetY - (fm.ascent + fm.descent) * 0.5f;
        c.drawText(label, (l + r) * 0.5f, textY, textPaint);
    }

    private void drawOutlinedTitle(Canvas c, String text, float x, float y, float size,
                                   int fillCol, int strokeCol, float dp) {
        textStrokePaint.setTypeface(boldTypeface);
        textStrokePaint.setTextSize(size);
        textStrokePaint.setTextAlign(Paint.Align.CENTER);
        textStrokePaint.setStrokeWidth(7.5f * dp);
        textStrokePaint.setColor(strokeCol);
        c.drawText(text, x, y, textStrokePaint);

        textPaint.setTypeface(boldTypeface);
        textPaint.setTextSize(size);
        textPaint.setTextAlign(Paint.Align.CENTER);
        textPaint.setColor(fillCol);
        c.drawText(text, x, y, textPaint);
    }

    private void drawText(Canvas c, String text, float x, float y, float size,
                          int color, Paint.Align align, boolean bold) {
        textPaint.setTypeface(bold ? boldTypeface : normalTypeface);
        textPaint.setTextSize(size);
        textPaint.setColor(color);
        textPaint.setTextAlign(align);
        c.drawText(text, x, y, textPaint);
    }
}
