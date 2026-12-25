package com.rashidzada.treasurecatcher;

import android.graphics.Color;

public final class GameModels {

    public static final String DEV_NAME = "Software Eng. Rashid Zada";
    public static final String DEV_PHONE = "03470983567";
    public static final String DEV_CREDIT_LINE = "Built by Software Eng. Rashid Zada";

    public enum ScreenState {
        HOME,
        PLAYING,
        PAUSED,
        GAME_OVER
    }

    public enum ModalType {
        NONE,
        SHOP,
        MISSIONS,
        HOW_TO_PLAY,
        SETTINGS,
        DEVELOPER
    }

    public enum Difficulty {
        EASY("EASY", "Chill & Fun", 0.78f, 6, 1.18f, 1.0f, 0xFF22C55E),
        NORMAL("NORMAL", "Classic", 1.00f, 12, 1.00f, 1.0f, 0xFF0EA5E9),
        PRO("PRO", "1.5x Score!", 1.24f, 17, 0.94f, 1.5f, 0xFFF97316);

        public final String label;
        public final String subtitle;
        public final float speedMul;
        public final int bombWeight;
        public final float basketScale;
        public final float scoreMul;
        public final int accentColor;

        Difficulty(String label, String subtitle, float speedMul, int bombWeight,
                   float basketScale, float scoreMul, int accentColor) {
            this.label = label;
            this.subtitle = subtitle;
            this.speedMul = speedMul;
            this.bombWeight = bombWeight;
            this.basketScale = basketScale;
            this.scoreMul = scoreMul;
            this.accentColor = accentColor;
        }
    }

    public static final class Outfit {
        public final int id;
        public final String name;
        public final String subtitle;
        public final int cost;
        public final int shirtColor;
        public final int stripeColor;
        public final int capColor;
        public final int capBrimColor;
        public final int pantsColor;
        public final int shoeColor;
        public final boolean hasCrownCap;
        public final boolean hasGlasses;
        public final boolean hasHeadband;
        public final boolean hasCape;

        public Outfit(int id, String name, String subtitle, int cost,
                      int shirtColor, int stripeColor, int capColor, int capBrimColor,
                      int pantsColor, int shoeColor,
                      boolean hasCrownCap, boolean hasGlasses, boolean hasHeadband, boolean hasCape) {
            this.id = id;
            this.name = name;
            this.subtitle = subtitle;
            this.cost = cost;
            this.shirtColor = shirtColor;
            this.stripeColor = stripeColor;
            this.capColor = capColor;
            this.capBrimColor = capBrimColor;
            this.pantsColor = pantsColor;
            this.shoeColor = shoeColor;
            this.hasCrownCap = hasCrownCap;
            this.hasGlasses = hasGlasses;
            this.hasHeadband = hasHeadband;
            this.hasCape = hasCape;
        }
    }

    public static final Outfit[] OUTFITS = new Outfit[]{
            new Outfit(0, "Classic Explorer", "Ready for adventure!", 0,
                    0xFF2563EB, 0xFFFBBF24, 0xFFEF4444, 0xFFDC2626,
                    0xFF1E3A8A, 0xFFEF4444, false, false, false, false),
            new Outfit(1, "Super Scholar", "Smart & speedy!", 120,
                    0xFF16A34A, 0xFFFEF08A, 0xFF15803D, 0xFF166534,
                    0xFF1E293B, 0xFFF59E0B, false, true, false, false),
            new Outfit(2, "Royal Prince", "Crown collector!", 260,
                    0xFF7C3AED, 0xFFFACC15, 0xFFFACC15, 0xFFCA8A04,
                    0xFF312E81, 0xFFA855F7, true, false, false, true),
            new Outfit(3, "Ninja Catcher", "Lightning reflexes!", 420,
                    0xFF0F766E, 0xFF2DD4BF, 0xFF0F172A, 0xFF1E293B,
                    0xFF0F172A, 0xFF14B8A6, false, false, true, false),
            new Outfit(4, "Golden Legend", "Ultimate champion!", 700,
                    0xFFF59E0B, 0xFFFFFFFF, 0xFFFACC15, 0xFFD97706,
                    0xFF78350F, 0xFFFDE047, true, false, false, true)
    };

    public enum ItemType {
        EMERALD_ORB("Emerald Orb", 30, 2, 20, 0.94f, 0xFF10B981, 0xFFA7F3D0, false, false),
        GOLD_COIN("Gold Coin", 50, 3, 25, 1.00f, 0xFFFBBF24, 0xFFFEF08A, false, false),
        RUBY_GEM("Ruby Gem", 75, 4, 17, 1.07f, 0xFFF43F5E, 0xFFFECDD3, false, false),
        DIAMOND("Sky Diamond", 100, 6, 14, 1.14f, 0xFF38BDF8, 0xFFBAE6FD, false, false),
        CROWN("Royal Crown", 150, 10, 7, 1.22f, 0xFFA855F7, 0xFFE9D5FF, false, false),
        TREASURE_CHEST("Mega Chest", 250, 18, 3, 1.26f, 0xFFF59E0B, 0xFFFEF3C7, false, false),
        MAGNET("Gem Magnet", 0, 0, 3, 0.92f, 0xFFEC4899, 0xFFFBCFE8, true, false),
        SHIELD("Bubble Shield", 0, 0, 3, 0.92f, 0xFF06B6D4, 0xFFCFFAFE, true, false),
        EXTRA_HEART("Extra Life", 0, 0, 2, 0.90f, 0xFFEF4444, 0xFFFECACA, true, false),
        SLOW_MO("Slow Time", 0, 0, 2, 0.90f, 0xFF8B5CF6, 0xFFDDD6FE, true, false),
        BOMB("Danger Bomb", -1, 0, 12, 1.08f, 0xFF1E293B, 0xFFEF4444, false, true);

        public final String displayName;
        public final int points;
        public final int coinReward;
        public final int baseWeight;
        public final float speedMul;
        public final int primaryColor;
        public final int glowColor;
        public final boolean isPowerUp;
        public final boolean isHazard;

        ItemType(String displayName, int points, int coinReward, int baseWeight,
                 float speedMul, int primaryColor, int glowColor,
                 boolean isPowerUp, boolean isHazard) {
            this.displayName = displayName;
            this.points = points;
            this.coinReward = coinReward;
            this.baseWeight = baseWeight;
            this.speedMul = speedMul;
            this.primaryColor = primaryColor;
            this.glowColor = glowColor;
            this.isPowerUp = isPowerUp;
            this.isHazard = isHazard;
        }
    }

    public static final class FallingItem {
        public ItemType type;
        public float x;
        public float y;
        public float vx;
        public float vy;
        public float radius;
        public float rotation;
        public float rotSpeed;
        public float shimmerPhase;
        public float wobblePhase;
        public boolean magnetized;
    }

    public static final class Particle {
        public float x;
        public float y;
        public float vx;
        public float vy;
        public float size;
        public int color;
        public float life;
        public float maxLife;
        public boolean isStar;
        public boolean isConfetti;
        public float rotation;
        public float rotSpeed;
        public float gravity;
    }

    public static final class FloatingText {
        public float x;
        public float y;
        public String text;
        public int color;
        public float life;
        public float maxLife;
        public float scale;
    }

    public static final class Cloud {
        public float x;
        public float y;
        public float scale;
        public float speed;
    }

    public static final class Bird {
        public float x;
        public float y;
        public float speed;
        public float wingPhase;
        public float scale;
    }

    public static final class Firefly {
        public float x;
        public float y;
        public float phase;
        public float speedX;
        public float speedY;
    }

    public static final class Star {
        public float xNorm;
        public float yNorm;
        public float size;
        public float twinklePhase;
    }

    public static final class GrassBlade {
        public float xNorm;
        public float height;
        public float phase;
        public boolean hasFlower;
        public int flowerColor;
    }

    public static final class PlayerState {
        public float x;
        public float y;
        public float targetX;
        public float vx;
        public float facing = 1f;
        public float walkCycle = 0f;
        public float catchAnim = 0f;
        public float hurtAnim = 0f;
        public float blinkTimer = 2.4f;
        public float blinkDuration = 0f;
        public float dustTimer = 0f;
        public boolean isMoving = false;
        public int basketGemCount = 0;

        // Active power-ups
        public float magnetTimer = 0f;
        public boolean shieldActive = false;
        public float shieldBreakAnim = 0f;
        public float slowMoTimer = 0f;
        public float feverGlow = 0f;

        // Eye gaze towards nearest treasure
        public float gazeX = 0f;
        public float gazeY = -1f;
    }

    public enum MissionKind {
        CATCH_ANY("Catch %d Treasures", 20, 35, 30),
        CATCH_DIAMONDS("Catch %d Diamonds", 5, 10, 45),
        CATCH_CROWNS("Catch %d Crowns", 3, 6, 55),
        REACH_COMBO("Reach x%d Combo", 5, 10, 40),
        SCORE_SINGLE("Score %d in One Game", 800, 1800, 50),
        COLLECT_POWERUPS("Grab %d Power-Ups", 2, 4, 45);

        public final String titleTemplate;
        public final int minTarget;
        public final int maxTarget;
        public final int coinReward;

        MissionKind(String titleTemplate, int minTarget, int maxTarget, int coinReward) {
            this.titleTemplate = titleTemplate;
            this.minTarget = minTarget;
            this.maxTarget = maxTarget;
            this.coinReward = coinReward;
        }
    }

    public static final class Mission {
        public int slot;
        public MissionKind kind;
        public int target;
        public int progress;
        public int reward;

        public Mission(int slot, MissionKind kind, int target, int progress, int reward) {
            this.slot = slot;
            this.kind = kind;
            this.target = target;
            this.progress = progress;
            this.reward = reward;
        }

        public String getTitle() {
            return String.format(kind.titleTemplate, target);
        }

        public boolean isCompleted() {
            return progress >= target;
        }

        public float getFraction() {
            return Math.min(1f, (float) progress / Math.max(1, target));
        }
    }

    public static final class StudentRank {
        public final String title;
        public final int minCaught;
        public final int nextCaught;
        public final int badgeColor;

        public StudentRank(String title, int minCaught, int nextCaught, int badgeColor) {
            this.title = title;
            this.minCaught = minCaught;
            this.nextCaught = nextCaught;
            this.badgeColor = badgeColor;
        }

        public static StudentRank fromTotalCaught(int totalCaught) {
            if (totalCaught < 25) return new StudentRank("Rookie Catcher", 0, 25, 0xFF38BDF8);
            if (totalCaught < 75) return new StudentRank("Gem Hunter", 25, 75, 0xFF22C55E);
            if (totalCaught < 160) return new StudentRank("Treasure Scout", 75, 160, 0xFFF59E0B);
            if (totalCaught < 300) return new StudentRank("Diamond Master", 160, 300, 0xFF0EA5E9);
            if (totalCaught < 550) return new StudentRank("Royal Legend", 300, 550, 0xFFA855F7);
            return new StudentRank("Grand Champion", 550, 550, 0xFFFACC15);
        }

        public float progressFraction(int totalCaught) {
            if (nextCaught <= minCaught) return 1f;
            return Math.max(0f, Math.min(1f, (float) (totalCaught - minCaught) / (nextCaught - minCaught)));
        }
    }

    public static int lerpColor(int a, int b, float t) {
        t = Math.max(0f, Math.min(1f, t));
        int aA = Color.alpha(a), rA = Color.red(a), gA = Color.green(a), bA = Color.blue(a);
        int aB = Color.alpha(b), rB = Color.red(b), gB = Color.green(b), bB = Color.blue(b);
        return Color.argb(
                Math.round(aA + (aB - aA) * t),
                Math.round(rA + (rB - rA) * t),
                Math.round(gA + (gB - gA) * t),
                Math.round(bA + (bB - bA) * t)
        );
    }

    private GameModels() {}
}
