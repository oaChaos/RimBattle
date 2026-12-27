package com.example.ballbattle;

import static com.example.ballbattle.Battle.*;

import android.app.*;
import android.graphics.*;
import android.os.Bundle;
import android.view.*;
import android.widget.*;
import java.util.*;

public class SettingsActivity extends GamePage {
  @Override
  protected void onCreate(Bundle state) {
    super.onCreate(state);
    setContentView(R.layout.activity_settings);
    options();
    toggle(R.id.digits, DIGITS);
    click(R.id.back, this::finish);
    click(R.id.home, this::finish);
  }
}
