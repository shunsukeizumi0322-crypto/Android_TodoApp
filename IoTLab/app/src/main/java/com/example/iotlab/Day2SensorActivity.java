package com.example.iotlab;

import android.graphics.Color;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import java.util.Locale;

/**
 * 第2回 演習1・2: センサの値を取得して表示する/グラフにする
 *
 * ・照度(明るさ): スマホに入っている本物のセンサ(SensorManager)
 * ・温度・湿度  : 仮想センサ(VirtualSensor)
 * 1秒ごとに値を読み、数値とグラフを更新します。この画面は通信を使いません。
 */
public class Day2SensorActivity extends AppCompatActivity implements SensorEventListener {

    private static final int INTERVAL_MS = 1000;   // 読み取り間隔(ミリ秒)
    private static final float THRESHOLD = 28.0f;  // 警告を出す温度

    private final VirtualSensor sensor = new VirtualSensor(26.0, 50.0);
    private final Handler handler = new Handler(Looper.getMainLooper());

    private SensorManager sensorManager;
    private Sensor lightSensor;
    private float lux = Float.NaN;   // 最新の照度

    private TextView textTemp;
    private TextView textHum;
    private TextView textLux;
    private TextView textWarning;
    private LineChartView chart;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_day2_sensor);

        textTemp = findViewById(R.id.textTemp);
        textHum = findViewById(R.id.textHum);
        textLux = findViewById(R.id.textLux);
        textWarning = findViewById(R.id.textWarning);
        chart = findViewById(R.id.chart);
        chart.setThreshold(THRESHOLD);

        findViewById(R.id.btnHeat).setOnClickListener(v -> sensor.addHeat(6));

        // 本物の照度センサを探す(ない機種もある)
        sensorManager = (SensorManager) getSystemService(SENSOR_SERVICE);
        lightSensor = sensorManager.getDefaultSensor(Sensor.TYPE_LIGHT);
        if (lightSensor == null) {
            textLux.setText("なし");
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (lightSensor != null) {
            sensorManager.registerListener(this, lightSensor, SensorManager.SENSOR_DELAY_NORMAL);
        }
        handler.post(readTask);
    }

    @Override
    protected void onPause() {
        super.onPause();
        // 画面が見えないときは止めて、電池を節約する
        sensorManager.unregisterListener(this);
        handler.removeCallbacks(readTask);
    }

    /** 1秒ごとに実行: 読む → 表示する → 待つ */
    private final Runnable readTask = new Runnable() {
        @Override
        public void run() {
            sensor.read();
            double temp = sensor.getTemperature();
            textTemp.setText(String.format(Locale.JAPAN, "%.1f", temp));
            textHum.setText(String.format(Locale.JAPAN, "%.1f", sensor.getHumidity()));
            if (!Float.isNaN(lux)) {
                textLux.setText(String.format(Locale.JAPAN, "%.0f", lux));
            }
            chart.addPoint((float) temp);

            // しきい値を超えたら警告を表示する
            if (temp >= THRESHOLD) {
                textWarning.setText("⚠ 警告: " + THRESHOLD + "℃以上です");
                textWarning.setTextColor(Color.rgb(198, 40, 40));
            } else {
                textWarning.setText("正常");
                textWarning.setTextColor(Color.rgb(46, 125, 50));
            }
            handler.postDelayed(this, INTERVAL_MS);
        }
    };

    // ---- SensorEventListener: 本物のセンサの値が変わるたびに呼ばれる ----

    @Override
    public void onSensorChanged(SensorEvent event) {
        lux = event.values[0];   // 明るさ(単位: ルクス)
    }

    @Override
    public void onAccuracyChanged(Sensor s, int accuracy) {
    }
}
