package com.example.weeka2demo;

import android.graphics.Color;
import android.os.Bundle;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;
import com.example.librarycore.IVehicleAdapter;
import com.example.libraryfeature.VoiceManager;

public class MainActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(40, 40, 40, 40);

        IVehicleAdapter adapter = new VehicleAdapterImpl();
        VoiceManager voiceManager = new VoiceManager(adapter);

        int themeColor = getResources().getColor(R.color.theme_color);
        layout.setBackgroundColor(themeColor);

        TextView tvModel = new TextView(this);
        tvModel.setTextSize(22);
        tvModel.setTextColor(Color.WHITE);
        tvModel.setText("车型: " + BuildConfig.CAR_MODEL);

        TextView tvNavi = new TextView(this);
        tvNavi.setTextSize(18);
        tvNavi.setTextColor(Color.WHITE);
        tvNavi.setText("导航: " + BuildConfig.NAVI_PROVIDER);

        TextView tvSunroof = new TextView(this);
        tvSunroof.setTextSize(18);
        tvSunroof.setTextColor(Color.WHITE);
        tvSunroof.setText(voiceManager.checkSunroof());

        TextView tvNavResult = new TextView(this);
        tvNavResult.setTextSize(18);
        tvNavResult.setTextColor(Color.WHITE);
        tvNavResult.setText(voiceManager.startNavigation("科大讯飞"));

        layout.addView(tvModel);
        layout.addView(tvNavi);
        layout.addView(tvSunroof);
        layout.addView(tvNavResult);
        setContentView(layout);
    }
}
