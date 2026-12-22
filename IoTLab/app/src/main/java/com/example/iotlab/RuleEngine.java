package com.example.iotlab;

/**
 * 第2回 総合課題: 自動制御のルール(ひな形)
 *
 * 本来はクラウド上で動く「ルールエンジン」の役です。
 * ダッシュボードの「自動制御」をONにすると、温度が届くたびに decide() が呼ばれ、
 * 戻り値が今のLEDの状態と違うときだけ、デバイスへ led/set の命令が送られます。
 *
 * 「// TODO」の部分を完成させてください。
 *   【基本】 28℃以上なら "ON"、28℃未満なら "OFF" を返す
 *   【応用】 makeAlert() で、通知メッセージを作る
 *   【発展】 ONは28℃以上、OFFは27℃以下にする(ヒステリシス)
 */
public class RuleEngine {

    public static final double ON_TEMP = 28.0;    // この温度以上で ON
    public static final double OFF_TEMP = 27.0;   // 【発展】この温度以下で OFF

    /**
     * 温度を見て、LEDへの命令を決める
     *
     * @param temp    届いた温度(℃)
     * @param current 今のLEDの状態("ON" / "OFF"。まだ分からないときは null)
     * @return "ON" か "OFF"。何も変えないときは null
     */
    public String decide(double temp, String current) {
        // TODO【基本】temp と ON_TEMP を比べて、"ON" または "OFF" を返す

        // TODO【発展】ON_TEMP と OFF_TEMP の間のときは、current(今の状態)を返す

        return null;
    }

    /**
     * 【応用】LEDを切り替えたときに、ダッシュボードへ出す通知の文を作る
     *
     * @param command 送った命令("ON" / "OFF")
     * @param temp    そのときの温度
     * @return 通知の文。通知しないときは null
     */
    public String makeAlert(String command, double temp) {
        // TODO【応用】例: "温度が 28.3℃ になりました。LEDを点灯して警告します"
        return null;
    }
}
