package com.example.musicplayer;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.MediaStore;
import android.widget.ImageButton;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;

public class MainActivity extends AppCompatActivity {

    private RecyclerView rvSongs;
    private TextView tvNowPlaying;
    private ImageButton btnPlayPause;

    private final ArrayList<String> songTitles = new ArrayList<>();
    private final ArrayList<String> songArtists = new ArrayList<>();
    private final ArrayList<Uri> songUris = new ArrayList<>();

    private int currentIndex = -1;

    private ActivityResultLauncher<String> singlePermissionLauncher;
    private ActivityResultLauncher<String[]> multiplePermissionsLauncher;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        rvSongs = findViewById(R.id.rvSongs);
        tvNowPlaying = findViewById(R.id.tvNowPlaying);
        btnPlayPause = findViewById(R.id.btnPlayPause);

        rvSongs.setLayoutManager(new LinearLayoutManager(this));

        setupPermissionLaunchers();
        requestAudioPermissionAndLoad();

        // Bottom bar play/pause button (works only if a song is already playing in PlayerActivity)
        btnPlayPause.setOnClickListener(v -> {
            Toast.makeText(this, "Open Player to control music", Toast.LENGTH_SHORT).show();
        });
    }

    /* -------------------- Permissions -------------------- */

    private void setupPermissionLaunchers() {
        singlePermissionLauncher =
                registerForActivityResult(new ActivityResultContracts.RequestPermission(), isGranted -> {
                    if (isGranted) {
                        loadSongs();
                    } else {
                        Toast.makeText(this, "Permission denied. Cannot show audio files.", Toast.LENGTH_SHORT).show();
                    }
                });

        multiplePermissionsLauncher =
                registerForActivityResult(new ActivityResultContracts.RequestMultiplePermissions(), result -> {
                    boolean anyGranted = false;
                    for (Boolean granted : result.values()) {
                        if (granted != null && granted) {
                            anyGranted = true;
                            break;
                        }
                    }
                    if (anyGranted) {
                        loadSongs();
                    } else {
                        Toast.makeText(this, "Permission denied. Cannot show audio files.", Toast.LENGTH_SHORT).show();
                    }
                });
    }

    private void requestAudioPermissionAndLoad() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_MEDIA_AUDIO)
                    == PackageManager.PERMISSION_GRANTED) {
                loadSongs();
            } else {
                singlePermissionLauncher.launch(Manifest.permission.READ_MEDIA_AUDIO);
            }
        } else {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_EXTERNAL_STORAGE)
                    == PackageManager.PERMISSION_GRANTED) {
                loadSongs();
            } else {
                multiplePermissionsLauncher.launch(new String[]{Manifest.permission.READ_EXTERNAL_STORAGE});
            }
        }
    }

    /* -------------------- Media Loading -------------------- */

    private void loadSongs() {
        songTitles.clear();
        songArtists.clear();
        songUris.clear();

        String[] projection = new String[] {
                MediaStore.Audio.Media._ID,
                MediaStore.Audio.Media.TITLE,
                MediaStore.Audio.Media.ARTIST,
                MediaStore.Audio.Media.IS_MUSIC
        };

        String selection = MediaStore.Audio.Media.IS_MUSIC + "!= 0";
        String sortOrder = MediaStore.Audio.Media.TITLE + " ASC";

        try (Cursor cursor = getContentResolver().query(
                MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                projection,
                selection,
                null,
                sortOrder
        )) {
            if (cursor != null) {
                int idCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID);
                int titleCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE);
                int artistCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST);

                while (cursor.moveToNext()) {
                    long id = cursor.getLong(idCol);
                    String title = cursor.getString(titleCol);
                    String artist = cursor.getString(artistCol);

                    Uri contentUri = Uri.withAppendedPath(
                            MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, String.valueOf(id)
                    );

                    songTitles.add(title);
                    songArtists.add(artist);
                    songUris.add(contentUri);
                }
            }
        } catch (Exception e) {
            Toast.makeText(this, "Failed to read media: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }

        SongAdapter adapter = new SongAdapter(this, songTitles, songArtists, songUris, this::playSong);
        rvSongs.setAdapter(adapter);
    }

    /* -------------------- Playback -------------------- */
    // 🔹 NEW VERSION: Opens PlayerActivity instead of playing here
    private void playSong(int index) {
        if (index < 0 || index >= songUris.size()) return;

        Intent intent = new Intent(MainActivity.this, PlayerActivity.class);

        // send current index
        intent.putExtra("index", index);

        // send the lists
        intent.putParcelableArrayListExtra("songUris", songUris);
        intent.putStringArrayListExtra("songTitles", songTitles);
        intent.putStringArrayListExtra("songArtists", songArtists);

        startActivity(intent);
    }

}
