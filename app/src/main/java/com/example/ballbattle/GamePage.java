package com.example.ballbattle;

import static com.example.ballbattle.Battle.*;

import android.app.*;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.*;
import android.widget.*;
import java.util.*;

/** 统一深色主题、只读资源与页面参数名。战局状态只属于 BattleActivity。 */
abstract class GamePage extends Activity {
  static final int BG = 0xff111920,
      CARD = 0xff24313d,
      TEXT = 0xfff5f4ee,
      MUTED = 0xffafbfcc,
      ACCENT = 0xff9bd2c9;
  static final String[] MODES = {"自由对战", "随机对战", "大乱斗"};

  static final String MODE = "mode",
      MAP = "map",
      ROSTER = "roster",
      COMMON = "items",
      DIGITS = "digits";
  private static Art cache;
  private static Role[] config;
  Role[] roles;
  Art art;
  SharedPreferences prefs;

  @Override
  protected void onCreate(Bundle state) {
    super.onCreate(state);
    getWindow().setStatusBarColor(BG);
    getWindow().setNavigationBarColor(BG);
    prefs = getSharedPreferences("options", MODE_PRIVATE);
    try {
      if (config == null) config = Roster.read(getAssets().open("characters.json"));
      if (cache == null) cache = new Art(getAssets());
      roles = config;
      art = cache;
    } catch (Exception e) {
      throw new IllegalStateException("角色资源读取失败", e);
    }
  }

  void click(int id, Runnable action) {
    findViewById(id).setOnClickListener(v -> action.run());
  }

  void home() {
    startActivity(
        new Intent(this, MainActivity.class)
            .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP));
    finish();
  }

  void options() {
    TextView m = findViewById(R.id.map);
    m.setText("地图   ·   " + MAPS[prefs.getInt(MAP, 0)] + "    ›");
    click(
        R.id.map,
        () ->
            new AlertDialog.Builder(this)
                .setTitle("选择地图")
                .setItems(
                    new String[] {"平原   标准移速", "沼泽   移速 −25%", "冰原   移速 +25%"},
                    (d, i) -> {
                      prefs.edit().putInt(MAP, i).apply();
                      m.setText("地图   ·   " + MAPS[i] + "    ›");
                    })
                .show());
    toggle(R.id.items, COMMON);
  }

  void toggle(int id, String key) {
    Switch s = findViewById(id);
    s.setChecked(prefs.getBoolean(key, true));
    s.setOnCheckedChangeListener((v, on) -> prefs.edit().putBoolean(key, on).apply());
  }

  int dp(int v) {
    return Math.round(v * getResources().getDisplayMetrics().density);
  }

  LinearLayout column() {
    LinearLayout l = new LinearLayout(this);
    l.setOrientation(LinearLayout.VERTICAL);
    return l;
  }

  LinearLayout row() {
    LinearLayout l = new LinearLayout(this);
    l.setGravity(Gravity.CENTER_VERTICAL);
    return l;
  }

  GradientDrawable fill(int color) {
    GradientDrawable g = new GradientDrawable();
    g.setColor(color);
    g.setCornerRadius(dp(7));
    if (color == CARD) g.setStroke(dp(1), 0xff445563);
    return g;
  }

  TextView text(String s, int size, int color) {
    TextView t = new TextView(this);
    t.setText(s);
    t.setTextSize(size);
    t.setTextColor(color);
    t.setPadding(dp(5), dp(6), dp(5), dp(6));
    t.setGravity(Gravity.CENTER_VERTICAL);
    return t;
  }

  TextView button(String s, boolean highlight, Runnable click) {
    TextView b = text(s, 16, highlight ? BG : TEXT);
    b.setGravity(Gravity.CENTER);
    b.setTypeface(Typeface.DEFAULT_BOLD);
    b.setMinHeight(dp(48));
    b.setFocusable(true);
    android.graphics.drawable.StateListDrawable bg =
        new android.graphics.drawable.StateListDrawable();
    bg.addState(
        new int[] {android.R.attr.state_pressed}, fill(highlight ? 0xff7ab9ae : 0xff3a5365));
    bg.addState(new int[] {}, fill(highlight ? ACCENT : CARD));
    b.setBackground(bg);
    b.setOnClickListener(v -> click.run());
    return b;
  }

  void add(LinearLayout l, View v) {
    LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
    lp.setMargins(0, dp(5), 0, dp(5));
    l.addView(v, lp);
  }

  void share(LinearLayout row, View v) {
    LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -2, 1);
    lp.setMargins(dp(2), 0, dp(2), 0);
    row.addView(v, lp);
  }

  String attributes(Role r) {
    return "生命 "
        + r.hp
        + "   移速 "
        + r.speed
        + "   "
        + (r.melee > 0 ? "近战 " + r.melee + "  " : "")
        + (r.ranged > 0 ? "远程 " + r.ranged : "");
  }
}
