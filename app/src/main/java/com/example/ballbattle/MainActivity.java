package com.example.ballbattle;

import static com.example.ballbattle.Battle.*;

import android.app.*;
import android.content.Intent;
import android.graphics.*;
import android.os.Bundle;
import android.view.*;
import android.widget.*;
import java.util.*;

public class MainActivity extends GamePage {
  @Override
  protected void onCreate(Bundle state) {
    super.onCreate(state);
    setContentView(R.layout.activity_main);
    TextView title = findViewById(R.id.wordmark);
    title.addOnLayoutChangeListener(
        (v, l, t, r, b, ol, ot, or, ob) -> {
          float height = b - t;
          if (height > 0)
            title
                .getPaint()
                .setShader(
                    new LinearGradient(
                        0,
                        height * .25f,
                        0,
                        height * .8f,
                        new int[] {0xffffffff, 0xffe8e8e6, 0xffadb6bd},
                        null,
                        Shader.TileMode.CLAMP));
        });
    click(R.id.free, () -> select(0));
    click(R.id.random, () -> select(1));
    click(R.id.chaos, () -> select(2));
    click(R.id.guide, () -> startActivity(new Intent(this, GuideActivity.class)));
    click(R.id.settings, () -> startActivity(new Intent(this, SettingsActivity.class)));
  }

  void select(int mode) {
    startActivity(new Intent(this, SelectActivity.class).putExtra(MODE, mode));
  }
}
