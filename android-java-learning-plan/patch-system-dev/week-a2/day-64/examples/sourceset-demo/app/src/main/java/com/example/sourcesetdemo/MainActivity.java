package com.example.sourcesetdemo;

import android.graphics.Color;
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

        TextView tvBuildType = new TextView(this);
        tvBuildType.setTextSize(20);
        tvBuildType.setText("BuildType: " + BuildConfig.BUILD_TYPE_NAME);

        TextView tvFlavor = new TextView(this);
        tvFlavor.setTextSize(20);
        tvFlavor.setText("Flavor: " + BuildConfig.BRAND_NAME);

        VehicleConfig config = new CarConfig();
        TextView tvBrand = new TextView(this);
        tvBrand.setTextSize(20);
        tvBrand.setText("Brand: " + config.getBrand());

        TextView tvSunroof = new TextView(this);
        tvSunroof.setTextSize(20);
        tvSunroof.setText("Sunroof: " + config.hasSunroof());

        TextView tvAppName = new TextView(this);
        tvAppName.setTextSize(20);
        tvAppName.setText(R.string.app_name);

        int themeColor = getResources().getColor(R.color.theme_color);
        layout.setBackgroundColor(themeColor);

        layout.addView(tvBuildType);
        layout.addView(tvFlavor);
        layout.addView(tvBrand);
        layout.addView(tvSunroof);
        layout.addView(tvAppName);
        setContentView(layout);
    }
}
