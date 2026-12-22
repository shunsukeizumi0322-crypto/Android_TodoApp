package com.example.myapplication;

import android.content.res.ColorStateList;
import android.graphics.Color;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.TextView;
import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

public class MainActivity extends AppCompatActivity {

    private int count = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        final TextView textView = findViewById(R.id.text_View);
        Button button = findViewById(R.id.button);
        final EditText editText = findViewById(R.id.EditText);
        final TextView countText = findViewById(R.id.countText);
        Button buttonPlus = findViewById(R.id.buttonPlus);
        Button buttonMinus = findViewById(R.id.buttonMinus);
        Button buttonReset = findViewById(R.id.buttonReset);
        CheckBox checkBox = findViewById(R.id.checkBox);

        textView.setText("Androidへようこそ");

        button.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                String name = editText.getText().toString();
                textView.setText("こんにちは" + name + "さん！");
            }
        });

        buttonPlus.setOnClickListener(v -> {
            count++;
            countText.setText(String.valueOf(count));
        });

        buttonMinus.setOnClickListener(v -> {
            count--;
            countText.setText(String.valueOf(count));
        });

        buttonReset.setOnClickListener(v -> {
            count = 0;
            countText.setText(String.valueOf(count));
        });

        checkBox.setOnCheckedChangeListener((buttonView, isChecked) -> {
            if (isChecked) {
                countText.setTextColor(Color.RED);
            } else {
                countText.setTextColor(Color.BLACK);
            }
        });
    }
}