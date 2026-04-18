package com.example.day07;

import android.app.Activity;
import android.os.Bundle;
import android.widget.TextView;

/**
 * 演示 SimpleEventBus 的 MAIN 线程切换。
 * 子线程发布事件，主线程订阅方法更新 UI。
 */
public class EventBusDemoActivity extends Activity {

    private TextView textView;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        textView = new TextView(this);
        setContentView(textView);

        SimpleEventBus.getDefault().register(this);

        new Thread(() -> {
            SimpleEventBus.getDefault().post(new MessageEvent("Hello from background thread"));
        }).start();
    }

    @Subscribe(threadMode = ThreadMode.MAIN)
    public void onMessageEvent(MessageEvent event) {
        textView.setText(event.message);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        SimpleEventBus.getDefault().unregister(this);
    }

    public static class MessageEvent {
        public final String message;
        public MessageEvent(String message) {
            this.message = message;
        }
    }
}
