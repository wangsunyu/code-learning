package com.example.multimodule;

import android.os.Bundle;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;
import com.example.libraryfeature.FeatureApi;
import com.example.librarycore.StringUtils;

public class MainActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        TextView tv = new TextView(this);
        tv.setText(FeatureApi.processText("hello") + "\n" + StringUtils.reverse("world"));
        tv.setTextSize(24);
        setContentView(tv);
    }
}
