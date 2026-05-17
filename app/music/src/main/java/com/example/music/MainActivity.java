package com.example.music;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.os.Handler;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.SeekBar;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AppCompatDelegate;

import java.util.Locale;

public class MainActivity extends AppCompatActivity {

    Button button, btnNext, btnTheme;
    ImageView imageView;
    SeekBar seekBar;
    TextView txtTime;

    boolean isPlaying = false;
    Context context;

    SharedPreferences preferences;

    String nextImage =
            "https://abbasite.com/uploads/2018/04/262.jpg";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        context = this;

        preferences = getSharedPreferences("music", MODE_PRIVATE);

        button = findViewById(R.id.button);
        btnNext = findViewById(R.id.btnNext);
        btnTheme = findViewById(R.id.btnTheme);
        imageView = findViewById(R.id.imageView);
        seekBar = findViewById(R.id.seekBar);
        txtTime = findViewById(R.id.txtTime);

        String imageUrl =
                "https://static-cse.canva.com/blob/1379502/1600w-1Nr6gsUndKw.jpg";

        new MyThread(imageUrl, context).start();

        button.setOnClickListener(v -> {

            if (isPlaying) {

                if (MyService.mediaPlayer != null) {
                    MyService.mediaPlayer.pause();
                    isPlaying = false;
                    button.setText("Play");
                }

            } else {

                startService(new Intent(this, MyService.class));

                int savedPosition =
                        preferences.getInt("position", 0);

                if (MyService.mediaPlayer != null) {
                    MyService.mediaPlayer.seekTo(savedPosition);
                }

                isPlaying = true;
                button.setText("Pause");

                updateSeekBar();
            }
        });

        btnNext.setOnClickListener(v -> {

            new MyThread(nextImage, context).start();

            if (MyService.mediaPlayer != null) {
                MyService.mediaPlayer.seekTo(0);
                MyService.mediaPlayer.start();
            }
        });

        btnTheme.setOnClickListener(v -> {

            int mode =
                    AppCompatDelegate.getDefaultNightMode();

            if (mode == AppCompatDelegate.MODE_NIGHT_YES) {

                AppCompatDelegate.setDefaultNightMode(
                        AppCompatDelegate.MODE_NIGHT_NO);

            } else {

                AppCompatDelegate.setDefaultNightMode(
                        AppCompatDelegate.MODE_NIGHT_YES);
            }
        });

        seekBar.setOnSeekBarChangeListener(
                new SeekBar.OnSeekBarChangeListener() {

                    @Override
                    public void onProgressChanged(
                            SeekBar seekBar,
                            int progress,
                            boolean fromUser) {

                        if (fromUser &&
                                MyService.mediaPlayer != null) {

                            MyService.mediaPlayer.seekTo(progress);
                        }
                    }

                    @Override
                    public void onStartTrackingTouch(
                            SeekBar seekBar) {
                    }

                    @Override
                    public void onStopTrackingTouch(
                            SeekBar seekBar) {
                    }
                });
    }

    private void updateSeekBar() {

        Handler handler = new Handler();

        handler.postDelayed(new Runnable() {

            @Override
            public void run() {

                if (MyService.mediaPlayer != null) {

                    int current =
                            MyService.mediaPlayer.getCurrentPosition();

                    int duration =
                            MyService.mediaPlayer.getDuration();

                    seekBar.setMax(duration);
                    seekBar.setProgress(current);

                    txtTime.setText(formatTime(current));

                    preferences.edit()
                            .putInt("position", current)
                            .apply();
                }

                handler.postDelayed(this, 1000);
            }

        }, 0);
    }

    private String formatTime(int millis) {

        int seconds = millis / 1000;
        int minutes = seconds / 60;

        seconds = seconds % 60;

        return String.format(
                Locale.getDefault(),
                "%02d:%02d",
                minutes,
                seconds
        );
    }
}