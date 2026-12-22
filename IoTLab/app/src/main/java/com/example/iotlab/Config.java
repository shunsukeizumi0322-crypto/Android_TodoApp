package com.example.iotlab;

/**
 * 講義全体の設定
 * ★ STUDENT_ID だけは必ず自分の学籍番号に書き換えてください。
 *   (公開ブローカーは世界中の人が使うので、トピックが他の人とぶつからないようにするため)
 */
public final class Config {

    // ★自分の学籍番号などに変更する(半角英数字のみ)
    public static final String STUDENT_ID = "219179";

    // ---- ブローカー(クラウド側の受け口) ----
    // 無料の公開ブローカー(EMQX社が学習・テスト用に公開しているもの)
    //public static final String BROKER = "tcp://broker.emqx.io:1883";
    // 1883番ポートがつながらない回線では、WebSocket に切り替える:
    public static final String BROKER = "ws://broker.emqx.io:8083/mqtt";
    // 予備のブローカー(EMQXが使えないとき):
    // public static final String BROKER = "tcp://test.mosquitto.org:1883";

    // ---- トピック ----
    // この講義専用の先頭の名前。トピックは「androidiot/学籍番号/種類」の形にする
    public static final String TOPIC_ROOT = "androidiot";

    private Config() {
    }

    /** 例: topic("s001", "sensor") → "androidiot/s001/sensor" */
    public static String topic(String studentId, String name) {
        return TOPIC_ROOT + "/" + studentId + "/" + name;
    }

    /** 例: myTopic("sensor") → "androidiot/(自分の学籍番号)/sensor" */
    public static String myTopic(String name) {
        return topic(STUDENT_ID, name);
    }
}
