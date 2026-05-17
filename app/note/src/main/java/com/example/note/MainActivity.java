package com.example.note;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AppCompatDelegate;

import android.app.AlertDialog;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Menu;
import android.widget.Button;
import android.widget.CalendarView;
import android.widget.EditText;
import android.widget.Toast;

import java.io.BufferedReader;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.Calendar;

public class MainActivity extends AppCompatActivity {

    CalendarView calendarView;
    EditText noteEditText;
    Button saveButton;
    Button todayButton;
    Button darkModeButton;
    String fileName;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Áp dụng chế độ tối đã lưu trước khi setContentView
        SharedPreferences pref = getPreferences(MODE_PRIVATE);
        int savedMode = pref.getInt("night_mode", AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM);
        AppCompatDelegate.setDefaultNightMode(savedMode);

        setContentView(R.layout.activity_main);

        calendarView = findViewById(R.id.calendarView);
        noteEditText = findViewById(R.id.noteEditText);
        saveButton = findViewById(R.id.saveButton);
        todayButton = findViewById(R.id.todayButton);
        darkModeButton = findViewById(R.id.darkModeButton);

        // ===== CÂU 1: Disable nút Lưu khi chưa nhập ghi chú =====
        saveButton.setEnabled(false);
        saveButton.setAlpha(0.5f);

        noteEditText.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                boolean hasText = s.toString().trim().length() > 0;
                saveButton.setEnabled(hasText);
                saveButton.setAlpha(hasText ? 1.0f : 0.5f);
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });

        // ===== CÂU 3: Dark mode button =====
        updateDarkModeButtonText(darkModeButton, savedMode);

        darkModeButton.setOnClickListener(view -> {
            int currentMode = AppCompatDelegate.getDefaultNightMode();
            int newMode;
            if (currentMode == AppCompatDelegate.MODE_NIGHT_YES) {
                newMode = AppCompatDelegate.MODE_NIGHT_NO;
            } else {
                newMode = AppCompatDelegate.MODE_NIGHT_YES;
            }
            AppCompatDelegate.setDefaultNightMode(newMode);
            getPreferences(MODE_PRIVATE).edit().putInt("night_mode", newMode).apply();
            updateDarkModeButtonText(darkModeButton, newMode);
        });

        // ===== Khôi phục ngày đã lưu =====
        int savedYear = pref.getInt("year", 0);
        if (savedYear != 0) {
            Calendar cal = Calendar.getInstance();
            cal.set(Calendar.YEAR, savedYear);
            cal.set(Calendar.MONTH, pref.getInt("month", 0));
            cal.set(Calendar.DAY_OF_MONTH, pref.getInt("dayOfMonth", 0));
            calendarView.setDate(cal.getTimeInMillis());
        }

        // ===== Xử lý chọn ngày trên CalendarView =====
        calendarView.setOnDateChangeListener((calendarView, year, month, dayOfMonth) -> {
            fileName = String.format("%02d_%02d_%04d", dayOfMonth, month + 1, year);
            noteEditText.setText("");

            SharedPreferences.Editor editor = getPreferences(MODE_PRIVATE).edit();
            editor.putInt("year", year).apply();
            editor.putInt("month", month).apply();
            editor.putInt("dayOfMonth", dayOfMonth).apply();

            loadNoteFromFile(fileName);
        });

        // ===== CÂU 2: Nút Hôm nay =====
        todayButton.setOnClickListener(view -> {
            Calendar today = Calendar.getInstance();
            calendarView.setDate(today.getTimeInMillis(), true, true);

            int year = today.get(Calendar.YEAR);
            int month = today.get(Calendar.MONTH);
            int day = today.get(Calendar.DAY_OF_MONTH);

            fileName = String.format("%02d_%02d_%04d", day, month + 1, year);
            noteEditText.setText("");

            SharedPreferences.Editor editor = getPreferences(MODE_PRIVATE).edit();
            editor.putInt("year", year).apply();
            editor.putInt("month", month).apply();
            editor.putInt("dayOfMonth", day).apply();

            loadNoteFromFile(fileName);
        });

        // ===== CÂU 5: Nút Lưu gọi API =====
        saveButton.setOnClickListener(view -> {
            String noteContent = noteEditText.getText().toString();

            new Thread(() -> {
                try {
                    URL url = new URL("https://dummyjson.com/todos/add");
                    HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                    conn.setRequestMethod("POST");
                    conn.setRequestProperty("Content-Type", "application/json");
                    conn.setDoOutput(true);

                    String jsonBody = String.format(
                            "{\"todo\": \"%s\", \"completed\": false, \"userId\": 1}",
                            noteContent.replace("\"", "\\\"")
                    );

                    OutputStream os = conn.getOutputStream();
                    os.write(jsonBody.getBytes(StandardCharsets.UTF_8));
                    os.close();

                    int responseCode = conn.getResponseCode();

                    runOnUiThread(() -> {
                        if (responseCode == HttpURLConnection.HTTP_OK ||
                                responseCode == HttpURLConnection.HTTP_CREATED) {
                            new AlertDialog.Builder(MainActivity.this)
                                    .setMessage("Đã lưu ghi chú thành công")
                                    .setPositiveButton("OK", null)
                                    .show();
                        } else {
                            Toast.makeText(this, "Lỗi khi lưu ghi chú: " + responseCode,
                                    Toast.LENGTH_LONG).show();
                        }
                    });

                    conn.disconnect();
                } catch (IOException e) {
                    e.printStackTrace();
                    runOnUiThread(() ->
                            Toast.makeText(this, "Lỗi kết nối mạng", Toast.LENGTH_LONG).show()
                    );
                }
            }).start();
        });
    }

    // ===== Hàm đọc ghi chú từ file =====
    private void loadNoteFromFile(String fileName) {
        try {
            FileInputStream fis = openFileInput(fileName);
            InputStreamReader isr = new InputStreamReader(fis);
            BufferedReader bufferedReader = new BufferedReader(isr);
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = bufferedReader.readLine()) != null) {
                sb.append(line).append("\n");
            }
            fis.close();
            noteEditText.setText(sb);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    // ===== Hàm cập nhật text nút Dark Mode =====
    private void updateDarkModeButtonText(Button btn, int mode) {
        if (mode == AppCompatDelegate.MODE_NIGHT_YES) {
            btn.setText("☀️ Sáng");
        } else {
            btn.setText("🌙 Tối");
        }
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        menu.add("12");
        return super.onCreateOptionsMenu(menu);
    }
}