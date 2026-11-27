package com.cafeed28.omori;

import android.app.Activity;
import android.app.Dialog;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;

public class GameActivity extends Activity {
    private OmoWebView mWebView;
    private Dialog mMenuDialog;
    private Dialog mQuitDialog;

    private void hideSystemUI() {
        WindowInsetsControllerCompat controller = WindowCompat.getInsetsController(getWindow(), getWindow().getDecorView());
        controller.hide(WindowInsetsCompat.Type.systemBars());
        controller.setSystemBarsBehavior(WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_game);

        mWebView = findViewById(R.id.webView);
        mWebView.setOnCloseWindowListener(this::finishAndRemoveTask);
        mWebView.start();

        OmoApplication application = (OmoApplication) getApplicationContext();
        SharedPreferences preferences = application.getPreferences();
        float opacityPressed = preferences.getInt(getString(R.string.preference_opacity_pressed), 100) / 100.f;
        float opacityReleased = preferences.getInt(getString(R.string.preference_opacity_released), 25) / 100.f;
        int alphaPressed = (int) (255 * opacityPressed);
        int alphaReleased = (int) (255 * opacityReleased);

        for (var entry : NwCompat.ID_BUTTON_MAPPER.entrySet()) {
            ButtonView button = findViewById(entry.getKey());
            button.setParams(alphaPressed, alphaReleased);
            button.setListener(pressed -> mWebView.dispatchButton(entry.getValue(), pressed));
        }

        View fpsButton = findViewById(R.id.button_fps);
        if (fpsButton != null) {
            boolean showFpsBtn = preferences.getBoolean(getString(R.string.preference_fps_button), true);
            fpsButton.setVisibility(showFpsBtn ? View.VISIBLE : View.GONE);
            fpsButton.setAlpha(Math.max(0.1f, opacityReleased));
            fpsButton.setOnClickListener(v ->
                    mWebView.eval("if (window.Graphics && Graphics._toggleFPSCounter) Graphics._toggleFPSCounter();")
            );
        }

        ViewGroup rootView = (ViewGroup) mWebView.getParent();
        ControlLayoutManager.applyLayout(rootView, preferences);

        final CharSequence[] menuItems = new CharSequence[] {
                "Bật / tắt bộ đếm FPS",
                "Bật / tắt cảm ứng màn hình",
                "Thoát trò chơi"
        };

        mMenuDialog = new AlertDialog.Builder(this)
                .setTitle("Menu")
                .setItems(menuItems, (d, w) -> {
                    switch (w) {
                        case 0:
                            mWebView.eval("if (window.Graphics && Graphics._toggleFPSCounter) Graphics._toggleFPSCounter();");
                            break;
                        case 1:
                            boolean nextState = !mWebView.isTouchInputEnabled();
                            mWebView.setTouchInputEnabled(nextState);
                            preferences.edit().putBoolean(getString(R.string.preference_touch_input), nextState).apply();
                            Toast.makeText(this, nextState ? "Đã BẬT cảm ứng màn hình" : "Đã TẮT cảm ứng màn hình", Toast.LENGTH_SHORT).show();
                            break;
                        case 2:
                            mQuitDialog.show();
                            break;
                    }
                    d.dismiss();
                })
                .create();

        mQuitDialog = new AlertDialog.Builder(this)
                .setTitle("Thoát trò chơi")
                .setMessage("Bạn có chắc muốn thoát game không?")
                .setPositiveButton("Có", (d, w) -> finishAndRemoveTask())
                .setNegativeButton("Không", (d, w) -> d.cancel())
                .create();
    }

    @Override
    protected void onDestroy() {
        if (mWebView != null) {
            try {
                ViewGroup contentView = (ViewGroup) mWebView.getParent();
                contentView.removeView(mWebView);

                mWebView.destroy();
                mWebView = null;
            } catch (Exception e) {
                e.printStackTrace();
            }
        }

        super.onDestroy();
    }

    @Override
    protected void onResume() {
        super.onResume();
        hideSystemUI();

        if (mWebView != null) {
            mWebView.resumeTimers();
            mWebView.onResume();
        }
    }

    @Override
    protected void onPause() {
        if (mWebView != null) {
            mWebView.pauseTimers();
            mWebView.onPause();
        }

        super.onPause();
    }

    @SuppressWarnings("deprecation")
    @Override
    public void onBackPressed() {
        mMenuDialog.show();
    }
}
