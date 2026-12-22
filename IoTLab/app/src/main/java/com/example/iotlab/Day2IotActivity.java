package com.example.iotlab;

import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.hardware.camera2.CameraAccessException;
import android.hardware.camera2.CameraCharacteristics;
import android.hardware.camera2.CameraManager;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import org.json.JSONException;
import org.json.JSONObject;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * 第2回 演習3・総合課題: クラウドとデバイスの接続
 *
 * 1つの画面に2つの役割があります。2つは直接つながっておらず、必ずブローカー経由で通信します。
 *
 *  【デバイス部】(自分の学籍番号のトピックを使う)
 *    上り: 2秒ごとに温度・湿度・照度を sensor に送る/LEDの状態を led/state に送る
 *    下り: led/set("ON"/"OFF")と cmd("heat")を受け取って動く
 *    遺言: 突然切断したら、ブローカーが status に "offline" を送る
 *
 *  【ダッシュボード部】(「操作する相手」の学籍番号のトピックを使う)
 *    相手のデバイスの値を表示し、ボタンで命令を送る。自動制御(RuleEngine)もここで動かす。
 */
public class Day2IotActivity extends AppCompatActivity implements IotMqtt.Listener, SensorEventListener {

    private static final int INTERVAL_MS = 2000;
    private static final int COLOR_GOOD = Color.rgb(46, 125, 50);
    private static final int COLOR_BAD = Color.rgb(198, 40, 40);

    private final IotMqtt mqtt = new IotMqtt(this);
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final RuleEngine rule = new RuleEngine();

    // ---- デバイス部 ----
    private final VirtualSensor sensor = new VirtualSensor(26.0, 50.0);
    private SensorManager sensorManager;
    private Sensor lightSensor;
    private float lux = Float.NaN;
    private boolean ledOn = false;
    private CameraManager cameraManager;
    private String torchCameraId;   // ライト付きカメラのID(なければ null)

    // ---- ダッシュボード部 ----
    private String targetId = Config.STUDENT_ID;   // 操作する相手の学籍番号
    private String targetLed;                       // 相手のLEDの状態(led/state で届く)
    private String lastAutoCommand;                 // 自動制御で最後に送った命令

    private TextView textConnState;
    private TextView textDevTemp;
    private TextView textDevLux;
    private TextView textDevLed;
    private View viewDevLed;
    private CheckBox checkTorch;
    private EditText editTarget;
    private TextView textDashStatus;
    private TextView textDashTemp;
    private TextView textDashHum;
    private TextView textDashLux;
    private TextView textDashLed;
    private View viewDashLed;
    private LineChartView chart;
    private CheckBox checkAuto;
    private TextView textAlerts;
    private TextView textLog;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_day2_iot);

        textConnState = findViewById(R.id.textConnState);
        textDevTemp = findViewById(R.id.textDevTemp);
        textDevLux = findViewById(R.id.textDevLux);
        textDevLed = findViewById(R.id.textDevLed);
        viewDevLed = findViewById(R.id.viewDevLed);
        checkTorch = findViewById(R.id.checkTorch);
        editTarget = findViewById(R.id.editTarget);
        textDashStatus = findViewById(R.id.textDashStatus);
        textDashTemp = findViewById(R.id.textDashTemp);
        textDashHum = findViewById(R.id.textDashHum);
        textDashLux = findViewById(R.id.textDashLux);
        textDashLed = findViewById(R.id.textDashLed);
        viewDashLed = findViewById(R.id.viewDashLed);
        chart = findViewById(R.id.chart);
        checkAuto = findViewById(R.id.checkAuto);
        textAlerts = findViewById(R.id.textAlerts);
        textLog = findViewById(R.id.textLog);

        TextView textMyId = findViewById(R.id.textMyId);
        textMyId.setText("自分の学籍番号: " + Config.STUDENT_ID);
        editTarget.setText(Config.STUDENT_ID);
        chart.setThreshold((float) RuleEngine.ON_TEMP);
        drawLed(viewDevLed, textDevLed, "OFF");
        drawLed(viewDashLed, textDashLed, "--");

        // ダッシュボード部のボタン(相手のデバイスへ命令を送る)
        findViewById(R.id.btnTarget).setOnClickListener(v -> changeTarget());
        findViewById(R.id.btnLedOn).setOnClickListener(v -> sendCommand("led/set", "ON"));
        findViewById(R.id.btnLedOff).setOnClickListener(v -> sendCommand("led/set", "OFF"));
        findViewById(R.id.btnHeat).setOnClickListener(v -> sendCommand("cmd", "heat"));
        checkAuto.setOnCheckedChangeListener((b, checked) -> lastAutoCommand = null);

        // 本物の照度センサ(ない機種もある)
        sensorManager = (SensorManager) getSystemService(SENSOR_SERVICE);
        lightSensor = sensorManager.getDefaultSensor(Sensor.TYPE_LIGHT);
        if (lightSensor != null) {
            sensorManager.registerListener(this, lightSensor, SensorManager.SENSOR_DELAY_NORMAL);
        }
        findTorch();

        // デバイス部: 自分あての命令を購読する
        mqtt.subscribe(Config.myTopic("led/set"));
        mqtt.subscribe(Config.myTopic("cmd"));
        // ダッシュボード部: 相手のトピックをすべて購読する
        mqtt.subscribe(Config.topic(targetId, "#"));
        // 遺言(LWT)を付けて接続する
        mqtt.connect(Config.myTopic("status"), "offline");
        textConnState.setText("クラウド: 接続しています…");
    }

    @Override
    protected void onDestroy() {
        handler.removeCallbacks(sendTask);
        sensorManager.unregisterListener(this);
        setTorch(false);
        // 正常終了のときは自分で offline を送ってから切断する
        mqtt.publish(Config.myTopic("status"), "offline", true);
        mqtt.disconnect();
        super.onDestroy();
    }

    // ================= デバイス部 =================

    /** 2秒ごとに、センサの値をクラウドへ送る(上り) */
    private final Runnable sendTask = new Runnable() {
        @Override
        public void run() {
            sensor.read();
            try {
                JSONObject data = new JSONObject();
                data.put("device_id", Config.STUDENT_ID + "-android");
                data.put("time", new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.JAPAN).format(new Date()));
                data.put("temperature", sensor.getTemperature());
                data.put("humidity", sensor.getHumidity());
                if (!Float.isNaN(lux)) {
                    data.put("lux", Math.round(lux));
                }
                data.put("led", ledOn ? "ON" : "OFF");
                mqtt.publish(Config.myTopic("sensor"), data.toString(), false);
            } catch (JSONException e) {
                log("JSONエラー: " + e);
            }
            textDevTemp.setText(String.format(Locale.JAPAN, "%.1f℃ / %.1f%%",
                    sensor.getTemperature(), sensor.getHumidity()));
            textDevLux.setText(Float.isNaN(lux) ? "照度センサなし" : String.format(Locale.JAPAN, "%.0f lx", lux));
            handler.postDelayed(this, INTERVAL_MS);
        }
    };

    /** 自分あての命令を受け取ったとき(下り) */
    private void handleDeviceCommand(String name, String text) {
        String command = text.trim().toUpperCase(Locale.ROOT);
        if (name.equals("led/set") && (command.equals("ON") || command.equals("OFF"))) {
            ledOn = command.equals("ON");
            drawLed(viewDevLed, textDevLed, command);
            setTorch(ledOn);
            // 実行した結果をクラウドへ報告する(retained: 後から来た人にも届く)
            mqtt.publish(Config.myTopic("led/state"), command, true);
            log("[デバイス] 命令を実行: LED " + command);
        } else if (name.equals("cmd") && command.equals("HEAT")) {
            sensor.addHeat(6);
            log("[デバイス] テスト: 温度を上げます");
        }
    }

    // ================= ダッシュボード部 =================

    /** 操作する相手を切り替える */
    private void changeTarget() {
        String id = editTarget.getText().toString().trim();
        if (id.isEmpty() || id.equals(targetId)) {
            return;
        }
        mqtt.unsubscribe(Config.topic(targetId, "#"));
        targetId = id;
        targetLed = null;
        lastAutoCommand = null;
        chart.clear();
        textDashTemp.setText("--");
        textDashHum.setText("--");
        textDashLux.setText("--");
        textDashStatus.setText("相手: 不明");
        drawLed(viewDashLed, textDashLed, "--");
        mqtt.subscribe(Config.topic(targetId, "#"));
        log("[ダッシュボード] 操作する相手: " + targetId);
    }

    /** 相手のデバイスへ命令を送る */
    private void sendCommand(String name, String message) {
        if (!mqtt.isConnected()) {
            log("先に接続してください");
            return;
        }
        mqtt.publish(Config.topic(targetId, name), message, false);
        log("[送信] " + Config.topic(targetId, name) + " ← " + message);
    }

    /** 相手のトピックから届いたメッセージを表示する */
    private void handleDashboard(String name, String text) {
        switch (name) {
            case "sensor":
                try {
                    JSONObject data = new JSONObject(text);
                    double temp = data.getDouble("temperature");
                    textDashTemp.setText(String.format(Locale.JAPAN, "%.1f", temp));
                    textDashHum.setText(String.format(Locale.JAPAN, "%.1f", data.getDouble("humidity")));
                    textDashLux.setText(data.has("lux") ? String.valueOf(data.getLong("lux")) : "--");
                    chart.addPoint((float) temp);
                    if (checkAuto.isChecked()) {
                        autoControl(temp);
                    }
                } catch (JSONException e) {
                    log("読めないデータ: " + text);
                }
                break;
            case "led/state":
                targetLed = text;
                drawLed(viewDashLed, textDashLed, text);
                break;
            case "status":
                textDashStatus.setText("相手: " + text);
                textDashStatus.setTextColor("online".equals(text) ? COLOR_GOOD : COLOR_BAD);
                break;
            case "alert":
                try {
                    JSONObject a = new JSONObject(text);
                    String line = "[" + a.getString("time") + "] " + a.getString("message");
                    textAlerts.setText(line + "\n" + textAlerts.getText());
                } catch (JSONException e) {
                    log("読めない通知: " + text);
                }
                break;
            default:
                break;   // led/set や cmd(命令)は表示しない
        }
    }

    /** 自動制御: RuleEngine の判断で、相手のLEDに命令を送る(総合課題) */
    private void autoControl(double temp) {
        String command = rule.decide(temp, targetLed);
        if (command == null || command.equals(targetLed) || command.equals(lastAutoCommand)) {
            return;   // 変える必要がないときは何もしない
        }
        lastAutoCommand = command;
        mqtt.publish(Config.topic(targetId, "led/set"), command, false);
        log("[自動制御] " + temp + "℃ → LED " + command);

        String message = rule.makeAlert(command, temp);
        if (message != null) {
            try {
                JSONObject alert = new JSONObject();
                alert.put("time", new SimpleDateFormat("HH:mm:ss", Locale.JAPAN).format(new Date()));
                alert.put("level", command);
                alert.put("message", message);
                mqtt.publish(Config.topic(targetId, "alert"), alert.toString(), false);
            } catch (JSONException e) {
                log("JSONエラー: " + e);
            }
        }
    }

    // ================= IotMqtt.Listener(画面のスレッドで呼ばれる) =================

    @Override
    public void onConnected() {
        textConnState.setText("クラウド: 接続済み");
        textConnState.setTextColor(COLOR_GOOD);
        // 自分のデバイスが online になったこと、今のLEDの状態を知らせる(retained)
        mqtt.publish(Config.myTopic("status"), "online", true);
        mqtt.publish(Config.myTopic("led/state"), ledOn ? "ON" : "OFF", true);
        handler.removeCallbacks(sendTask);
        handler.post(sendTask);
    }

    @Override
    public void onConnectionLost(String reason) {
        textConnState.setText("クラウド: " + reason);
        textConnState.setTextColor(COLOR_BAD);
    }

    @Override
    public void onMessage(String topic, String text) {
        // デバイス部あての命令
        String myPrefix = Config.myTopic("");
        if (topic.equals(myPrefix + "led/set") || topic.equals(myPrefix + "cmd")) {
            handleDeviceCommand(topic.substring(myPrefix.length()), text);
        }
        // ダッシュボード部(相手のトピック)
        String targetPrefix = Config.topic(targetId, "");
        if (topic.startsWith(targetPrefix)) {
            handleDashboard(topic.substring(targetPrefix.length()), text);
        }
    }

    // ================= センサ・ライト・表示 =================

    @Override
    public void onSensorChanged(SensorEvent event) {
        lux = event.values[0];
    }

    @Override
    public void onAccuracyChanged(Sensor s, int accuracy) {
    }

    /** ライト(フラッシュ)付きのカメラを探す。エミュレータにはないことが多い */
    private void findTorch() {
        cameraManager = (CameraManager) getSystemService(CAMERA_SERVICE);
        try {
            for (String id : cameraManager.getCameraIdList()) {
                Boolean hasFlash = cameraManager.getCameraCharacteristics(id)
                        .get(CameraCharacteristics.FLASH_INFO_AVAILABLE);
                if (Boolean.TRUE.equals(hasFlash)) {
                    torchCameraId = id;
                    return;
                }
            }
        } catch (CameraAccessException e) {
            // ライトが使えなくても、画面上のLEDは動く
        }
        checkTorch.setEnabled(false);
        checkTorch.setText("この端末にはライトがありません");
    }

    /** チェックが入っていれば、実機のライトをLEDとして点ける・消す */
    private void setTorch(boolean on) {
        if (torchCameraId == null || (on && !checkTorch.isChecked())) {
            return;
        }
        try {
            cameraManager.setTorchMode(torchCameraId, on);
        } catch (CameraAccessException | IllegalArgumentException e) {
            log("ライトを操作できません: " + e);
        }
    }

    /** LEDの丸を、ONなら黄色・OFFなら灰色で描く */
    private void drawLed(View circleView, TextView label, String state) {
        boolean on = "ON".equals(state);
        GradientDrawable circle = new GradientDrawable();
        circle.setShape(GradientDrawable.OVAL);
        circle.setColor(on ? Color.rgb(255, 212, 59) : Color.rgb(189, 189, 189));
        circle.setStroke(6, on ? Color.rgb(240, 140, 0) : Color.rgb(153, 153, 153));
        circleView.setBackground(circle);
        label.setText(state);
    }

    private void log(String text) {
        String time = new SimpleDateFormat("HH:mm:ss", Locale.JAPAN).format(new Date());
        String all = time + " " + text + "\n" + textLog.getText();
        textLog.setText(all.length() > 4000 ? all.substring(0, 4000) : all);
    }
}
