package com.rashidzada.treasurecatcher;

import android.content.Context;
import android.graphics.Canvas;
import android.os.Build;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.view.MotionEvent;
import android.view.SurfaceHolder;
import android.view.SurfaceView;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * High-FPS dedicated SurfaceView game engine for Treasure Catcher.
 * Handles touch dragging, multi-touch arcade buttons, power-ups, Fever Mode,
 * adaptive difficulty, student missions, particles, and smooth 60fps rendering.
 */
public final class GameView extends SurfaceView implements SurfaceHolder.Callback, Runnable {

    public interface HostCallbacks {
        void openDeveloperDialer(String phone);
        void copyDeveloperPhone(String phone);
        void closeGame();
    }

    private final HostCallbacks callbacks;
    private final GameStorage storage;
    private final SoundEngine soundEngine;
    private final WorldRenderer worldRenderer;
    private final UiOverlayRenderer uiRenderer;
    private final Vibrator vibrator;
    private final Random random = new Random();
    private final float dp;

    // Render Thread State
    private Thread gameThread;
    private volatile boolean running = false;
    private volatile boolean surfaceReady = false;
    private final Object stateLock = new Object();

    // Dimensions
    private float viewW = 1080f;
    private float viewH = 1920f;
    private float unitScale = 1f;

    // Game State
    private GameModels.ScreenState screenState = GameModels.ScreenState.HOME;
    private GameModels.ModalType activeModal = GameModels.ModalType.NONE;
    private GameModels.ScreenState modalReturnScreen = GameModels.ScreenState.HOME;

    private final GameModels.PlayerState player = new GameModels.PlayerState();
    private final UiOverlayRenderer.HudSnapshot hud = new UiOverlayRenderer.HudSnapshot();
    private GameModels.Mission[] missions;

    private final List<GameModels.FallingItem> fallingItems = new ArrayList<>();
    private final List<GameModels.Particle> particles = new ArrayList<>();
    private final List<GameModels.FloatingText> floatingTexts = new ArrayList<>();
    private final List<GameModels.Cloud> clouds = new ArrayList<>();
    private final List<GameModels.Bird> birds = new ArrayList<>();
    private final List<GameModels.Star> stars = new ArrayList<>();
    private final List<GameModels.Firefly> fireflies = new ArrayList<>();
    private final List<GameModels.GrassBlade> grassBlades = new ArrayList<>();

    // Timing & World Atmosphere
    private float elapsedTime = 0f;
    private float themePos = 0f;
    private float targetThemePos = 0f;
    private float spawnTimer = 0.4f;
    private float shakeTimer = 0f;

    // Touch Input State
    private int dragPointerId = -1;
    private int leftBtnPointerId = -1;
    private int rightBtnPointerId = -1;
    private boolean pointerDragActive = false;

    public GameView(Context context, HostCallbacks callbacks) {
        super(context);
        this.callbacks = callbacks;
        this.dp = context.getResources().getDisplayMetrics().density;
        this.storage = new GameStorage(context);
        this.soundEngine = new SoundEngine();
        this.worldRenderer = new WorldRenderer();
        this.uiRenderer = new UiOverlayRenderer();
        this.vibrator = (Vibrator) context.getSystemService(Context.VIBRATOR_SERVICE);

        soundEngine.setSfxEnabled(storage.isSoundFxEnabled());
        soundEngine.setMusicEnabled(storage.isMusicEnabled());
        missions = storage.getMissions();
        hud.bestScore = storage.getBestScore();

        getHolder().addCallback(this);
        setFocusable(true);
        initScenery();
    }

    private void initScenery() {
        clouds.clear();
        for (int i = 0; i < 4; i++) {
            GameModels.Cloud cl = new GameModels.Cloud();
            cl.x = i * 260f;
            cl.y = 140f + (i % 3) * 85f;
            cl.scale = 0.85f + (i % 3) * 0.22f;
            cl.speed = 14f + i * 5f;
            clouds.add(cl);
        }

        birds.clear();
        for (int i = 0; i < 3; i++) {
            GameModels.Bird b = new GameModels.Bird();
            b.x = 120f + i * 320f;
            b.y = 220f + i * 65f;
            b.speed = 42f + i * 12f;
            b.wingPhase = i * 1.8f;
            b.scale = 0.85f + (i % 2) * 0.25f;
            birds.add(b);
        }

        stars.clear();
        for (int i = 0; i < 38; i++) {
            GameModels.Star s = new GameModels.Star();
            s.xNorm = random.nextFloat();
            s.yNorm = 0.04f + random.nextFloat() * 0.90f;
            s.size = 1.4f + random.nextFloat() * 2.2f;
            s.twinklePhase = random.nextFloat() * 6.28f;
            stars.add(s);
        }

        fireflies.clear();
        for (int i = 0; i < 12; i++) {
            GameModels.Firefly f = new GameModels.Firefly();
            f.x = random.nextFloat() * 900f;
            f.y = 600f + random.nextFloat() * 400f;
            f.phase = random.nextFloat() * 6.28f;
            f.speedX = (random.nextFloat() - 0.5f) * 32f;
            f.speedY = (random.nextFloat() - 0.5f) * 20f;
            fireflies.add(f);
        }

        grassBlades.clear();
        int[] flowerColors = {0xFFFEF08A, 0xFFF472B6, 0xFFFFFFFF, 0xFF38BDF8, 0xFFFB923C};
        for (int i = 0; i < 34; i++) {
            GameModels.GrassBlade gb = new GameModels.GrassBlade();
            gb.xNorm = (i + 0.3f + random.nextFloat() * 0.4f) / 34f;
            gb.height = 12f + random.nextFloat() * 14f;
            gb.phase = random.nextFloat() * 6.28f;
            gb.hasFlower = (i % 5 == 2);
            gb.flowerColor = flowerColors[i % flowerColors.length];
            grassBlades.add(gb);
        }
    }

    // =========================================================================
    // SURFACE & LIFECYCLE
    // =========================================================================

    @Override
    public void surfaceCreated(SurfaceHolder holder) {
        surfaceReady = true;
        startLoop();
    }

    @Override
    public void surfaceChanged(SurfaceHolder holder, int format, int width, int height) {
        synchronized (stateLock) {
            viewW = Math.max(1, width);
            viewH = Math.max(1, height);
            unitScale = Math.min(viewW / 340f, viewH / 640f);
            float groundY = viewH * 0.80f;
            player.y = groundY - 12f * unitScale;
            if (player.x <= 0f || player.x > viewW) {
                player.x = viewW * 0.5f;
                player.targetX = player.x;
            }
            for (GameModels.Cloud cl : clouds) {
                cl.y = viewH * (0.12f + (clouds.indexOf(cl) % 3) * 0.08f);
            }
            for (GameModels.Firefly f : fireflies) {
                f.x = random.nextFloat() * viewW;
                f.y = groundY - viewH * 0.25f + random.nextFloat() * (viewH * 0.28f);
            }
        }
    }

    @Override
    public void surfaceDestroyed(SurfaceHolder holder) {
        surfaceReady = false;
        stopLoop();
    }

    public void onHostResume() {
        if (surfaceReady) {
            startLoop();
        }
        if (screenState == GameModels.ScreenState.PLAYING) {
            soundEngine.setGameplayMusicActive(true);
        }
    }

    public void onHostPause() {
        synchronized (stateLock) {
            if (screenState == GameModels.ScreenState.PLAYING) {
                screenState = GameModels.ScreenState.PAUSED;
                clearControlPointers();
            }
        }
        soundEngine.setGameplayMusicActive(false);
        stopLoop();
    }

    public void onHostDestroy() {
        stopLoop();
        soundEngine.release();
    }

    public boolean handleBackPress() {
        synchronized (stateLock) {
            if (activeModal != GameModels.ModalType.NONE) {
                activeModal = GameModels.ModalType.NONE;
                screenState = modalReturnScreen;
                soundEngine.playClick();
                return true;
            }
            if (screenState == GameModels.ScreenState.PLAYING) {
                screenState = GameModels.ScreenState.PAUSED;
                soundEngine.setGameplayMusicActive(false);
                soundEngine.playClick();
                return true;
            }
            if (screenState == GameModels.ScreenState.PAUSED) {
                screenState = GameModels.ScreenState.PLAYING;
                soundEngine.setGameplayMusicActive(true);
                soundEngine.playClick();
                return true;
            }
            if (screenState == GameModels.ScreenState.GAME_OVER) {
                screenState = GameModels.ScreenState.HOME;
                soundEngine.playClick();
                return true;
            }
        }
        return false;
    }

    private void startLoop() {
        if (running) return;
        running = true;
        gameThread = new Thread(this, "TreasureCatcherLoop");
        gameThread.start();
    }

    private void stopLoop() {
        running = false;
        if (gameThread != null) {
            try {
                gameThread.join(400);
            } catch (InterruptedException ignored) {}
            gameThread = null;
        }
    }

    @Override
    public void run() {
        long lastNano = System.nanoTime();
        while (running) {
            long now = System.nanoTime();
            float dt = Math.min(0.05f, Math.max(0.001f, (now - lastNano) / 1_000_000_000f));
            lastNano = now;

            synchronized (stateLock) {
                update(dt);
            }

            Canvas canvas = null;
            SurfaceHolder holder = getHolder();
            try {
                canvas = holder.lockCanvas();
                if (canvas != null) {
                    synchronized (stateLock) {
                        render(canvas);
                    }
                }
            } catch (Throwable ignored) {
            } finally {
                if (canvas != null) {
                    try {
                        holder.unlockCanvasAndPost(canvas);
                    } catch (Throwable ignored) {}
                }
            }

            long frameMs = (System.nanoTime() - now) / 1_000_000L;
            if (frameMs < 15L) {
                try {
                    Thread.sleep(15L - frameMs);
                } catch (InterruptedException ignored) {}
            }
        }
    }

    // =========================================================================
    // GAME START & LOGIC UPDATE
    // =========================================================================

    private void startNewGame() {
        fallingItems.clear();
        particles.clear();
        floatingTexts.clear();
        clearControlPointers();

        hud.score = 0;
        hud.bestScore = storage.getBestScore();
        hud.lives = 3;
        hud.level = 1;
        hud.combo = 0;
        hud.sessionCoins = 0;
        hud.sessionCaught = 0;
        hud.sessionMaxCombo = 0;
        hud.feverActive = false;
        hud.isNewBest = false;
        hud.magnetTimer = 0f;
        hud.shieldActive = false;
        hud.slowMoTimer = 0f;
        hud.levelBannerText = "LEVEL 1 • SUNNY MEADOW";
        hud.levelBannerTimer = 2.0f;

        player.x = viewW * 0.5f;
        player.targetX = player.x;
        player.vx = 0f;
        player.facing = 1f;
        player.catchAnim = 0f;
        player.hurtAnim = 0f;
        player.basketGemCount = 0;
        player.magnetTimer = 0f;
        player.shieldActive = false;
        player.slowMoTimer = 0f;
        player.feverGlow = 0f;

        targetThemePos = 0f;
        spawnTimer = 0.35f;
        shakeTimer = 0f;
        activeModal = GameModels.ModalType.NONE;
        screenState = GameModels.ScreenState.PLAYING;
        soundEngine.setGameplayMusicActive(true);
    }

    private void triggerGameOver() {
        screenState = GameModels.ScreenState.GAME_OVER;
        clearControlPointers();
        soundEngine.setGameplayMusicActive(false);

        GameModels.Difficulty diff = storage.getDifficulty();
        hud.isNewBest = storage.recordScore(hud.score, diff);
        hud.bestScore = storage.getBestScore();
        storage.addCoins(hud.sessionCoins);
        storage.addTotalCaught(hud.sessionCaught);
        storage.updateBestCombo(hud.sessionMaxCombo);

        if (hud.isNewBest && hud.score > 0) {
            soundEngine.playLevelUp();
            spawnConfettiBurst(viewW * 0.5f, viewH * 0.32f, 44);
        } else {
            soundEngine.playGameOver();
        }
    }

    private void update(float dt) {
        elapsedTime += dt;

        // Smooth sky atmosphere interpolation
        themePos += (targetThemePos - themePos) * Math.min(1f, dt * 1.4f);

        // Ambient scenery updates (always alive!)
        updateScenery(dt);

        // Boy eye blinking
        player.blinkTimer -= dt;
        if (player.blinkTimer <= 0f) {
            player.blinkDuration = 0.13f;
            player.blinkTimer = 2.4f + random.nextFloat() * 2.8f;
        }
        if (player.blinkDuration > 0f) {
            player.blinkDuration = Math.max(0f, player.blinkDuration - dt);
        }

        // Particles & floating texts keep animating even on Home/GameOver for confetti!
        updateParticlesAndTexts(dt);

        if (screenState == GameModels.ScreenState.HOME) {
            // Boy stands cheerfully near lower center waving hello
            float desiredX = viewW * 0.5f;
            player.x += (desiredX - player.x) * Math.min(1f, dt * 6f);
            player.vx = 0f;
            player.isMoving = false;
            player.facing = 1f;
            player.gazeX = 0f;
            player.gazeY = -0.3f;
            targetThemePos = (elapsedTime * 0.04f) % 4f;
            return;
        }

        if (screenState != GameModels.ScreenState.PLAYING) {
            return;
        }

        // ---- ACTIVE GAMEPLAY UPDATE ----
        GameModels.Difficulty diff = storage.getDifficulty();

        // Update timers
        if (shakeTimer > 0f) shakeTimer = Math.max(0f, shakeTimer - dt);
        if (hud.levelBannerTimer > 0f) hud.levelBannerTimer = Math.max(0f, hud.levelBannerTimer - dt);
        if (hud.missionToastTimer > 0f) hud.missionToastTimer = Math.max(0f, hud.missionToastTimer - dt);
        if (player.catchAnim > 0f) player.catchAnim = Math.max(0f, player.catchAnim - dt * 3.1f);
        if (player.hurtAnim > 0f) player.hurtAnim = Math.max(0f, player.hurtAnim - dt * 2.2f);

        if (player.magnetTimer > 0f) {
            player.magnetTimer = Math.max(0f, player.magnetTimer - dt);
        }
        if (player.slowMoTimer > 0f) {
            player.slowMoTimer = Math.max(0f, player.slowMoTimer - dt);
        }
        hud.magnetTimer = player.magnetTimer;
        hud.shieldActive = player.shieldActive;
        hud.slowMoTimer = player.slowMoTimer;

        float targetFever = hud.feverActive ? 1f : 0f;
        player.feverGlow += (targetFever - player.feverGlow) * Math.min(1f, dt * 5f);

        // Player Movement (Arrow buttons OR smooth finger drag)
        float oldX = player.x;
        float moveSpeed = viewW * 1.15f;
        boolean moved = false;

        if (leftBtnPointerId != -1 && rightBtnPointerId == -1) {
            player.x -= moveSpeed * dt;
            player.facing = -1f;
            moved = true;
        } else if (rightBtnPointerId != -1 && leftBtnPointerId == -1) {
            player.x += moveSpeed * dt;
            player.facing = 1f;
            moved = true;
        } else if (pointerDragActive) {
            float dx = player.targetX - player.x;
            if (Math.abs(dx) > 2.5f) {
                player.x += dx * Math.min(1f, dt * 18f);
                player.facing = dx >= 0 ? 1f : -1f;
                moved = true;
            }
        }

        float margin = 40f * unitScale;
        player.x = Math.max(margin, Math.min(viewW - margin, player.x));
        player.vx = (player.x - oldX) / Math.max(0.001f, dt);
        player.isMoving = moved && Math.abs(player.vx) > 20f;

        if (player.isMoving) {
            player.walkCycle += dt * 18f;
            player.dustTimer -= dt;
            if (player.dustTimer <= 0f) {
                player.dustTimer = 0.08f;
                spawnDustPuff(player.x - player.facing * 12f * unitScale, player.y + 42f * unitScale);
            }
        }

        // Level progression & dynamic sky biome change
        int newLevel = 1 + (hud.score / 550);
        if (newLevel > hud.level) {
            hud.level = newLevel;
            int biome = ((hud.level - 1) / 2) % 4;
            targetThemePos = biome;
            String[] biomeNames = {"SUNNY MEADOW", "GOLDEN SUNSET", "STARRY NIGHT", "MAGIC AURORA"};
            hud.levelBannerText = "LEVEL " + hud.level + " • " + biomeNames[biome];
            hud.levelBannerTimer = 2.3f;
            soundEngine.playLevelUp();
            spawnConfettiBurst(viewW * 0.5f, viewH * 0.25f, 22);
        }

        // Spawn Falling Treasures / Power-ups / Bombs
        float timeScale = (player.slowMoTimer > 0f) ? 0.52f : 1.0f;
        spawnTimer -= dt * timeScale;
        if (spawnTimer <= 0f) {
            spawnFallingItem(diff);
            float baseInterval = 0.94f - hud.level * 0.052f;
            if (diff == GameModels.Difficulty.EASY) baseInterval += 0.14f;
            else if (diff == GameModels.Difficulty.PRO) baseInterval -= 0.10f;
            if (hud.feverActive) baseInterval *= 0.82f;
            spawnTimer = Math.max(0.28f, baseInterval);
        }

        // Update Falling Items & Collisions
        float basketHalfW = 44f * unitScale * diff.basketScale;
        float basketTop = player.y - 22f * unitScale;
        float basketBottom = player.y + 22f * unitScale;

        GameModels.FallingItem nearestTreasure = null;
        float nearestDistSq = Float.MAX_VALUE;

        for (int i = fallingItems.size() - 1; i >= 0; i--) {
            GameModels.FallingItem item = fallingItems.get(i);

            // Magnet attraction for non-bomb items!
            if (player.magnetTimer > 0f && !item.type.isHazard) {
                float dx = player.x - item.x;
                float dy = (player.y - 8f * unitScale) - item.y;
                float dist = (float) Math.hypot(dx, dy);
                if (dist < viewW * 0.55f && dist > 1f) {
                    float pull = 780f * unitScale * dt;
                    item.x += (dx / dist) * pull;
                    item.y += (dy / dist) * pull;
                    item.magnetized = true;
                }
            }

            item.y += item.vy * dt * timeScale;
            item.x += item.vx * dt * timeScale;
            item.rotation += item.rotSpeed * dt;

            // Keep gentle horizontal bounce off walls
            if (item.x < item.radius + 8f) {
                item.x = item.radius + 8f;
                item.vx = Math.abs(item.vx);
            } else if (item.x > viewW - item.radius - 8f) {
                item.x = viewW - item.radius - 8f;
                item.vx = -Math.abs(item.vx);
            }

            // Track nearest treasure for expressive eye gaze
            if (!item.type.isHazard && item.y < player.y) {
                float dx = item.x - player.x;
                float dy = item.y - player.y;
                float d2 = dx * dx + dy * dy;
                if (d2 < nearestDistSq) {
                    nearestDistSq = d2;
                    nearestTreasure = item;
                }
            }

            // Basket collision test
            boolean hitX = Math.abs(item.x - player.x) < (basketHalfW + item.radius * 0.62f);
            boolean hitY = (item.y + item.radius > basketTop) && (item.y - item.radius < basketBottom);

            if (hitX && hitY) {
                handleItemCaught(item, diff);
                fallingItems.remove(i);
                continue;
            }

            // Fell below screen
            if (item.y > viewH + item.radius * 2f) {
                if (!item.type.isHazard && !item.type.isPowerUp) {
                    // Missed a treasure resets combo & fever
                    hud.combo = 0;
                    hud.feverActive = false;
                }
                fallingItems.remove(i);
            }
        }

        // Update boy's eyes to look up at nearest falling gem!
        if (nearestTreasure != null) {
            float dx = nearestTreasure.x - player.x;
            float dy = nearestTreasure.y - (player.y - 30f * unitScale);
            float len = Math.max(1f, (float) Math.hypot(dx, dy));
            player.gazeX = dx / len;
            player.gazeY = dy / len;
        } else {
            player.gazeX *= 0.9f;
            player.gazeY = -0.5f;
        }
    }

    private void handleItemCaught(GameModels.FallingItem item, GameModels.Difficulty diff) {
        if (item.type == GameModels.ItemType.BOMB) {
            if (player.shieldActive) {
                // Shield heroically blocks the bomb!
                player.shieldActive = false;
                soundEngine.playShieldBounce();
                vibrateMs(45);
                spawnSparkBurst(item.x, item.y, 0xFF06B6D4, 22, true);
                addFloatingText(item.x, item.y - 14f * dp, "SHIELD SAVED!", 0xFF67E8F9, 1.15f);
            } else {
                hud.lives = Math.max(0, hud.lives - 1);
                hud.combo = 0;
                hud.feverActive = false;
                player.hurtAnim = 1.0f;
                shakeTimer = 0.28f;
                soundEngine.playBomb();
                vibrateMs(130);
                spawnSparkBurst(item.x, item.y, 0xFFEF4444, 26, false);
                addFloatingText(item.x, item.y - 14f * dp, "BOOM! -1 LIFE", 0xFFEF4444, 1.2f);
                if (hud.lives <= 0) {
                    triggerGameOver();
                }
            }
            return;
        }

        if (item.type.isPowerUp) {
            player.catchAnim = 1f;
            soundEngine.playPowerUp();
            vibrateMs(35);
            spawnSparkBurst(item.x, item.y, item.type.primaryColor, 20, true);
            if (item.type == GameModels.ItemType.MAGNET) {
                player.magnetTimer = 7.0f;
                addFloatingText(item.x, item.y - 14f * dp, "MAGNET ON!", 0xFFF472B6, 1.15f);
            } else if (item.type == GameModels.ItemType.SHIELD) {
                player.shieldActive = true;
                addFloatingText(item.x, item.y - 14f * dp, "BUBBLE SHIELD!", 0xFF22D3EE, 1.15f);
            } else if (item.type == GameModels.ItemType.EXTRA_HEART) {
                if (hud.lives < hud.maxLives) {
                    hud.lives++;
                    addFloatingText(item.x, item.y - 14f * dp, "+1 EXTRA LIFE!", 0xFFFB7185, 1.2f);
                } else {
                    hud.score += 150;
                    addFloatingText(item.x, item.y - 14f * dp, "FULL LIFE +150!", 0xFFFDE047, 1.15f);
                }
            } else if (item.type == GameModels.ItemType.SLOW_MO) {
                player.slowMoTimer = 5.5f;
                addFloatingText(item.x, item.y - 14f * dp, "SLOW MOTION!", 0xFFC4B5FD, 1.15f);
            }
            updateMissionsOnEvent(item.type, hud.combo, hud.score);
            return;
        }

        // Standard / Rare Treasure Caught!
        hud.combo++;
        hud.sessionCaught++;
        player.basketGemCount = Math.min(7, player.basketGemCount + 1);
        if (hud.combo > hud.sessionMaxCombo) {
            hud.sessionMaxCombo = hud.combo;
        }

        if (hud.combo == 10 && !hud.feverActive) {
            hud.feverActive = true;
            hud.levelBannerText = "FEVER MODE! DOUBLE POINTS!";
            hud.levelBannerTimer = 1.8f;
            soundEngine.playLevelUp();
            spawnConfettiBurst(player.x, player.y - 40f * dp, 24);
        }

        int cappedCombo = Math.min(hud.combo, 5);
        float comboMul = hud.combo >= 2 ? (1f + (cappedCombo - 1) * 0.25f) : 1f;
        float feverMul = hud.feverActive ? 2.0f : 1.0f;
        int earnedPoints = Math.round(item.type.points * comboMul * feverMul * diff.scoreMul);
        int earnedCoins = item.type.coinReward + (hud.feverActive ? 2 : 0);

        hud.score += earnedPoints;
        hud.sessionCoins += earnedCoins;
        player.catchAnim = 1.0f;

        if (item.type == GameModels.ItemType.CROWN || item.type == GameModels.ItemType.TREASURE_CHEST) {
            soundEngine.playCrown();
            vibrateMs(40);
            spawnSparkBurst(item.x, item.y, item.type.primaryColor, 26, true);
        } else {
            soundEngine.playCatch(hud.combo);
            vibrateMs(18);
            spawnSparkBurst(item.x, item.y, item.type.primaryColor, 16, hud.combo >= 3);
        }

        String label = "+" + earnedPoints + (hud.feverActive ? " ★" : (hud.combo >= 3 ? " x" + cappedCombo : ""));
        addFloatingText(item.x, item.y - 14f * dp, label, item.type.glowColor,
                item.type.points >= 150 ? 1.25f : 1.0f);

        updateMissionsOnEvent(item.type, hud.combo, hud.score);
    }

    private void updateMissionsOnEvent(GameModels.ItemType type, int combo, int currentScore) {
        if (missions == null) return;
        for (int i = 0; i < missions.length; i++) {
            GameModels.Mission m = missions[i];
            boolean changed = false;
            switch (m.kind) {
                case CATCH_ANY:
                    if (!type.isHazard && !type.isPowerUp) {
                        m.progress++;
                        changed = true;
                    }
                    break;
                case CATCH_DIAMONDS:
                    if (type == GameModels.ItemType.DIAMOND) {
                        m.progress++;
                        changed = true;
                    }
                    break;
                case CATCH_CROWNS:
                    if (type == GameModels.ItemType.CROWN) {
                        m.progress++;
                        changed = true;
                    }
                    break;
                case REACH_COMBO:
                    if (combo > m.progress) {
                        m.progress = combo;
                        changed = true;
                    }
                    break;
                case SCORE_SINGLE:
                    if (currentScore > m.progress) {
                        m.progress = currentScore;
                        changed = true;
                    }
                    break;
                case COLLECT_POWERUPS:
                    if (type.isPowerUp) {
                        m.progress++;
                        changed = true;
                    }
                    break;
            }
            if (changed) {
                if (m.isCompleted()) {
                    storage.addCoins(m.reward);
                    hud.missionToastText = "MISSION DONE! +" + m.reward + " COINS!";
                    hud.missionToastTimer = 2.6f;
                    soundEngine.playLevelUp();
                    spawnConfettiBurst(viewW * 0.5f, viewH * 0.22f, 20);
                    missions[i] = storage.replaceMission(i, missions);
                } else {
                    storage.saveMission(m);
                }
            }
        }
    }

    private void spawnFallingItem(GameModels.Difficulty diff) {
        GameModels.ItemType picked = pickWeightedItem(diff);
        float radius = 21f * unitScale;
        if (picked == GameModels.ItemType.CROWN || picked == GameModels.ItemType.TREASURE_CHEST) {
            radius = 23f * unitScale;
        }
        float margin = radius + 16f * dp;
        float x = margin + random.nextFloat() * Math.max(20f, viewW - margin * 2f);
        float baseSpeed = (viewH * 0.25f + hud.level * viewH * 0.025f + random.nextFloat() * viewH * 0.06f) * diff.speedMul;

        GameModels.FallingItem item = new GameModels.FallingItem();
        item.type = picked;
        item.x = x;
        item.y = -radius * 1.6f;
        item.vy = baseSpeed * picked.speedMul;
        item.vx = (hud.level >= 3 && !picked.isHazard) ? (random.nextFloat() - 0.5f) * viewW * 0.10f : 0f;
        item.radius = radius;
        item.rotation = (random.nextFloat() - 0.5f) * 0.5f;
        item.rotSpeed = picked == GameModels.ItemType.GOLD_COIN ? 0f : (random.nextFloat() - 0.5f) * 2.2f;
        item.shimmerPhase = random.nextFloat() * 6.28f;
        fallingItems.add(item);
    }

    private GameModels.ItemType pickWeightedItem(GameModels.Difficulty diff) {
        GameModels.ItemType[] vals = GameModels.ItemType.values();
        int total = 0;
        int[] weights = new int[vals.length];
        for (int i = 0; i < vals.length; i++) {
            GameModels.ItemType t = vals[i];
            int w = t.baseWeight;
            if (t == GameModels.ItemType.BOMB) {
                w = diff.bombWeight + Math.min(8, hud.level);
                if (hud.feverActive) w = Math.max(3, w / 2); // Fever is joyful & forgiving!
            } else if (t == GameModels.ItemType.EXTRA_HEART && hud.lives >= hud.maxLives) {
                w = 1; // Rare bonus when full health
            } else if (t == GameModels.ItemType.SHIELD && player.shieldActive) {
                w = 0;
            }
            weights[i] = w;
            total += w;
        }
        int roll = random.nextInt(Math.max(1, total));
        for (int i = 0; i < vals.length; i++) {
            roll -= weights[i];
            if (roll < 0) return vals[i];
        }
        return GameModels.ItemType.GOLD_COIN;
    }

    private void updateScenery(float dt) {
        for (int i = 0; i < clouds.size(); i++) {
            GameModels.Cloud cl = clouds.get(i);
            cl.x += cl.speed * dt * (viewW / 420f);
            if (cl.x > viewW + 110f * dp) cl.x = -110f * dp;
        }
        for (int i = 0; i < birds.size(); i++) {
            GameModels.Bird b = birds.get(i);
            b.x += b.speed * dt * (viewW / 420f);
            b.wingPhase += dt * 9f;
            if (b.x > viewW + 60f * dp) {
                b.x = -60f * dp;
                b.y = viewH * (0.14f + random.nextFloat() * 0.25f);
            }
        }
        float groundY = viewH * 0.80f;
        for (int i = 0; i < fireflies.size(); i++) {
            GameModels.Firefly f = fireflies.get(i);
            f.x += f.speedX * dt;
            f.y += (float) Math.sin(elapsedTime * 2f + f.phase) * 14f * dt;
            if (f.x < 0) f.x = viewW;
            if (f.x > viewW) f.x = 0;
            if (f.y < groundY - viewH * 0.28f) f.y = groundY - viewH * 0.28f;
            if (f.y > groundY + viewH * 0.05f) f.y = groundY + viewH * 0.05f;
        }
    }

    private void updateParticlesAndTexts(float dt) {
        for (int i = particles.size() - 1; i >= 0; i--) {
            GameModels.Particle p = particles.get(i);
            p.x += p.vx * dt;
            p.y += p.vy * dt;
            p.vy += p.gravity * dt;
            p.rotation += p.rotSpeed * dt;
            p.life -= dt;
            if (p.life <= 0f) particles.remove(i);
        }
        for (int i = floatingTexts.size() - 1; i >= 0; i--) {
            GameModels.FloatingText ft = floatingTexts.get(i);
            ft.y -= 62f * dp * dt;
            ft.life -= dt;
            if (ft.life <= 0f) floatingTexts.remove(i);
        }
    }

    private void spawnSparkBurst(float x, float y, int color, int count, boolean stars) {
        for (int i = 0; i < count; i++) {
            double ang = (Math.PI * 2.0 * i / count) + (random.nextDouble() - 0.5) * 0.4;
            float spd = (110f + random.nextFloat() * 210f) * dp;
            GameModels.Particle p = new GameModels.Particle();
            p.x = x;
            p.y = y;
            p.vx = (float) Math.cos(ang) * spd;
            p.vy = (float) Math.sin(ang) * spd - 60f * dp;
            p.size = (3.2f + random.nextFloat() * 4.5f) * dp;
            p.color = (i % 3 == 0) ? 0xFFFFFFFF : color;
            p.maxLife = 0.45f + random.nextFloat() * 0.35f;
            p.life = p.maxLife;
            p.isStar = stars && (i % 2 == 0);
            p.gravity = 380f * dp;
            particles.add(p);
        }
    }

    private void spawnConfettiBurst(float x, float y, int count) {
        int[] cols = {0xFFFACC15, 0xFF38BDF8, 0xFFF43F5E, 0xFF22C55E, 0xFFA855F7, 0xFFFB923C};
        for (int i = 0; i < count; i++) {
            double ang = random.nextDouble() * Math.PI * 2.0;
            float spd = (90f + random.nextFloat() * 240f) * dp;
            GameModels.Particle p = new GameModels.Particle();
            p.x = x;
            p.y = y;
            p.vx = (float) Math.cos(ang) * spd;
            p.vy = (float) Math.sin(ang) * spd - 140f * dp;
            p.size = (4.5f + random.nextFloat() * 4f) * dp;
            p.color = cols[i % cols.length];
            p.maxLife = 1.1f + random.nextFloat() * 0.7f;
            p.life = p.maxLife;
            p.isConfetti = true;
            p.rotation = random.nextFloat() * 360f;
            p.rotSpeed = (random.nextFloat() - 0.5f) * 420f;
            p.gravity = 290f * dp;
            particles.add(p);
        }
    }

    private void spawnDustPuff(float x, float y) {
        GameModels.Particle p = new GameModels.Particle();
        p.x = x;
        p.y = y;
        p.vx = (random.nextFloat() - 0.5f) * 35f * dp;
        p.vy = -(15f + random.nextFloat() * 25f) * dp;
        p.size = (4f + random.nextFloat() * 3.5f) * dp;
        p.color = 0xBBECFDF5;
        p.maxLife = 0.28f;
        p.life = p.maxLife;
        p.gravity = 0f;
        particles.add(p);
    }

    private void addFloatingText(float x, float y, String text, int color, float scale) {
        GameModels.FloatingText ft = new GameModels.FloatingText();
        ft.x = Math.max(54f * dp, Math.min(viewW - 54f * dp, x));
        ft.y = y;
        ft.text = text;
        ft.color = color;
        ft.maxLife = 0.92f;
        ft.life = ft.maxLife;
        ft.scale = scale;
        floatingTexts.add(ft);
    }

    private void vibrateMs(long ms) {
        if (!storage.isVibrationEnabled() || vibrator == null || !vibrator.hasVibrator()) return;
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator.vibrate(VibrationEffect.createOneShot(ms, VibrationEffect.DEFAULT_AMPLITUDE));
            } else {
                //noinspection deprecation
                vibrator.vibrate(ms);
            }
        } catch (Throwable ignored) {}
    }

    // =========================================================================
    // RENDERING
    // =========================================================================

    private void render(Canvas c) {
        uiRenderer.clearHitTargets();

        c.save();
        if (shakeTimer > 0f) {
            float sx = (random.nextFloat() - 0.5f) * 14f * dp;
            float sy = (random.nextFloat() - 0.5f) * 14f * dp;
            c.translate(sx, sy);
        }

        // 1. Living Sky, Mountains, Meadow & Flowers
        worldRenderer.drawWorld(c, viewW, viewH, elapsedTime, themePos,
                clouds, birds, stars, fireflies, grassBlades,
                hud.feverActive && screenState == GameModels.ScreenState.PLAYING,
                player.slowMoTimer > 0f && screenState == GameModels.ScreenState.PLAYING);

        // 2. Falling Treasures & Bombs
        for (int i = 0; i < fallingItems.size(); i++) {
            worldRenderer.drawFallingItem(c, fallingItems.get(i), elapsedTime);
        }

        // 3. Expressive Customizable Boy Character
        GameModels.Difficulty diff = storage.getDifficulty();
        worldRenderer.drawBoy(c, player, storage.getSelectedOutfit(), unitScale,
                diff.basketScale, elapsedTime, screenState == GameModels.ScreenState.HOME);

        // 4. Particles & Floating Score Popups
        worldRenderer.drawParticles(c, particles);
        worldRenderer.drawFloatingTexts(c, floatingTexts, dp);

        c.restore();

        // 5. Screen-specific UI Overlay
        hud.leftPressed = (leftBtnPointerId != -1);
        hud.rightPressed = (rightBtnPointerId != -1);

        if (activeModal != GameModels.ModalType.NONE) {
            if (modalReturnScreen == GameModels.ScreenState.HOME) {
                uiRenderer.drawHomeScreen(c, viewW, viewH, dp, elapsedTime, storage, worldRenderer);
                uiRenderer.clearHitTargets();
            }
            uiRenderer.drawModal(c, viewW, viewH, dp, elapsedTime, activeModal, storage, missions, worldRenderer);
        } else if (screenState == GameModels.ScreenState.HOME) {
            uiRenderer.drawHomeScreen(c, viewW, viewH, dp, elapsedTime, storage, worldRenderer);
        } else if (screenState == GameModels.ScreenState.PLAYING) {
            uiRenderer.drawGameplayHud(c, viewW, viewH, dp, elapsedTime, hud, storage, worldRenderer);
        } else if (screenState == GameModels.ScreenState.PAUSED) {
            uiRenderer.drawGameplayHud(c, viewW, viewH, dp, elapsedTime, hud, storage, worldRenderer);
            uiRenderer.clearHitTargets();
            uiRenderer.drawPauseOverlay(c, viewW, viewH, dp, storage);
        } else if (screenState == GameModels.ScreenState.GAME_OVER) {
            uiRenderer.drawGameOverOverlay(c, viewW, viewH, dp, elapsedTime, hud, storage, worldRenderer);
        }
    }

    // =========================================================================
    // TOUCH INPUT HANDLING
    // =========================================================================

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        int action = event.getActionMasked();
        int idx = event.getActionIndex();
        int pid = event.getPointerId(idx);
        float x = event.getX(idx);
        float y = event.getY(idx);

        synchronized (stateLock) {
            if (action == MotionEvent.ACTION_DOWN || action == MotionEvent.ACTION_POINTER_DOWN) {
                String hit = uiRenderer.hitTest(x, y);
                if (hit != null) {
                    if ("ctrl_left".equals(hit) && screenState == GameModels.ScreenState.PLAYING) {
                        leftBtnPointerId = pid;
                        pointerDragActive = false;
                        return true;
                    }
                    if ("ctrl_right".equals(hit) && screenState == GameModels.ScreenState.PLAYING) {
                        rightBtnPointerId = pid;
                        pointerDragActive = false;
                        return true;
                    }
                    handleUiButtonTap(hit);
                    return true;
                }

                // Direct drag anywhere on playfield during gameplay!
                if (screenState == GameModels.ScreenState.PLAYING && activeModal == GameModels.ModalType.NONE) {
                    dragPointerId = pid;
                    player.targetX = x;
                    pointerDragActive = true;
                }
            } else if (action == MotionEvent.ACTION_MOVE) {
                if (screenState == GameModels.ScreenState.PLAYING && activeModal == GameModels.ModalType.NONE && dragPointerId != -1) {
                    int pIdx = event.findPointerIndex(dragPointerId);
                    if (pIdx != -1) {
                        player.targetX = event.getX(pIdx);
                        pointerDragActive = true;
                    }
                }
            } else if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_POINTER_UP || action == MotionEvent.ACTION_CANCEL) {
                if (pid == leftBtnPointerId) leftBtnPointerId = -1;
                if (pid == rightBtnPointerId) rightBtnPointerId = -1;
                if (pid == dragPointerId) {
                    dragPointerId = -1;
                    pointerDragActive = false;
                }
                if (action == MotionEvent.ACTION_CANCEL) {
                    clearControlPointers();
                }
            }
        }
        return true;
    }

    private void clearControlPointers() {
        dragPointerId = -1;
        leftBtnPointerId = -1;
        rightBtnPointerId = -1;
        pointerDragActive = false;
    }

    private void handleUiButtonTap(String id) {
        soundEngine.playClick();

        if ("modal_close".equals(id)) {
            activeModal = GameModels.ModalType.NONE;
            screenState = modalReturnScreen;
            return;
        }

        // Home screen actions
        if ("home_play".equals(id) || "over_replay".equals(id) || "pause_restart".equals(id)) {
            startNewGame();
            return;
        }
        if ("home_shop".equals(id) || "over_shop".equals(id)) {
            modalReturnScreen = screenState;
            activeModal = GameModels.ModalType.SHOP;
            return;
        }
        if ("home_missions".equals(id)) {
            modalReturnScreen = GameModels.ScreenState.HOME;
            missions = storage.getMissions();
            activeModal = GameModels.ModalType.MISSIONS;
            return;
        }
        if ("home_guide".equals(id)) {
            modalReturnScreen = GameModels.ScreenState.HOME;
            activeModal = GameModels.ModalType.HOW_TO_PLAY;
            return;
        }
        if ("home_settings".equals(id)) {
            modalReturnScreen = GameModels.ScreenState.HOME;
            activeModal = GameModels.ModalType.SETTINGS;
            return;
        }
        if ("home_developer".equals(id)) {
            modalReturnScreen = GameModels.ScreenState.HOME;
            activeModal = GameModels.ModalType.DEVELOPER;
            return;
        }

        // Difficulty selection
        if (id.startsWith("diff_")) {
            String name = id.substring("diff_".length());
            try {
                storage.setDifficulty(GameModels.Difficulty.valueOf(name));
            } catch (IllegalArgumentException ignored) {}
            return;
        }

        // Gameplay HUD & Pause actions
        if ("hud_pause".equals(id)) {
            if (screenState == GameModels.ScreenState.PLAYING) {
                screenState = GameModels.ScreenState.PAUSED;
                clearControlPointers();
                soundEngine.setGameplayMusicActive(false);
            }
            return;
        }
        if ("hud_sound".equals(id) || "pause_sound".equals(id)) {
            boolean next = !storage.isSoundFxEnabled();
            storage.setSoundFxEnabled(next);
            soundEngine.setSfxEnabled(next);
            return;
        }
        if ("pause_resume".equals(id)) {
            screenState = GameModels.ScreenState.PLAYING;
            soundEngine.setGameplayMusicActive(true);
            return;
        }
        if ("pause_home".equals(id) || "over_home".equals(id)) {
            clearControlPointers();
            soundEngine.setGameplayMusicActive(false);
            screenState = GameModels.ScreenState.HOME;
            return;
        }
        if ("app_exit".equals(id)) {
            clearControlPointers();
            soundEngine.setGameplayMusicActive(false);
            if (callbacks != null) {
                callbacks.closeGame();
            }
            return;
        }

        // Outfit Shop actions
        if (id.startsWith("shop_outfit_")) {
            try {
                int outfitId = Integer.parseInt(id.substring("shop_outfit_".length()));
                if (outfitId >= 0 && outfitId < GameModels.OUTFITS.length) {
                    GameModels.Outfit o = GameModels.OUTFITS[outfitId];
                    if (storage.isOutfitUnlocked(outfitId)) {
                        storage.setSelectedOutfitId(outfitId);
                    } else if (storage.unlockOutfit(o)) {
                        soundEngine.playLevelUp();
                        spawnConfettiBurst(viewW * 0.5f, viewH * 0.45f, 30);
                    }
                }
            } catch (NumberFormatException ignored) {}
            return;
        }

        // Settings toggles
        if ("set_sfx".equals(id)) {
            boolean next = !storage.isSoundFxEnabled();
            storage.setSoundFxEnabled(next);
            soundEngine.setSfxEnabled(next);
            return;
        }
        if ("set_music".equals(id)) {
            boolean next = !storage.isMusicEnabled();
            storage.setMusicEnabled(next);
            soundEngine.setMusicEnabled(next);
            return;
        }
        if ("set_vib".equals(id)) {
            boolean next = !storage.isVibrationEnabled();
            storage.setVibrationEnabled(next);
            if (next) vibrateMs(30);
            return;
        }
        if ("set_arrows".equals(id)) {
            storage.setArrowButtonsEnabled(!storage.isArrowButtonsEnabled());
            return;
        }

        // Developer Contact Actions (Rashid Zada - 03470983567)
        if ("dev_call".equals(id)) {
            if (callbacks != null) callbacks.openDeveloperDialer(GameModels.DEV_PHONE);
            return;
        }
        if ("dev_copy".equals(id)) {
            if (callbacks != null) callbacks.copyDeveloperPhone(GameModels.DEV_PHONE);
        }
    }
}
