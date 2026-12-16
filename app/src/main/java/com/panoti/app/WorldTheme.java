package com.panoti.app;

import androidx.annotation.StyleRes;

/** Maps each existing PANOTI game to its visual world without changing game rules. */
public final class WorldTheme {
    public static final String EXTRA_GAME_TYPE = "panoti_world_game_type";
    private WorldTheme() { }

    @StyleRes
    public static int themeForGame(String gameType) {
        if (gameType == null) return R.style.Theme_Panoti;
        String game = gameType.trim().toLowerCase(java.util.Locale.ROOT);
        if (game.contains("imposter") || game.contains("mafia")) return R.style.Theme_Panoti_NoirDetective;
        if (game.contains("ludo")) return R.style.Theme_Panoti_NeonSprint;
        if (game.contains("barf")) return R.style.Theme_Panoti_ArcadeGlitch;
        if (game.contains("hide")) return R.style.Theme_Panoti_CampusQuad;
        return R.style.Theme_Panoti;
    }

    public static String worldNameForGame(String gameType) {
        if (gameType == null) return "Campus Quad";
        String game = gameType.trim().toLowerCase(java.util.Locale.ROOT);
        if (game.contains("imposter")) return "Noir Detective";
        if (game.contains("mafia")) return "After Dark";
        if (game.contains("ludo")) return "Neon Sprint";
        if (game.contains("barf")) return "Street Challenge";
        if (game.contains("hide")) return "Shadow Campus";
        return "Campus Quad";
    }
}
