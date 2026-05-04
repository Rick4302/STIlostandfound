package com.example.stilostandfound;

import android.content.Intent;
import android.os.Bundle;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

public class MainActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        ThemeHelper.applyTheme(this);
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);

        // If user is already logged in, skip the landing page entirely
        FirebaseUser currentUser = FirebaseAuth.getInstance().getCurrentUser();
        if (currentUser != null) {
            startActivity(new Intent(this, LoginActivity.class));
            finish();
            return;
        }

        // "Get Started" → LoginActivity
        findViewById(R.id.btnGetStarted).setOnClickListener(v ->
                startActivity(new Intent(this, LoginActivity.class))
        );

        // "Browse as Guest" → DashboardActivity (guest mode)
        findViewById(R.id.btnGuestSplash).setOnClickListener(v -> {
            Intent intent = new Intent(this, DashboardActivity.class);
            intent.putExtra("isGuest", true);
            startActivity(intent);
        });
    }
}