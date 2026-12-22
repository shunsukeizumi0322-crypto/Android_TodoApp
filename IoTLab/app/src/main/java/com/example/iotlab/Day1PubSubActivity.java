package com.example.iotlab;

import android.os.Bundle;
import android.widget.EditText;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import org.eclipse.paho.client.mqttv3.IMqttActionListener;
import org.eclipse.paho.client.mqttv3.IMqttDeliveryToken;
import org.eclipse.paho.client.mqttv3.IMqttToken;
import org.eclipse.paho.client.mqttv3.MqttAsyncClient;
import org.eclipse.paho.client.mqttv3.MqttCallbackExtended;
import org.eclipse.paho.client.mqttv3.MqttConnectOptions;
import org.eclipse.paho.client.mqttv3.MqttException;
import org.eclipse.paho.client.mqttv3.MqttMessage;
import org.eclipse.paho.client.mqttv3.persist.MemoryPersistence;

import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.UUID;

/**
 * 第1回 演習1・2: メッセージを送る(Publish)・受け取る(Subscribe)
 *
 * MQTTの基本の流れを、Paho のクラスを直接使って書いています。
 *   1. クライアントを作る → 2. 接続する → 3. 購読する → 4. 送る
 * 自分が購読しているトピックに送ると、ブローカーを1周して自分に届きます。
 */
public class Day1PubSubActivity extends AppCompatActivity {

    private MqttAsyncClient client;
    private TextView textState;
    private TextView textLog;
    private EditText editSubTopic;
    private EditText editPubTopic;
    private EditText editMessage;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_day1_pubsub);

        textState = findViewById(R.id.textState);
        textLog = findViewById(R.id.textLog);
        editSubTopic = findViewById(R.id.editSubTopic);
        editPubTopic = findViewById(R.id.editPubTopic);
        editMessage = findViewById(R.id.editMessage);

        // 初期値: 自分のトピック(# は「その下の全部」という意味のワイルドカード)
        editSubTopic.setText(Config.myTopic("#"));
        editPubTopic.setText(Config.myTopic("hello"));

        findViewById(R.id.btnConnect).setOnClickListener(v -> connect());
        findViewById(R.id.btnSubscribe).setOnClickListener(v -> subscribe());
        findViewById(R.id.btnPublish).setOnClickListener(v -> publish());
    }

    @Override
    protected void onDestroy() {
        try {
            if (client != null && client.isConnected()) {
                client.disconnect();   // 画面を閉じるときは切断する
            }
        } catch (MqttException e) {
            // 無視してよい
        }
        super.onDestroy();
    }

    /** 1・2. クライアントを作って、ブローカーに接続する */
    private void connect() {
        try {
            if (client != null && client.isConnected()) {
                log("すでに接続しています");
                return;
            }
            // クライアントIDは世界中で重ならないように乱数を付ける
            String clientId = Config.STUDENT_ID + "-" + UUID.randomUUID().toString().substring(0, 6);
            client = new MqttAsyncClient(Config.BROKER, clientId, new MemoryPersistence());
            client.setCallback(callback);

            MqttConnectOptions options = new MqttConnectOptions();
            options.setCleanSession(true);
            options.setKeepAliveInterval(60);   // 60秒ごとに「生きてるよ」を送る

            textState.setText("接続しています…");
            client.connect(options, null, new IMqttActionListener() {
                @Override
                public void onSuccess(IMqttToken token) {
                    runOnUiThread(() -> {
                        textState.setText("接続済み: " + Config.BROKER);
                        log("接続しました");
                    });
                }

                @Override
                public void onFailure(IMqttToken token, Throwable e) {
                    runOnUiThread(() -> {
                        textState.setText("接続失敗");
                        log("接続失敗: " + e);
                    });
                }
            });
        } catch (MqttException e) {
            log("エラー: " + e);
        }
    }

    /** 3. トピックを購読する(「このトピックが届いたら教えて」とブローカーに登録) */
    private void subscribe() {
        if (client == null || !client.isConnected()) {
            log("先に接続してください");
            return;
        }
        String topic = editSubTopic.getText().toString().trim();
        try {
            client.subscribe(topic, 0);   // 0 = QoS 0
            log("[購読] " + topic);
        } catch (MqttException e) {
            log("購読エラー: " + e);
        }
    }

    /** 4. メッセージを送る */
    private void publish() {
        if (client == null || !client.isConnected()) {
            log("先に接続してください");
            return;
        }
        String topic = editPubTopic.getText().toString().trim();
        String text = editMessage.getText().toString();
        try {
            client.publish(topic, text.getBytes(StandardCharsets.UTF_8), 0, false);
            log("[送信] " + topic + " ← " + text);
        } catch (MqttException e) {
            log("送信エラー: " + e);
        }
    }

    /**
     * ブローカーからの知らせを受け取る係
     * 通信用のスレッドで呼ばれるので、画面の書き換えは runOnUiThread の中で行う。
     */
    private final MqttCallbackExtended callback = new MqttCallbackExtended() {
        @Override
        public void connectComplete(boolean reconnect, String serverURI) {
        }

        @Override
        public void connectionLost(Throwable cause) {
            runOnUiThread(() -> {
                textState.setText("切断されました");
                log("切断: " + cause);
            });
        }

        @Override
        public void messageArrived(String topic, MqttMessage message) {
            String text = new String(message.getPayload(), StandardCharsets.UTF_8);
            runOnUiThread(() -> log("[受信] " + topic + " → " + text));
        }

        @Override
        public void deliveryComplete(IMqttDeliveryToken token) {
        }
    };

    /** ログに1行追加する(新しい行が上) */
    private void log(String text) {
        String time = new SimpleDateFormat("HH:mm:ss", Locale.JAPAN).format(new Date());
        String all = time + " " + text + "\n" + textLog.getText();
        textLog.setText(all.length() > 4000 ? all.substring(0, 4000) : all);
    }
}
