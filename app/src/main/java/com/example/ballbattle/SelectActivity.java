package com.example.ballbattle;

import static com.example.ballbattle.Battle.*;

import android.app.*;
import android.content.Intent;
import android.graphics.*;
import android.os.Bundle;
import android.view.*;
import android.widget.*;
import java.util.*;

public class SelectActivity extends GamePage {
  int mode;
  int[] roster;
  final Random random = new Random();
  CharacterAdapter adapter;

  @Override
  protected void onCreate(Bundle state) {
    super.onCreate(state);
    setContentView(R.layout.activity_select);
    mode = getIntent().getIntExtra(MODE, 0);
    roster = state == null ? null : state.getIntArray(ROSTER);
    if (roster == null) {
      roster = mode == 2 ? new int[] {0, 1, 2, 3, 4, 5} : new int[] {0, 5};
      if (mode == 1) shuffle();
    }
    ((TextView) findViewById(R.id.back)).setText("‹   " + MODES[mode]);
    click(R.id.back, this::finish);
    ((TextView) findViewById(R.id.hint))
        .setText(
            mode == 1 ? "双方随机抽取，允许相同角色" : mode == 2 ? "角色不可重复。点击卡片可更换或交换位置。" : "点击卡片更换角色，允许相同角色。");
    GridView grid = findViewById(R.id.grid);
    adapter = new CharacterAdapter(this);
    grid.setAdapter(adapter);
    if (mode != 1) grid.setOnItemClickListener((parent, view, pos, id) -> pick(pos));
    if (mode == 0) findViewById(R.id.shuffle).setVisibility(View.GONE);
    click(
        R.id.shuffle,
        () -> {
          shuffle();
          setup();
        });
    options();
    setup();
    click(
        R.id.start,
        () -> {
          Intent fight = new Intent(this, BattleActivity.class);
          fight
              .putExtra(MODE, mode)
              .putExtra(ROSTER, roster.clone())
              .putExtra(MAP, prefs.getInt(MAP, 0))
              .putExtra(COMMON, prefs.getBoolean(COMMON, true))
              .putExtra(DIGITS, prefs.getBoolean(DIGITS, true));
          startActivityForResult(fight, 10);
        });
  }

  @Override
  protected void onSaveInstanceState(Bundle state) {
    super.onSaveInstanceState(state);
    state.putIntArray(ROSTER, roster);
  }

  @Override
  protected void onActivityResult(int request, int code, Intent data) {
    super.onActivityResult(request, code, data);
    if (request == 10 && code == RESULT_OK && data != null && data.hasExtra(ROSTER)) {
      roster = data.getIntArrayExtra(ROSTER);
      setup();
    }
  }

  void setup() {
    LinearLayout counts = findViewById(R.id.counts);
    counts.removeAllViews();
    if (mode == 2)
      for (int i = 3; i <= 6; i++) {
        final int n = i;
        share(counts, button(n + "人", roster.length == n, () -> resize(n)));
      }
    adapter.notifyDataSetChanged();
  }

  void resize(int n) {
    int old = roster.length;
    roster = Arrays.copyOf(roster, n);
    boolean[] used = new boolean[6];
    for (int i = 0; i < Math.min(n, old); i++) used[roster[i]] = true;
    for (int i = old; i < n; i++) {
      int k = 0;
      while (used[k]) k++;
      roster[i] = k;
      used[k] = true;
    }
    setup();
  }

  void shuffle() {
    ArrayList<Integer> choices = new ArrayList<>(Arrays.asList(0, 1, 2, 3, 4, 5));
    Collections.shuffle(choices, random);
    for (int i = 0; i < roster.length; i++)
      roster[i] = mode == 2 ? choices.get(i) : random.nextInt(6);
  }

  void pick(int slot) {
    ArrayList<Integer> ids = new ArrayList<>();
    ArrayList<String> names = new ArrayList<>();
    for (int k = 0; k < 6; k++) {
      String label = roles[k].name;
      if (mode == 2)
        for (int i = 0; i < roster.length; i++)
          if (i != slot && roster[i] == k) label += "    ↔ " + (i + 1) + "号";
      ids.add(k);
      names.add(label);
    }
    new AlertDialog.Builder(this)
        .setTitle("选择 " + (slot + 1) + " 号角色")
        .setItems(
            names.toArray(new String[0]),
            (d, i) -> {
              int choice = ids.get(i);
              if (mode == 2)
                for (int j = 0; j < roster.length; j++)
                  if (roster[j] == choice) roster[j] = roster[slot];
              roster[slot] = choice;
              setup();
            })
        .show();
  }
}
