package com.cafeed28.omori;

import android.content.SharedPreferences;
import android.view.View;
import android.view.ViewGroup;

public class ControlLayoutManager {
    public static final int[] CONTROL_IDS = new int[] {
            R.id.grid_dpad,
            R.id.grid_buttons,
            R.id.button_trigger_left,
            R.id.button_trigger_right,
            R.id.button_fps
    };

    public static String getKeyPrefix(int viewId) {
        if (viewId == R.id.grid_dpad) return "ctrl_dpad";
        if (viewId == R.id.grid_buttons) return "ctrl_buttons";
        if (viewId == R.id.button_trigger_left) return "ctrl_trigger_left";
        if (viewId == R.id.button_trigger_right) return "ctrl_trigger_right";
        if (viewId == R.id.button_fps) return "ctrl_fps";
        return "ctrl_" + viewId;
    }

    public static String getDisplayName(int viewId) {
        if (viewId == R.id.grid_dpad) return "Cụm di chuyển (D-pad)";
        if (viewId == R.id.grid_buttons) return "Cụm nút A / B / X / Y";
        if (viewId == R.id.button_trigger_left) return "Nút L";
        if (viewId == R.id.button_trigger_right) return "Nút R";
        if (viewId == R.id.button_fps) return "Nút bật/tắt FPS";
        return "Nút điều khiển";
    }

    public static int getSavedScale(SharedPreferences prefs, int viewId) {
        return prefs.getInt(getKeyPrefix(viewId) + "_scale", 100);
    }

    public static boolean hasSavedPosition(SharedPreferences prefs, int viewId) {
        String prefix = getKeyPrefix(viewId);
        return prefs.contains(prefix + "_x") && prefs.contains(prefix + "_y");
    }

    public static void applyScaleToView(View view, int scalePercent) {
        int clamped = Math.max(50, Math.min(180, scalePercent));
        if (view instanceof ButtonGroupView) {
            ((ButtonGroupView) view).setScalePercent(clamped);
        } else if (view instanceof ButtonView) {
            ((ButtonView) view).setScalePercent(clamped);
        } else {
            float factor = clamped / 100f;
            view.setScaleX(factor);
            view.setScaleY(factor);
        }
    }

    public static void applyLayout(ViewGroup root, SharedPreferences prefs) {
        for (int id : CONTROL_IDS) {
            View v = root.findViewById(id);
            if (v != null) {
                int scale = getSavedScale(prefs, id);
                applyScaleToView(v, scale);
            }
        }

        root.post(() -> {
            int parentW = root.getWidth();
            int parentH = root.getHeight();
            if (parentW <= 0 || parentH <= 0) return;

            for (int id : CONTROL_IDS) {
                View v = root.findViewById(id);
                if (v == null || !hasSavedPosition(prefs, id)) continue;

                String prefix = getKeyPrefix(id);
                float normX = prefs.getFloat(prefix + "_x", 0f);
                float normY = prefs.getFloat(prefix + "_y", 0f);

                float maxX = Math.max(0f, parentW - v.getWidth());
                float maxY = Math.max(0f, parentH - v.getHeight());

                float targetX = Math.max(0f, Math.min(maxX, normX * parentW));
                float targetY = Math.max(0f, Math.min(maxY, normY * parentH));

                v.setX(targetX);
                v.setY(targetY);
            }
        });
    }

    public static void saveControl(SharedPreferences.Editor editor, View view, int parentW, int parentH, int scalePercent) {
        String prefix = getKeyPrefix(view.getId());
        editor.putInt(prefix + "_scale", scalePercent);
        if (parentW > 0 && parentH > 0) {
            editor.putFloat(prefix + "_x", view.getX() / (float) parentW);
            editor.putFloat(prefix + "_y", view.getY() / (float) parentH);
        }
    }

    public static void resetAll(SharedPreferences prefs) {
        SharedPreferences.Editor editor = prefs.edit();
        for (int id : CONTROL_IDS) {
            String prefix = getKeyPrefix(id);
            editor.remove(prefix + "_x");
            editor.remove(prefix + "_y");
            editor.remove(prefix + "_scale");
        }
        editor.apply();
    }
}
