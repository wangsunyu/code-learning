package com.example.day09;

import android.app.Activity;
import android.widget.TextView;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;

import java.io.IOException;
import java.lang.reflect.Type;
import java.util.List;

import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;

public class NetworkExample {

    private final OkHttpClient client = new OkHttpClient();

    public void fetchTodos(Activity activity, TextView textView) {
        Request request = new Request.Builder()
                .url("https://jsonplaceholder.typicode.com/todos")
                .build();

        client.newCall(request).enqueue(new Callback() {
            @Override
            public void onFailure(Call call, IOException e) {
                activity.runOnUiThread(() -> textView.setText("网络请求失败"));
            }

            @Override
            public void onResponse(Call call, Response response) throws IOException {
                String json = response.body().string();
                Gson gson = new Gson();
                Type listType = new TypeToken<List<Todo>>() {}.getType();
                List<Todo> todos = gson.fromJson(json, listType);
                activity.runOnUiThread(() -> {
                    if (!todos.isEmpty()) {
                        textView.setText(todos.get(0).title);
                    }
                });
            }
        });
    }

    static class Todo {
        int id;
        String title;
        boolean completed;
    }
}
