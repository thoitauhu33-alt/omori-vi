package com.cafeed28.omori;

import android.annotation.SuppressLint;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;

import java.util.HashMap;
import java.util.Map;

public class ControlEditorActivity extends AppCompatActivity {
    private static final int MIN_SCALE = 50;

    private ViewGroup mRoot;
    private TextView mSelectedText;
    private TextView mScaleLabel;
    private SeekBar mScaleSeekBar;
    private SharedPreferences mPreferences;

    private View mSelectedView;
    private Drawable mSelectedOriginalBg;
    private final Map<Integer, Integer> mScales = new HashMap<>();
    private boolean mUpdatingSeekBar = false;

    private void hideSystemUI() {
        WindowInsetsControllerCompat controller = WindowCompat.getInsetsController(getWindow(), getWindow().getDecorView());
        controller.hide(WindowInsetsCompat.Type.systemBars());
        controller.setSystemBarsBehavior(WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
    }

    @SuppressLint("ClickableViewAccessibility")
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_control_editor);

        OmoApplication application = (OmoApplication) getApplicationContext();
        mPreferences = application.getPreferences();

        mRoot = findViewById(R.id.editor_root);
        mSelectedText = findViewById(R.id.text_selected_control);
        mScaleLabel = findViewById(R.id.text_scale_label);
        mScaleSeekBar = findViewById(R.id.seekbar_scale);
        Button resetBtn = findViewById(R.id.button_reset_layout);
        Button saveBtn = findViewById(R.id.button_save_layout);

        for (int buttonId : NwCompat.ID_BUTTON_MAPPER.keySet()) {
            ButtonView bv = findViewById(buttonId);
            if (bv != null) {
                bv.setParams(255, 190);
            }
        }

        for (int controlId : ControlLayoutManager.CONTROL_IDS) {
            View v = findViewById(controlId);
            if (v == null) continue;

            if (v instanceof ButtonGroupView) {
                ((ButtonGroupView) v).setEditMode(true);
            }

            int savedScale = ControlLayoutManager.getSavedScale(mPreferences, controlId);
            mScales.put(controlId, savedScale);

            setupDraggable(v);
        }

        ControlLayoutManager.applyLayout(mRoot, mPreferences);

        mScaleSeekBar.setEnabled(false);
        mScaleSeekBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                if (mUpdatingSeekBar || mSelectedView == null) return;
                int scale = MIN_SCALE + progress;
                mScales.put(mSelectedView.getId(), scale);
                mScaleLabel.setText("Cỡ: " + scale + "%");
                ControlLayoutManager.applyScaleToView(mSelectedView, scale);

                mSelectedView.post(() -> clampViewInsideParent(mSelectedView));
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {}

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {}
        });

        resetBtn.setOnClickListener(v -> {
            ControlLayoutManager.resetAll(mPreferences);
            Toast.makeText(this, "Đã đặt lại vị trí và kích thước mặc định", Toast.LENGTH_SHORT).show();
            recreate();
        });

        saveBtn.setOnClickListener(v -> {
            SharedPreferences.Editor editor = mPreferences.edit();
            int parentW = mRoot.getWidth();
            int parentH = mRoot.getHeight();
            for (int controlId : ControlLayoutManager.CONTROL_IDS) {
                View control = findViewById(controlId);
                if (control != null) {
                    Integer scaleObj = mScales.get(controlId);
                    int scale = scaleObj != null ? scaleObj : 100;
                    ControlLayoutManager.saveControl(editor, control, parentW, parentH, scale);
                }
            }
            editor.apply();
            Toast.makeText(this, "Đã lưu bố cục nút điều khiển", Toast.LENGTH_SHORT).show();
            finish();
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        hideSystemUI();
    }

    @SuppressLint("ClickableViewAccessibility")
    private void setupDraggable(View view) {
        final float[] dXY = new float[2];
        view.setOnTouchListener((v, event) -> {
            switch (event.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    selectControl(v);
                    dXY[0] = v.getX() - event.getRawX();
                    dXY[1] = v.getY() - event.getRawY();
                    return true;
                case MotionEvent.ACTION_MOVE:
                    float newX = event.getRawX() + dXY[0];
                    float newY = event.getRawY() + dXY[1];
                    float maxX = Math.max(0f, mRoot.getWidth() - v.getWidth());
                    float maxY = Math.max(0f, mRoot.getHeight() - v.getHeight());
                    v.setX(Math.max(0f, Math.min(maxX, newX)));
                    v.setY(Math.max(0f, Math.min(maxY, newY)));
                    return true;
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                    return true;
            }
            return false;
        });
    }

    private void clampViewInsideParent(View v) {
        if (mRoot == null || v == null) return;
        float maxX = Math.max(0f, mRoot.getWidth() - v.getWidth());
        float maxY = Math.max(0f, mRoot.getHeight() - v.getHeight());
        v.setX(Math.max(0f, Math.min(maxX, v.getX())));
        v.setY(Math.max(0f, Math.min(maxY, v.getY())));
    }

    private void selectControl(View view) {
        if (mSelectedView != null) {
            mSelectedView.setBackground(mSelectedOriginalBg);
        }
        mSelectedView = view;
        mSelectedOriginalBg = view.getBackground();

        GradientDrawable highlight = new GradientDrawable();
        highlight.setColor(view.getId() == R.id.button_fps ? Color.parseColor("#88000000") : Color.TRANSPARENT);
        highlight.setStroke(4, Color.parseColor("#4FC3F7"));
        highlight.setCornerRadius(16f);
        mSelectedView.setBackground(highlight);

        String name = ControlLayoutManager.getDisplayName(view.getId());
        Integer scaleObj = mScales.get(view.getId());
        int scale = scaleObj != null ? scaleObj : 100;

        mSelectedText.setText("Đang chọn: " + name);
        mScaleLabel.setText("Cỡ: " + scale + "%");

        mUpdatingSeekBar = true;
        mScaleSeekBar.setEnabled(true);
        mScaleSeekBar.setProgress(Math.max(0, Math.min(130, scale - MIN_SCALE)));
        mUpdatingSeekBar = false;
    }
}
