package com.example.ballbattle;

import static com.example.ballbattle.Battle.*;

import android.app.*;
import android.content.Intent;
import android.graphics.*;
import android.os.Bundle;
import android.view.*;
import android.widget.*;
import java.util.*;

/** 对战页保留唯一的战局实例，传给结算页的只有统计快照。 */
public class BattleActivity extends GamePage {
  static final int SHOW_STATS = 20;
  static final int AGAIN = 21, RESHUFFLE = 22, CHOOSE = 23, HOME = 24;
  static final String ROWS = "rows", LOG = "log", FINISHED = "finished", TITLE = "title";
  int mode, map;
  boolean common, digits, resumeOnReturn;
  int[] roster;
  final Random random = new Random();
  Battle game;
  ArenaView arena;
  TextView clock, feed, summary, pause, speed;

  @Override
  protected void onCreate(Bundle state) {
    super.onCreate(state);
    setContentView(R.layout.activity_battle);
    Intent input = getIntent();
    mode = input.getIntExtra(MODE, 0);
    map = input.getIntExtra(MAP, 0);
    common = input.getBooleanExtra(COMMON, true);
    digits = input.getBooleanExtra(DIGITS, true);
    roster = input.getIntArrayExtra(ROSTER);
    if (roster == null) {
      finish();
      return;
    }
    ((TextView) findViewById(R.id.mode)).setText(MODES[mode] + "  /  " + MAPS[map]);
    clock = findViewById(R.id.clock);
    feed = findViewById(R.id.feed);
    summary = findViewById(R.id.summary);
    pause = findViewById(R.id.pause);
    speed = findViewById(R.id.speed);
    click(
        R.id.pause,
        () -> {
          if (game.end >= 0) stats();
          else {
            arena.pause(!arena.paused);
            refresh();
          }
        });
    click(
        R.id.speed,
        () -> {
          if (game.end < 0) {
            arena.speed = arena.speed == 4 ? 1 : arena.speed * 2;
            speed.setText(arena.speed + "×");
          }
        });
    click(R.id.stats, this::stats);
    click(R.id.feed, this::stats);
    click(R.id.options, this::menu);
    start();
  }

  void start() {
    stopArena();
    getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
    FrameLayout container = findViewById(R.id.arena);
    container.removeAllViews();
    game = new Battle(roles, roster, map, common, random.nextLong());
    arena = new ArenaView(this, game, art, digits);
    arena.changed = this::refresh;
    container.addView(arena);
    speed.setText("1×");
    refresh();
  }

  void setup() {
    setResult(RESULT_OK, new Intent().putExtra(ROSTER, roster));
    finish();
  }

  void stopArena() {
    if (arena != null) {
      arena.pause(true);
      arena.changed = null;
      arena = null;
    }
    getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
  }

  void shuffle() {
    ArrayList<Integer> choices = new ArrayList<>(Arrays.asList(0, 1, 2, 3, 4, 5));
    Collections.shuffle(choices, random);
    for (int i = 0; i < roster.length; i++)
      roster[i] = mode == 2 ? choices.get(i) : random.nextInt(6);
  }

  void refresh() {
    if (arena == null) return;
    clock.setText(game.time());
    android.text.SpannableStringBuilder lines = new android.text.SpannableStringBuilder();
    for (Unit u : game.players) {
      if (u.team > 0) lines.append(u.team % 2 == 0 ? "\n" : "    ");
      int pos = lines.length();
      lines.append((u.team + 1) + " " + u.r.name + " " + u.hp);
      lines.setSpan(
          new android.text.style.ForegroundColorSpan(u.alive() ? TEAM[u.team] : 0xff80909c),
          pos,
          lines.length(),
          android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
    }
    summary.setText(lines);
    if (game.end >= 0) {
      pause.setText("结算");
      feed.setTextColor(0xffffce76);
      feed.setText("✉  " + game.result + "  ·  查看结算 ›");
    } else {
      pause.setText(arena.paused ? "继续" : "暂停");
      String latest = game.log.isEmpty() ? "" : game.log.get(game.log.size() - 1);
      feed.setTextColor(
          game.tick - game.noticeAt > 300
              ? ACCENT
              : latest.contains("阵亡")
                  ? 0xffff9188
                  : latest.contains("培育")
                      ? 0xffffbc78
                      : latest.contains("获得") ? 0xff87caff : ACCENT);
      feed.setText(
          game.log.isEmpty() || game.tick - game.noticeAt > 300
              ? "战斗记录  ›"
              : "✉  " + game.log.get(game.log.size() - 1) + "  ›");
    }
  }

  void menu() {
    if (game.end >= 0) {
      stats();
      return;
    }
    arena.pause(true);
    refresh();
    new AlertDialog.Builder(this)
        .setTitle("已暂停")
        .setItems(
            new String[] {"继续战斗", "重新开始", "重新选角", "返回主菜单"},
            (d, i) -> {
              if (i == 0) {
                arena.pause(false);
                refresh();
              }
              if (i == 1) start();
              if (i == 2) setup();
              if (i == 3) home();
            })
        .show();
  }

  void stats() {
    boolean finished = game.end >= 0;
    resumeOnReturn = !finished && !arena.paused;
    if (!finished) arena.pause(true);
    ArrayList<Bundle> rows = new ArrayList<>();
    List<Unit> sorted = new ArrayList<>(game.players);
    sorted.sort(Comparator.comparingInt(a -> a.place));
    for (Unit u : sorted) {
      String title = (u.place > 0 ? "第 " + u.place + " 名   " : "") + (u.team + 1) + "号 " + u.r.name;
      String line =
          "生命 " + u.hp + "/" + u.r.hp + "   击杀 " + u.kills + "\n伤害 " + u.damage + "   承伤 " + u.taken
              + "   治疗 " + u.healed;
      if (u.type == HUMAN)
        line +=
            "\n仿生腿 ×" + u.leg + "   动力甲 ×" + u.armor + "   分子剑 ×" + u.sword + " " + CORES[u.core];
      if (u.type == MILIRA)
        line +=
            "\n累计召唤 "
                + u.summoned
                + "   "
                + (u.researched ? "培育 " : "科研 ")
                + u.progress * 100 / (u.researched ? 480 : 360)
                + "%";
      if (u.revive) line += "\n已持有复活机械液";

      Bundle row = new Bundle();
      row.putString("title", title);
      row.putString("detail", line);
      row.putInt("role", u.type);
      row.putInt("color", TEAM[u.team]);
      rows.add(row);
    }
    Intent result = new Intent(this, ResultActivity.class);
    result
        .putExtra(FINISHED, finished)
        .putExtra(MODE, mode)
        .putExtra(TITLE, finished ? game.result : "战斗数据   " + game.time())
        .putParcelableArrayListExtra(ROWS, rows)
        .putStringArrayListExtra(LOG, new ArrayList<>(game.log));
    startActivityForResult(result, SHOW_STATS);
  }

  @Override
  protected void onActivityResult(int request, int code, Intent data) {
    super.onActivityResult(request, code, data);
    if (request != SHOW_STATS) return;
    switch (code) {
      case AGAIN:
        start();
        break;
      case RESHUFFLE:
        shuffle();
        start();
        break;
      case CHOOSE:
        setup();
        break;
      case HOME:
        home();
        break;
      default:
        if (resumeOnReturn) arena.pause(false);
        refresh();
    }
    resumeOnReturn = false;
  }

  @Override
  protected void onPause() {
    if (arena != null && game.end < 0) {
      arena.pause(true);
      refresh();
    }
    super.onPause();
  }

  @Override
  protected void onDestroy() {
    stopArena();
    super.onDestroy();
  }

  @Override
  public void onBackPressed() {
    if (game.end >= 0) setup();
    else menu();
  }
}
