package com.um.floodwatch;

import android.os.Bundle;
import androidx.appcompat.app.AppCompatActivity;
import com.um.floodwatch.databinding.ActivityMainBinding;

public final class MainActivity extends AppCompatActivity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        ActivityMainBinding binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
    }
}
