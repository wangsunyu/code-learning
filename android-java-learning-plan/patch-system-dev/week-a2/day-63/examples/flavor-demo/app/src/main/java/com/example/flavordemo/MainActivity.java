package com.example.flavordemo;

import android.os.Bundle;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;

public class MainActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(40, 40, 40, 40);

        TextView tvModel = new TextView(this);
        tvModel.setTextSize(24);
        tvModel.setText("车型: " + BuildConfig.CAR_MODEL);

        TextView tvFlavor = new TextView(this);
        tvFlavor.setTextSize(20);
        tvFlavor.setText("Flavor: " + BuildConfig.FLAVOR);

        TextView tvConfig = new TextView(this);
        tvConfig.setTextSize(20);
        tvConfig.setText("天窗: " + CarConfig.hasSunroof());

        layout.addView(tvModel);
        layout.addView(tvFlavor);
        layout.addView(tvConfig);
        setContentView(layout);
    }
}
