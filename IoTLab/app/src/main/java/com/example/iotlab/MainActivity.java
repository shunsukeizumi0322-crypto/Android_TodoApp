package com.example.iotlab;

import android.content.Intent;
import android.os.Bundle;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

/**
 * 最初の画面(メニュー)
 * ボタンを押すと、それぞれの演習の画面が開きます。
 */
public class MainActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        TextView textId = findViewById(R.id.textMyId);
        textId.setText("学籍番号: " + Config.STUDENT_ID + "(Config.java で変更)");

        findViewById(R.id.btnDay1PubSub).setOnClickListener(
                v -> startActivity(new Intent(this, Day1PubSubActivity.class)));
        findViewById(R.id.btnDay1Json).setOnClickListener(
                v -> startActivity(new Intent(this, Day1JsonActivity.class)));
        findViewById(R.id.btnDay2Sensor).setOnClickListener(
                v -> startActivity(new Intent(this, Day2SensorActivity.class)));
        findViewById(R.id.btnDay2Iot).setOnClickListener(
                v -> startActivity(new Intent(this, Day2IotActivity.class)));
    }
}
