package com.example.musicplayer;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Bundle;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Set;

public class FavoriteActivity extends AppCompatActivity {

    private RecyclerView rvSongs;
    private SongAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main); // Using same layout as main

        rvSongs = findViewById(R.id.rvSongs);
        rvSongs.setLayoutManager(new LinearLayoutManager(this));

        loadFavoriteSongs();
    }

    private void loadFavoriteSongs() {
        SharedPreferences prefs = getSharedPreferences("favorites", Context.MODE_PRIVATE);
        Set<String> favoriteUris = prefs.getStringSet("favorite_uris", new HashSet<>());

        ArrayList<Song> favoriteSongs = new ArrayList<>();
        for (Song song : MainActivity.allSongs) {
            if (favoriteUris.contains(song.getPath())) {
                favoriteSongs.add(song);
            }
        }

        adapter = new SongAdapter(this, favoriteSongs);
        rvSongs.setAdapter(adapter);
    }
}
