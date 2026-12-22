package com.example.iotlab;

import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.widget.Button;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import org.json.JSONException;
import org.json.JSONObject;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * 第1回 演習3: センサデータをJSONで送る
 *
 * IoTでは「どの機器が・いつ・何の値を」測ったかを JSON にまとめて送るのが一般的です。
 * 演習1で書いた接続処理は、IotMqtt クラスにまとめてあります。
 */
public class Day1JsonActivity extends AppCompatActivity implements IotMqtt.Listener {

    private static final int INTERVAL_MS = 2000;   // 送信間隔(ミリ秒)

    private final IotMqtt mqtt = new IotMqtt(this);
    private final VirtualSensor sensor = new VirtualSensor(24.0, 50.0);
    private final Handler handler = new Handler(Looper.getMainLooper());
    private boolean running = false;

    private TextView textState;
    private TextView textLog;
    private Button btnStart;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_day1_json);

        textState = findViewById(R.id.textState);
        textLog = findViewById(R.id.textLog);
        btnStart = findViewById(R.id.btnStart);
        btnStart.setOnClickListener(v -> toggle());

        // 自分が送った sensor トピックを購読し、ブローカーを1周して届くことを確かめる
        mqtt.subscribe(Config.myTopic("sensor"));
        mqtt.connect();
        textState.setText("接続しています…");
    }

    @Override
    protected void onDestroy() {
        handler.removeCallbacks(sendTask);
        mqtt.disconnect();
        super.onDestroy();
    }

    /** 送信の開始・停止を切り替える */
    private void toggle() {
        running = !running;
        if (running) {
            handler.post(sendTask);
            btnStart.setText("送信を止める");
        } else {
            handler.removeCallbacks(sendTask);
            btnStart.setText("送信を始める");
        }
    }

    /** 2秒ごとに実行される処理 */
    private final Runnable sendTask = new Runnable() {
        @Override
        public void run() {
            sensor.read();
            try {
                JSONObject data = new JSONObject();
                data.put("device_id", Config.STUDENT_ID + "-room");
                data.put("time", new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.JAPAN).format(new Date()));
                data.put("temperature", sensor.getTemperature());
                data.put("humidity", sensor.getHumidity());

                String payload = data.toString();   // オブジェクト → JSON文字列
                mqtt.publish(Config.myTopic("sensor"), payload, false);
                log("[送信] " + payload);
            } catch (JSONException e) {
                log("JSONエラー: " + e);
            }
            handler.postDelayed(this, INTERVAL_MS);   // 2秒後にもう一度
        }
    };

    // ---- IotMqtt.Listener(画面のスレッドで呼ばれる) ----

    @Override
    public void onConnected() {
        textState.setText("接続済み");
    }

    @Override
    public void onConnectionLost(String reason) {
        textState.setText(reason);
    }

    @Override
    public void onMessage(String topic, String text) {
        try {
            JSONObject data = new JSONObject(text);   // JSON文字列 → オブジェクト
            log("[受信] 温度 " + data.getDouble("temperature") + "℃ / 湿度 " + data.getDouble("humidity") + "%");
        } catch (JSONException e) {
            log("[受信] " + text);
        }
    }

    private void log(String text) {
        String time = new SimpleDateFormat("HH:mm:ss", Locale.JAPAN).format(new Date());
        String all = time + " " + text + "\n" + textLog.getText();
        textLog.setText(all.length() > 4000 ? all.substring(0, 4000) : all);
    }
}
