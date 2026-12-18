package com.example.fridgewise.util;

import android.view.View;
import android.view.animation.OvershootInterpolator;

public class ViewAnimationUtils {

    public static void animateCheck(View view) {
        if (view == null) return;

        view.animate().cancel();
        view.setScaleX(0.7f);
        view.setScaleY(0.7f);
        view.animate()
            .scaleX(1.25f)
            .scaleY(1.25f)
            .setDuration(130)
            .setInterpolator(new OvershootInterpolator(3.5f))
            .withEndAction(() -> {
                view.animate()
                    .scaleX(1.0f)
                    .scaleY(1.0f)
                    .setDuration(90)
                    .start();
            })
            .start();
    }
}
