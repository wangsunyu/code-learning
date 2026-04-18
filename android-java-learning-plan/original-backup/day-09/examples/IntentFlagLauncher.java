package com.example.day09;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.LinearLayout;

/**
 * Programmatic launcher to exercise Intent flags and launch modes.
 * Add buttons dynamically to test permutations of flags and target activities.
 */
public class IntentFlagLauncher extends Activity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        setContentView(root);

        addButton(root, "Launch Standard", () -> start(LaunchModeStandardActivity.class, 0));
        addButton(root, "Launch SingleTop", () -> start(LaunchModeSingleTopActivity.class, 0));
        addButton(root, "Launch SingleTask (NEW_TASK)", () -> start(
                LaunchModeSingleTaskActivity.class,
                Intent.FLAG_ACTIVITY_NEW_TASK));
        addButton(root, "Launch SingleTask (CLEAR_TOP)", () -> start(
                LaunchModeSingleTaskActivity.class,
                Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK));
        addButton(root, "Launch SingleInstance", () -> start(
                LaunchModeSingleInstanceActivity.class,
                Intent.FLAG_ACTIVITY_NEW_TASK));
    }

    private void addButton(LinearLayout root, String text, Runnable action) {
        Button b = new Button(this);
        b.setText(text);
        b.setOnClickListener(v -> action.run());
        root.addView(b);
    }

    private void start(Class<? extends Activity> cls, int flags) {
        Intent intent = new Intent(this, cls);
        if (flags != 0) {
            intent.setFlags(flags);
        }
        startActivity(intent);
    }
}
