package com.example.todoapp;

import android.content.SharedPreferences;
import android.os.Bundle;
import android.text.TextUtils;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import java.util.ArrayList;
import java.util.Arrays;

public class MainActivity extends AppCompatActivity {

    private final ArrayList<String> tasks = new ArrayList<>();
    private ArrayAdapter<String> adapter;
    private static final String PREFS_NAME = "TodoPrefs";
    private static final String KEY_TASKS = "tasks";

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
        EditText editTask = findViewById(R.id.editTask);
        Button buttonAdd = findViewById(R.id.buttonAdd);
        ListView listView = findViewById(R.id.listView);

        listView.setOnItemClickListener((parent,view,position,id) -> {
            EditText editText = new EditText(this);
            editText.setText(tasks.get(position));
            AlertDialog dialog = new AlertDialog.Builder(this)
                    .setTitle("タスクの編集")
                    .setView(editText)
                    .setPositiveButton("保存",(d,w) -> {
                        String text = editText.getText().toString();
                        tasks.set(position, text);
                        onTasksChanged();
                        Toast.makeText(this, "保存しました", Toast.LENGTH_SHORT).show();
                    })
                    .setNegativeButton("キャンセル",null)
                    .create();
            dialog.show();
        });

        listView.setOnItemLongClickListener((parent, view, position, id) -> {
            String taskName = tasks.get(position);
            AlertDialog dialog = new AlertDialog.Builder(this)
                    .setTitle("削除の確認")
                    .setMessage(taskName + "を削除しますか？")
                    .setPositiveButton("削除",(d,w) -> {
                        tasks.remove(position);
                        onTasksChanged();
                        Toast.makeText(this, "削除しました", Toast.LENGTH_SHORT).show();
                    })
                    .setNegativeButton("キャンセル",null)
                    .create();
            dialog.show();
            return true;
        });

        loadTasks();    //追加
        adapter = new ArrayAdapter<>(this, android.R.layout.simple_list_item_1,tasks);
        listView.setAdapter(adapter);
        updateCount();
        buttonAdd.setOnClickListener(v -> {
            String task = editTask.getText().toString();
            if (task.isEmpty()) {
                Toast.makeText(this, "タスクを入力してください",
                        Toast.LENGTH_SHORT).show();
                return;
            }
            tasks.add(task);
            editTask.setText("");
            onTasksChanged();
        });
    }

    private void updateCount() {
        TextView textCount = findViewById(R.id.textCount);
        textCount.setText("タスク数:" + tasks.size() + " 件");
    }

    private void onTasksChanged() {
        adapter.notifyDataSetChanged();
        saveTasks();
        updateCount();
    }

    private void saveTasks() {
        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        prefs.edit().putString(KEY_TASKS, TextUtils.join("\n",tasks)).apply();
    }

    private void loadTasks() {
        SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        String saved = prefs.getString(KEY_TASKS, "");
        if (!saved.isEmpty()) {
            tasks.addAll(Arrays.asList(saved.split("\n")));
        }
    }
}