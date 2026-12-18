package com.panoti.app;

import android.content.Context;

import androidx.annotation.ColorInt;
import androidx.annotation.ColorRes;
import androidx.annotation.StyleRes;
import androidx.core.content.ContextCompat;

/** Maps each existing PANOTI game to a visual world without changing game rules. */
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

    @ColorInt
    public static int colorForGame(Context context, @ColorRes int resourceId, String gameType) {
        String game = gameType == null ? "" : gameType.trim().toLowerCase(java.util.Locale.ROOT);
        boolean noir = game.contains("imposter") || game.contains("mafia");
        boolean sprint = game.contains("ludo");
        boolean glitch = game.contains("barf");
        boolean campus = game.contains("hide");

        if (resourceId == R.color.panoti_bg) {
            if (noir) return 0xFF17120F;
            if (sprint) return 0xFF0C1018;
            if (glitch) return 0xFF09080F;
            if (campus) return 0xFFF5EEDC;
        }
        if (resourceId == R.color.panoti_surface) {
            if (noir) return 0xFF241D18;
            if (sprint) return 0xFF171E2B;
            if (glitch) return 0xFF171421;
            if (campus) return 0xFFFFFFFF;
        }
        if (resourceId == R.color.panoti_surface_2) {
            if (noir) return 0xFF31251D;
            if (sprint) return 0xFF222D3D;
            if (glitch) return 0xFF211B2C;
            if (campus) return 0xFFE7DFC9;
        }
        if (resourceId == R.color.panoti_lime) {
            if (noir) return 0xFFD9B56D;
            if (sprint) return 0xFFFFB347;
            if (glitch) return 0xFFB6FF3B;
            if (campus) return 0xFF4169E1;
        }
        if (resourceId == R.color.panoti_purple) {
            if (noir) return 0xFFA66B43;
            if (sprint) return 0xFFFF6A3D;
            if (glitch) return 0xFFFF4FD8;
            if (campus) return 0xFFD49A36;
        }
        if (resourceId == R.color.panoti_cyan) {
            if (noir) return 0xFFD6C29A;
            if (sprint) return 0xFF54DDF2;
            if (glitch) return 0xFF45E8FF;
            if (campus) return 0xFF2F7894;
        }
        if (resourceId == R.color.panoti_text) {
            if (noir) return 0xFFF5EBDD;
            if (sprint) return 0xFFF5F8FF;
            if (glitch) return 0xFFF8F7FF;
            if (campus) return 0xFF202A3A;
        }
        if (resourceId == R.color.panoti_muted) {
            if (noir) return 0xFFB3A08C;
            if (sprint) return 0xFF9BA8B9;
            if (glitch) return 0xFFA7A0B7;
            if (campus) return 0xFF687387;
        }
        return ContextCompat.getColor(context, resourceId);
    }
}
