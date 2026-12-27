package com.panoti.app;

import android.content.Context;
import android.graphics.drawable.Drawable;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.DrawableRes;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.drawable.DrawableCompat;

/** Small helper so screens use vector icons instead of emoji or symbol characters. */
final class Icons {
    private Icons() {}

    static Drawable tinted(Context context, @DrawableRes int res, int tint, int sizeDp) {
        Drawable source = ContextCompat.getDrawable(context, res);
        if (source == null) return null;
        Drawable icon = DrawableCompat.wrap(source.mutate());
        DrawableCompat.setTint(icon, tint);
        int px = Math.round(sizeDp * context.getResources().getDisplayMetrics().density);
        icon.setBounds(0, 0, px, px);
        return icon;
    }

    /** Icon on the left side of a label. */
    static void start(TextView view, @DrawableRes int res, int tint, int sizeDp) {
        view.setCompoundDrawablesRelative(tinted(view.getContext(), res, tint, sizeDp), null, null, null);
        view.setCompoundDrawablePadding(Math.round(8 * view.getResources().getDisplayMetrics().density));
        view.setGravity(view.getGravity() | android.view.Gravity.CENTER_VERTICAL);
    }

    static ImageView view(Context context, @DrawableRes int res, int tint, int sizeDp) {
        ImageView image = new ImageView(context);
        image.setImageDrawable(tinted(context, res, tint, sizeDp));
        image.setScaleType(ImageView.ScaleType.CENTER);
        image.setImportantForAccessibility(ImageView.IMPORTANT_FOR_ACCESSIBILITY_NO);
        return image;
    }
}
