package com.example.iotlab;

import java.util.Random;

/**
 * 仮想の温湿度センサ
 * スマホには温度・湿度センサがない機種が多いので、それらしい値をプログラムで作ります。
 * ゆっくりした波 + 小さなゆらぎ(ノイズ)で、本物のセンサのように少しずつ変化します。
 */
public class VirtualSensor {

    private final double baseTemp;
    private final double baseHum;
    private final long start = System.currentTimeMillis();
    private final Random random = new Random();
    private double temp;
    private double hum;
    private double heat = 0;   // 外から加えた熱(テスト用)

    public VirtualSensor(double baseTemp, double baseHum) {
        this.baseTemp = baseTemp;
        this.baseHum = baseHum;
        this.temp = baseTemp;
        this.hum = baseHum;
    }

    /** 温度を一時的に上げる(エアコン故障などを再現するテスト用) */
    public void addHeat(double degree) {
        heat += degree;
    }

    /** 値を1回読み取る(呼ぶたびに少しずつ変化する) */
    public void read() {
        double t = (System.currentTimeMillis() - start) / 1000.0;
        double wave = 1.5 * Math.sin(t / 30);
        temp += (baseTemp + wave + heat - temp) * 0.3 + (random.nextDouble() - 0.5) * 0.4;
        hum += (baseHum - wave * 2 - hum) * 0.3 + (random.nextDouble() - 0.5);
        hum = Math.max(0, Math.min(100, hum));
        heat *= 0.92;   // 加えた熱は少しずつ冷める
    }

    /** 温度(℃、小数第1位で丸める) */
    public double getTemperature() {
        return Math.round(temp * 10) / 10.0;
    }

    /** 湿度(%、小数第1位で丸める) */
    public double getHumidity() {
        return Math.round(hum * 10) / 10.0;
    }
}
