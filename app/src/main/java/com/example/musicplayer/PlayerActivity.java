package com.example.musicplayer;

import android.media.MediaPlayer;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.widget.ImageButton;
import android.widget.SeekBar;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import java.io.IOException;
import java.util.ArrayList;

public class PlayerActivity extends AppCompatActivity {

    private TextView titleText, artistText, currentTimeText, totalTimeText;
    private ImageButton playPauseBtn, nextBtn, prevBtn;
    private SeekBar seekBar;

    private MediaPlayer mediaPlayer;
    private Handler handler = new Handler();

    // Playlist data from MainActivity
    private ArrayList<Uri> songUris;
    private ArrayList<String> songTitles;
    private ArrayList<String> songArtists;
    private int currentIndex = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_player);

        // Bind views
        titleText = findViewById(R.id.songTitle);
        artistText = findViewById(R.id.songArtist);
        currentTimeText = findViewById(R.id.currentTime);
        totalTimeText = findViewById(R.id.totalTime);
        playPauseBtn = findViewById(R.id.playPauseBtn);
        nextBtn = findViewById(R.id.nextBtn);
        prevBtn = findViewById(R.id.prevBtn);
        seekBar = findViewById(R.id.seekBar);

        // Get data from Intent
        songUris = getIntent().getParcelableArrayListExtra("songUris");
        songTitles = getIntent().getStringArrayListExtra("songTitles");
        songArtists = getIntent().getStringArrayListExtra("songArtists");
        currentIndex = getIntent().getIntExtra("index", -1);
        playSong(currentIndex);

        // Play/Pause button
        playPauseBtn.setOnClickListener(v -> {
            if (mediaPlayer != null) {
                if (mediaPlayer.isPlaying()) {
                    mediaPlayer.pause();
                    playPauseBtn.setImageResource(R.drawable.ic_play); // use play icon
                } else {
                    mediaPlayer.start();
                    playPauseBtn.setImageResource(R.drawable.ic_pause); // use pause icon
                }
            }
        });

        // Next button
        nextBtn.setOnClickListener(v -> {
            if (currentIndex < songUris.size() - 1) {
                currentIndex++;
            } else {
                currentIndex = 0; // loop to first
            }
            playSong(currentIndex);
        });

        // Previous button
        prevBtn.setOnClickListener(v -> {
            if (currentIndex > 0) {
                currentIndex--;
            } else {
                currentIndex = songUris.size() - 1; // loop to last
            }
            playSong(currentIndex);
        });

        // SeekBar change
        seekBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                if (fromUser && mediaPlayer != null) {
                    mediaPlayer.seekTo(progress);
                }
            }

            @Override public void onStartTrackingTouch(SeekBar seekBar) {}
            @Override public void onStopTrackingTouch(SeekBar seekBar) {}
        });
    }

    private void playSong(int index) {
        // Stop old song
        if (mediaPlayer != null) {
            mediaPlayer.stop();
            mediaPlayer.release();
        }

        Uri uri = songUris.get(index);
        String title = songTitles.get(index);
        String artist = songArtists.get(index);

        titleText.setText(title);
        artistText.setText(artist);

        mediaPlayer = new MediaPlayer();
        try {
            mediaPlayer.setDataSource(this, uri);
            mediaPlayer.prepare();
            mediaPlayer.start();
            playPauseBtn.setImageResource(R.drawable.ic_pause);
        } catch (IOException e) {
            e.printStackTrace();
        }

        // Update SeekBar
        seekBar.setMax(mediaPlayer.getDuration());
        totalTimeText.setText(formatTime(mediaPlayer.getDuration()));

        // Update progress every second
        handler.postDelayed(updateSeekBar, 1000);

        // Play next automatically when finished
        mediaPlayer.setOnCompletionListener(mp -> nextBtn.performClick());
    }

    private Runnable updateSeekBar = new Runnable() {
        @Override
        public void run() {
            if (mediaPlayer != null) {
                seekBar.setProgress(mediaPlayer.getCurrentPosition());
                currentTimeText.setText(formatTime(mediaPlayer.getCurrentPosition()));
                handler.postDelayed(this, 1000);
            }
        }
    };

    private String formatTime(int millis) {
        int minutes = (millis / 1000) / 60;
        int seconds = (millis / 1000) % 60;
        return String.format("%02d:%02d", minutes, seconds);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (mediaPlayer != null) {
            mediaPlayer.release();
            mediaPlayer = null;
        }
        handler.removeCallbacks(updateSeekBar);
    }
}
