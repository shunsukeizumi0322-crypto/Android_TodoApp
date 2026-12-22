package com.example.iotlab;

import android.os.Handler;
import android.os.Looper;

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
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * MQTTの接続・購読・送信をまとめたクラス
 * 第1回の演習1(Day1PubSubActivity)で直接書いた処理を、使いやすくまとめたものです。
 *
 * ・通信は裏のスレッドで行うので、画面が固まらない
 * ・Listener の3つのメソッドは「画面のスレッド」で呼ばれるので、そのまま画面を書き換えてよい
 * ・購読したトピックは覚えておき、再接続したときに自動で購読し直す
 */
public class IotMqtt {

    /** ブローカーからの知らせを受け取る係 */
    public interface Listener {
        void onConnected();

        void onConnectionLost(String reason);

        void onMessage(String topic, String text);
    }

    private final Listener listener;
    private final Handler ui = new Handler(Looper.getMainLooper());
    private final List<String> subscriptions = new ArrayList<>();
    private MqttAsyncClient client;

    public IotMqtt(Listener listener) {
        this.listener = listener;
    }

    /** 接続する(遺言 LWT なし) */
    public void connect() {
        connect(null, null);
    }

    /**
     * 接続する
     *
     * @param willTopic   遺言(LWT)を送るトピック。不要なら null
     * @param willMessage 突然切断したときに、ブローカーが代わりに送るメッセージ
     */
    public void connect(String willTopic, String willMessage) {
        disconnect();
        try {
            String clientId = "android-" + UUID.randomUUID().toString().substring(0, 8);
            client = new MqttAsyncClient(Config.BROKER, clientId, new MemoryPersistence());
            client.setCallback(callback);

            MqttConnectOptions options = new MqttConnectOptions();
            options.setCleanSession(true);
            options.setAutomaticReconnect(true);   // 切れたら自動で再接続
            options.setKeepAliveInterval(60);
            if (willTopic != null) {
                // retained = true: ブローカーが最後の値を覚えておく
                options.setWill(willTopic, willMessage.getBytes(StandardCharsets.UTF_8), 0, true);
            }
            client.connect(options, null, new IMqttActionListener() {
                @Override
                public void onSuccess(IMqttToken token) {
                    // 購読は connectComplete() の中で行う
                }

                @Override
                public void onFailure(IMqttToken token, Throwable e) {
                    ui.post(() -> listener.onConnectionLost("接続失敗: " + e));
                }
            });
        } catch (MqttException e) {
            listener.onConnectionLost("エラー: " + e);
        }
    }

    public boolean isConnected() {
        return client != null && client.isConnected();
    }

    /** トピックを購読する(再接続したときも自動で購読し直す) */
    public void subscribe(String topicFilter) {
        if (!subscriptions.contains(topicFilter)) {
            subscriptions.add(topicFilter);
        }
        if (isConnected()) {
            try {
                client.subscribe(topicFilter, 0);
            } catch (MqttException e) {
                listener.onConnectionLost("購読エラー: " + e);
            }
        }
    }

    /** 購読をやめる */
    public void unsubscribe(String topicFilter) {
        subscriptions.remove(topicFilter);
        if (isConnected()) {
            try {
                client.unsubscribe(topicFilter);
            } catch (MqttException e) {
                listener.onConnectionLost("購読解除エラー: " + e);
            }
        }
    }

    /** 送信する。retained = true にすると、ブローカーが最後の値を覚えておく */
    public void publish(String topic, String text, boolean retained) {
        if (!isConnected()) {
            return;
        }
        try {
            client.publish(topic, text.getBytes(StandardCharsets.UTF_8), 0, retained);
        } catch (MqttException e) {
            listener.onConnectionLost("送信エラー: " + e);
        }
    }

    /** 切断する */
    public void disconnect() {
        if (client == null) {
            return;
        }
        try {
            client.setCallback(null);
            if (client.isConnected()) {
                client.disconnect();
            }
        } catch (MqttException e) {
            // 切断時のエラーは無視してよい
        }
        client = null;
    }

    // 通信用のスレッドで呼ばれる → ui.post(…) で画面のスレッドに渡す
    private final MqttCallbackExtended callback = new MqttCallbackExtended() {
        @Override
        public void connectComplete(boolean reconnect, String serverURI) {
            for (String t : subscriptions) {
                try {
                    client.subscribe(t, 0);
                } catch (MqttException e) {
                    ui.post(() -> listener.onConnectionLost("購読エラー: " + e));
                }
            }
            ui.post(listener::onConnected);
        }

        @Override
        public void connectionLost(Throwable cause) {
            ui.post(() -> listener.onConnectionLost("切断(再接続を試みています)"));
        }

        @Override
        public void messageArrived(String topic, MqttMessage message) {
            String text = new String(message.getPayload(), StandardCharsets.UTF_8);
            ui.post(() -> listener.onMessage(topic, text));
        }

        @Override
        public void deliveryComplete(IMqttDeliveryToken token) {
        }
    };
}
