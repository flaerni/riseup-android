package com.loris.riseup;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.widget.ImageView;

import androidx.appcompat.app.AppCompatActivity;

public class MainActivity extends AppCompatActivity {


    ImageView floFace;

    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.welcome_screen);
        floFace = findViewById(R.id.titleImage);
        floFace.setImageResource(R.drawable.floface);
        Handler handler = new Handler();
        handler.postDelayed(proceedToApp, 1000);


    }

    private Runnable proceedToApp;

    {
        proceedToApp = new Runnable() {
            @Override
            public void run() {
                Intent intent = new Intent(MainActivity.this, AlarmCenter.class);
                startActivity(intent);
            }
        };
    }


}
