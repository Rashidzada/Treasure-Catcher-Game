package com.rashidzada.treasurecatcher;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.Random;

public final class GameStorage {

    private static final String PREFS_NAME = "treasure_catcher_rashid_v1";

    private static final String KEY_BEST_OVERALL = "best_overall";
    private static final String KEY_BEST_PREFIX = "best_diff_";
    private static final String KEY_COINS = "coins";
    private static final String KEY_TOTAL_CAUGHT = "total_caught";
    private static final String KEY_GAMES_PLAYED = "games_played";
    private static final String KEY_BEST_COMBO = "best_combo";
    private static final String KEY_OUTFITS_MASK = "outfits_mask";
    private static final String KEY_SELECTED_OUTFIT = "selected_outfit";
    private static final String KEY_DIFFICULTY = "difficulty";
    private static final String KEY_SOUND_FX = "sound_fx";
    private static final String KEY_MUSIC = "music";
    private static final String KEY_VIBRATION = "vibration";
    private static final String KEY_ARROW_BUTTONS = "arrow_buttons";

    private final SharedPreferences prefs;
    private final Random random = new Random();

    public GameStorage(Context context) {
        this.prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        ensureMissionsInitialized();
    }

    public int getBestScore() {
        return prefs.getInt(KEY_BEST_OVERALL, 0);
    }

    public int getBestScore(GameModels.Difficulty diff) {
        return prefs.getInt(KEY_BEST_PREFIX + diff.name(), 0);
    }

    public boolean recordScore(int score, GameModels.Difficulty diff) {
        boolean isNewBest = false;
        SharedPreferences.Editor ed = prefs.edit();
        if (score > getBestScore()) {
            ed.putInt(KEY_BEST_OVERALL, score);
            isNewBest = true;
        }
        if (score > getBestScore(diff)) {
            ed.putInt(KEY_BEST_PREFIX + diff.name(), score);
        }
        ed.putInt(KEY_GAMES_PLAYED, getGamesPlayed() + 1);
        ed.apply();
        return isNewBest;
    }

    public int getCoins() {
        return prefs.getInt(KEY_COINS, 0);
    }

    public void addCoins(int amount) {
        if (amount <= 0) return;
        prefs.edit().putInt(KEY_COINS, getCoins() + amount).apply();
    }

    public boolean spendCoins(int amount) {
        int current = getCoins();
        if (current < amount) return false;
        prefs.edit().putInt(KEY_COINS, current - amount).apply();
        return true;
    }

    public int getTotalCaught() {
        return prefs.getInt(KEY_TOTAL_CAUGHT, 0);
    }

    public void addTotalCaught(int delta) {
        if (delta <= 0) return;
        prefs.edit().putInt(KEY_TOTAL_CAUGHT, getTotalCaught() + delta).apply();
    }

    public int getGamesPlayed() {
        return prefs.getInt(KEY_GAMES_PLAYED, 0);
    }

    public int getBestCombo() {
        return prefs.getInt(KEY_BEST_COMBO, 0);
    }

    public void updateBestCombo(int combo) {
        if (combo > getBestCombo()) {
            prefs.edit().putInt(KEY_BEST_COMBO, combo).apply();
        }
    }

    public boolean isOutfitUnlocked(int outfitId) {
        if (outfitId == 0) return true;
        int mask = prefs.getInt(KEY_OUTFITS_MASK, 1);
        return (mask & (1 << outfitId)) != 0;
    }

    public boolean unlockOutfit(GameModels.Outfit outfit) {
        if (isOutfitUnlocked(outfit.id)) return true;
        if (!spendCoins(outfit.cost)) return false;
        int mask = prefs.getInt(KEY_OUTFITS_MASK, 1);
        mask |= (1 << outfit.id);
        prefs.edit().putInt(KEY_OUTFITS_MASK, mask).putInt(KEY_SELECTED_OUTFIT, outfit.id).apply();
        return true;
    }

    public int getSelectedOutfitId() {
        int id = prefs.getInt(KEY_SELECTED_OUTFIT, 0);
        if (id < 0 || id >= GameModels.OUTFITS.length || !isOutfitUnlocked(id)) return 0;
        return id;
    }

    public GameModels.Outfit getSelectedOutfit() {
        return GameModels.OUTFITS[getSelectedOutfitId()];
    }

    public void setSelectedOutfitId(int id) {
        if (id >= 0 && id < GameModels.OUTFITS.length && isOutfitUnlocked(id)) {
            prefs.edit().putInt(KEY_SELECTED_OUTFIT, id).apply();
        }
    }

    public GameModels.Difficulty getDifficulty() {
        int ord = prefs.getInt(KEY_DIFFICULTY, GameModels.Difficulty.NORMAL.ordinal());
        GameModels.Difficulty[] vals = GameModels.Difficulty.values();
        if (ord < 0 || ord >= vals.length) return GameModels.Difficulty.NORMAL;
        return vals[ord];
    }

    public void setDifficulty(GameModels.Difficulty diff) {
        prefs.edit().putInt(KEY_DIFFICULTY, diff.ordinal()).apply();
    }

    public boolean isSoundFxEnabled() {
        return prefs.getBoolean(KEY_SOUND_FX, true);
    }

    public void setSoundFxEnabled(boolean enabled) {
        prefs.edit().putBoolean(KEY_SOUND_FX, enabled).apply();
    }

    public boolean isMusicEnabled() {
        return prefs.getBoolean(KEY_MUSIC, true);
    }

    public void setMusicEnabled(boolean enabled) {
        prefs.edit().putBoolean(KEY_MUSIC, enabled).apply();
    }

    public boolean isVibrationEnabled() {
        return prefs.getBoolean(KEY_VIBRATION, true);
    }

    public void setVibrationEnabled(boolean enabled) {
        prefs.edit().putBoolean(KEY_VIBRATION, enabled).apply();
    }

    public boolean isArrowButtonsEnabled() {
        return prefs.getBoolean(KEY_ARROW_BUTTONS, true);
    }

    public void setArrowButtonsEnabled(boolean enabled) {
        prefs.edit().putBoolean(KEY_ARROW_BUTTONS, enabled).apply();
    }

    // ---- Student Replay Missions (3 active slots) ----

    private void ensureMissionsInitialized() {
        for (int i = 0; i < 3; i++) {
            if (!prefs.contains("m_kind_" + i)) {
                GameModels.Mission m = generateMission(i, i);
                saveMission(m);
            }
        }
    }

    public GameModels.Mission[] getMissions() {
        GameModels.Mission[] list = new GameModels.Mission[3];
        GameModels.MissionKind[] kinds = GameModels.MissionKind.values();
        for (int i = 0; i < 3; i++) {
            int kOrd = prefs.getInt("m_kind_" + i, i % kinds.length);
            if (kOrd < 0 || kOrd >= kinds.length) kOrd = 0;
            GameModels.MissionKind kind = kinds[kOrd];
            int target = prefs.getInt("m_target_" + i, kind.minTarget);
            int progress = prefs.getInt("m_prog_" + i, 0);
            int reward = prefs.getInt("m_reward_" + i, kind.coinReward);
            list[i] = new GameModels.Mission(i, kind, target, progress, reward);
        }
        return list;
    }

    public void saveMission(GameModels.Mission m) {
        prefs.edit()
                .putInt("m_kind_" + m.slot, m.kind.ordinal())
                .putInt("m_target_" + m.slot, m.target)
                .putInt("m_prog_" + m.slot, m.progress)
                .putInt("m_reward_" + m.slot, m.reward)
                .apply();
    }

    public GameModels.Mission replaceMission(int slot, GameModels.Mission[] current) {
        GameModels.MissionKind[] kinds = GameModels.MissionKind.values();
        GameModels.MissionKind picked = kinds[random.nextInt(kinds.length)];
        // Avoid duplicating another slot's kind if possible
        for (int attempt = 0; attempt < 8; attempt++) {
            GameModels.MissionKind candidate = kinds[random.nextInt(kinds.length)];
            boolean dup = false;
            for (GameModels.Mission m : current) {
                if (m != null && m.slot != slot && m.kind == candidate) {
                    dup = true;
                    break;
                }
            }
            if (!dup) {
                picked = candidate;
                break;
            }
        }
        GameModels.Mission next = generateMission(slot, picked.ordinal());
        saveMission(next);
        return next;
    }

    private GameModels.Mission generateMission(int slot, int kindOrdinal) {
        GameModels.MissionKind[] kinds = GameModels.MissionKind.values();
        GameModels.MissionKind kind = kinds[Math.abs(kindOrdinal) % kinds.length];
        int range = Math.max(1, kind.maxTarget - kind.minTarget);
        int target = kind.minTarget + random.nextInt(range + 1);
        if (kind == GameModels.MissionKind.SCORE_SINGLE) {
            target = (target / 100) * 100;
        }
        int reward = kind.coinReward + (target > (kind.minTarget + kind.maxTarget) / 2 ? 15 : 0);
        return new GameModels.Mission(slot, kind, target, 0, reward);
    }
}
