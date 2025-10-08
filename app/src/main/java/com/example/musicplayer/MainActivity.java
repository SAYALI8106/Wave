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
import androidx.appcompat.widget.SearchView;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;

public class MainActivity extends AppCompatActivity {

    private RecyclerView rvSongs;
    private TextView tvNowPlaying;
    private ImageButton btnPlayPause;
    private SearchView searchView;

    private final ArrayList<String> songTitles = new ArrayList<>();
    private final ArrayList<String> songArtists = new ArrayList<>();
    private final ArrayList<Uri> songUris = new ArrayList<>();

    private final ArrayList<String> filteredTitles = new ArrayList<>();
    private final ArrayList<String> filteredArtists = new ArrayList<>();
    private final ArrayList<Uri> filteredUris = new ArrayList<>();

    private SongAdapter adapter;

    private ActivityResultLauncher<String> singlePermissionLauncher;
    private ActivityResultLauncher<String[]> multiplePermissionsLauncher;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        rvSongs = findViewById(R.id.rvSongs);
        tvNowPlaying = findViewById(R.id.tvNowPlaying);
        btnPlayPause = findViewById(R.id.btnPlayPause);
        searchView = findViewById(R.id.searchView);

        rvSongs.setLayoutManager(new LinearLayoutManager(this));

        setupPermissionLaunchers();
        requestAudioPermissionAndLoad();

        btnPlayPause.setOnClickListener(v ->
                Toast.makeText(this, "Open Player to control music", Toast.LENGTH_SHORT).show());

        setupSearchFunctionality();
    }

    private void setupPermissionLaunchers() {
        singlePermissionLauncher =
                registerForActivityResult(new ActivityResultContracts.RequestPermission(), isGranted -> {
                    if (isGranted) loadSongs();
                    else Toast.makeText(this, "Permission denied", Toast.LENGTH_SHORT).show();
                });

        multiplePermissionsLauncher =
                registerForActivityResult(new ActivityResultContracts.RequestMultiplePermissions(), result -> {
                    boolean granted = false;
                    for (Boolean b : result.values()) if (b != null && b) granted = true;
                    if (granted) loadSongs();
                    else Toast.makeText(this, "Permission denied", Toast.LENGTH_SHORT).show();
                });
    }

    private void requestAudioPermissionAndLoad() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_MEDIA_AUDIO)
                    == PackageManager.PERMISSION_GRANTED)
                loadSongs();
            else
                singlePermissionLauncher.launch(Manifest.permission.READ_MEDIA_AUDIO);
        } else {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_EXTERNAL_STORAGE)
                    == PackageManager.PERMISSION_GRANTED)
                loadSongs();
            else
                multiplePermissionsLauncher.launch(new String[]{Manifest.permission.READ_EXTERNAL_STORAGE});
        }
    }

    private void loadSongs() {
        songTitles.clear();
        songArtists.clear();
        songUris.clear();

        String[] projection = {
                MediaStore.Audio.Media._ID,
                MediaStore.Audio.Media.TITLE,
                MediaStore.Audio.Media.ARTIST,
                MediaStore.Audio.Media.IS_MUSIC
        };

        String selection = MediaStore.Audio.Media.IS_MUSIC + "!= 0";

        try (Cursor cursor = getContentResolver().query(
                MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                projection,
                selection,
                null,
                MediaStore.Audio.Media.TITLE + " ASC"
        )) {
            if (cursor != null) {
                int idCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID);
                int titleCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE);
                int artistCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST);

                while (cursor.moveToNext()) {
                    long id = cursor.getLong(idCol);
                    String title = cursor.getString(titleCol);
                    String artist = cursor.getString(artistCol);
                    Uri uri = Uri.withAppendedPath(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, String.valueOf(id));

                    songTitles.add(title);
                    songArtists.add(artist);
                    songUris.add(uri);
                }
            }
        } catch (Exception e) {
            Toast.makeText(this, "Error: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }

        filteredTitles.clear();
        filteredArtists.clear();
        filteredUris.clear();
        filteredTitles.addAll(songTitles);
        filteredArtists.addAll(songArtists);
        filteredUris.addAll(songUris);

        adapter = new SongAdapter(this, filteredTitles, filteredArtists, filteredUris, this::playSong);
        rvSongs.setAdapter(adapter);
    }

    private void setupSearchFunctionality() {
        searchView.setOnQueryTextListener(new SearchView.OnQueryTextListener() {
            @Override
            public boolean onQueryTextSubmit(String query) {
                filterSongs(query);
                return true;
            }

            @Override
            public boolean onQueryTextChange(String newText) {
                filterSongs(newText);
                return true;
            }
        });
    }

    private void filterSongs(String query) {
        filteredTitles.clear();
        filteredArtists.clear();
        filteredUris.clear();

        if (query == null || query.trim().isEmpty()) {
            filteredTitles.addAll(songTitles);
            filteredArtists.addAll(songArtists);
            filteredUris.addAll(songUris);
        } else {
            String lower = query.toLowerCase();
            for (int i = 0; i < songTitles.size(); i++) {
                if (songTitles.get(i).toLowerCase().contains(lower) ||
                        songArtists.get(i).toLowerCase().contains(lower)) {
                    filteredTitles.add(songTitles.get(i));
                    filteredArtists.add(songArtists.get(i));
                    filteredUris.add(songUris.get(i));
                }
            }
        }

        adapter.notifyDataSetChanged();
    }

    private void playSong(int index) {
        if (index < 0 || index >= filteredUris.size()) return;

        Uri uri = filteredUris.get(index);
        int actualIndex = songUris.indexOf(uri);

        Intent i = new Intent(this, PlayerActivity.class);
        i.putExtra("index", actualIndex);
        i.putParcelableArrayListExtra("songUris", songUris);
        i.putStringArrayListExtra("songTitles", songTitles);
        i.putStringArrayListExtra("songArtists", songArtists);
        startActivity(i);
    }
}
