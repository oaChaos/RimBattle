package com.example.ballbattle;

import static com.example.ballbattle.Battle.*;
import static java.lang.Math.*;

import android.content.Context;
import android.graphics.*;
import android.view.*;

/** 同一 UI 线程负责计时和绘制，避免暂停或重开时同时修改实体。 */
final class ArenaView extends SurfaceView
    implements SurfaceHolder.Callback, Choreographer.FrameCallback {
  final Battle game;
  final Art art;
  final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
  final RectF box = new RectF();
  final ColorFilter red = new PorterDuffColorFilter(0xb4d54648, PorterDuff.Mode.SRC_ATOP);
  final boolean digits;
  Runnable changed;
  int speed = 1, extra;
  boolean paused, ready;
  long last;
  double carry;
  static final int[] FLOOR = {0xff202e38, 0xff2b3e38, 0xff364e65};

  ArenaView(Context c, Battle game, Art art, boolean digits) {
    super(c);
    this.game = game;
    this.art = art;
    this.digits = digits;
    getHolder().addCallback(this);
  }

  void pause(boolean value) {
    paused = value;
    restartClock();
  }

  void restartClock() {
    Choreographer cc = Choreographer.getInstance();
    cc.removeFrameCallback(this);
    last = 0;
    if (ready && !paused && extra < 20) cc.postFrameCallback(this);
  }

  public void surfaceCreated(SurfaceHolder holder) {
    ready = true;
    restartClock();
  }

  public void surfaceChanged(SurfaceHolder h, int f, int w, int height) {
    drawFrame();
  }

  public void surfaceDestroyed(SurfaceHolder holder) {
    ready = false;
    restartClock();
  }

  @Override
  public void doFrame(long now) {
    if (!ready || paused) return;
    int before = game.tick;
    if (last != 0) carry += min(.1, (now - last) / 1e9) * FPS * (game.end < 0 ? speed : 1);
    last = now;
    while (carry >= 1 && extra < 20) {
      if (game.end < 0) game.step();
      else extra++;
      carry--;
    }
    drawFrame();
    if (changed != null && (before / 6 != game.tick / 6 || game.end >= 0 || game.noticeAt > before))
      changed.run();
    if (extra < 20 && ready && !paused) Choreographer.getInstance().postFrameCallback(this);
  }

  void drawFrame() {
    Canvas c = getHolder().lockCanvas();
    if (c == null) return;
    int checkpoint = c.save();
    try {
      drawScene(c);
    } finally {
      c.restoreToCount(checkpoint);
      getHolder().unlockCanvasAndPost(c);
    }
  }

  void drawScene(Canvas c) {
    int side = game.size;
    c.drawColor(0xff111920);
    float scale = min(c.getWidth(), c.getHeight()) / (float) (side + 12);
    c.translate((c.getWidth() - side * scale) / 2, (c.getHeight() - side * scale) / 2);
    c.scale(scale, scale);
    p.setColor(0xff56717a);
    c.drawRect(-5, -5, side + 5, side + 5, p);
    p.setColor(FLOOR[game.map]);
    c.drawRect(0, 0, side, side, p);
    c.clipRect(0, 0, side, side);
    for (Unit a : game.players)
      if (a.type == MILIRA && a.alive()) {
        float x = (float) a.stationX, y = (float) a.stationY;
        bitmap(
            c,
            art.get(a.researched ? "MilianGestator_MenuIcon" : "Hi-tech_research_bench"),
            x,
            y,
            140,
            124);
        bar(c, x, y + 70, 125, a.progress / (a.researched ? 480f : 360f), TEAM[a.team]);
      }
    for (Drop d : game.drops) {
      p.setColor(
          d.id >= 7 ? 0xffffbf6d : d.id == 6 ? 0xffffdf74 : d.id >= 4 ? 0xffcea2ff : 0xffccdfeb);
      float x = (float) d.x, y = (float) d.y;
      c.drawCircle(x, y, 33, p);
      p.setColor(0xff121c24);
      c.drawCircle(x, y, 29, p);
      bitmap(c, art.get(Art.ITEMS[d.id]), x, y, 49, 49);
    }
    for (Unit u : game.units) if (!u.alive()) unit(c, u);
    for (Unit u : game.units) if (u.alive()) unit(c, u);
    for (Shot s : game.shots) {
      int color =
          s.source.type == INFANTRY ? 0xff81dcff : s.source.type == WOLF ? 0xffff995c : 0xffffdc68;
      p.setStrokeWidth(8);
      p.setColor(color);
      p.setAlpha(140);
      c.drawLine(
          (float) (s.x - 2.25 * s.vx), (float) (s.y - 2.25 * s.vy), (float) s.x, (float) s.y, p);
      p.setColor(color);
      c.drawCircle((float) s.x, (float) s.y, 8, p);
    }
    if (digits)
      for (Pop f : game.effects) {
        float x = max(75, min(side - 75, (float) f.x));
        float y = max(36, (float) f.y - 19 - (game.tick + extra - f.born) * 1.7f);
        label(c, f.text, x, y, game.chaos ? 41 : 34, f.color);
      }
  }

  void bitmap(Canvas c, Bitmap b, float x, float y, float w, float h) {
    float k = min(w / b.getWidth(), h / b.getHeight()) * .5f;
    float dx = b.getWidth() * k, dy = b.getHeight() * k;
    box.set(x - dx, y - dy, x + dx, y + dy);
    c.drawBitmap(b, null, box, p);
  }

  void bar(Canvas c, float x, float y, float w, float k, int color) {
    p.setColor(0xff10141d);
    c.drawRect(x - w / 2 - 3, y - 3, x + w / 2 + 3, y + 13, p);
    p.setColor(color);
    c.drawRect(x - w / 2, y, x - w / 2 + w * k, y + 10, p);
  }

  void label(Canvas c, String s, float x, float y, float size, int color) {
    p.setTextAlign(Paint.Align.CENTER);
    p.setTextSize(size);
    p.setFakeBoldText(true);
    p.setColor(0xe000080e);
    c.drawText(s, x + 2, y + 3, p);
    p.setColor(color);
    c.drawText(s, x, y, p);
    p.setFakeBoldText(false);
  }

  void ring(Canvas c, float r, int color) {
    p.setColor(color);
    p.setStrokeWidth(4);
    p.setStyle(Paint.Style.STROKE);
    c.drawCircle(0, 0, r, p);
    p.setStyle(Paint.Style.FILL);
  }

  void unit(Canvas c, Unit u) {
    int t = game.tick, r = u.r.radius;
    boolean left = cos(u.face) < 0, side = abs(cos(u.face)) > .56;
    c.save();
    c.translate((float) u.x, (float) u.y);
    if (!u.alive()) {
      c.rotate(90 * min(1, (t + extra - u.dead) / 18f));
    } else {
      p.setColor(TEAM[u.team]);
      p.setAlpha(120);
      box.set(-r * .74f, r * .74f, r * .74f, r * 1.02f);
      c.drawOval(box, p);
      if (u.belt || u.coreShield || u.safe > t || u.shieldTime > t) ring(c, r + 9, 0xff8edfff);
      if (u.juice > t) ring(c, r + 4, 0xfff4a158);
      if (u.dashTime > 0) ring(c, r + 8, 0xffffcf88);
    }
    c.save();
    if (left && side) c.scale(-1, 1);
    if (u.alive() && !u.still) c.rotate((float) (3 * sin(t * .19 + u.team)));
    p.setAlpha(!u.alive() ? 175 : u.hidden > t ? 88 : 255);
    if (!u.alive() || u.flash > t) p.setColorFilter(red);
    bitmap(c, art.body(u.armor > 0 ? "human_eq" : u.r.id, side), 0, 0, 2.3f * r, 2 * r);
    p.setColorFilter(null);
    p.setAlpha(255);
    c.restore();
    if (u.alive()) {
      gear(c, u, t, r, side, left);
      float by = u.y < r + 24 ? r + 12 : -r - 20;
      bar(c, 0, by, 2 * r, (float) u.hp / u.r.hp, TEAM[u.team]);
      String s = state(u, t);
      if (!s.isEmpty()) label(c, s, 0, by > 0 ? by + 42 : by - 10, 30, 0xffe6f5fa);
    }
    c.restore();
  }

  static String state(Unit u, int t) {
    if (!u.alive()) return "阵亡";
    if (u.stun > t) return "休克";
    if (u.mad > t) return "混乱";
    if (u.shieldTime > t) return "架盾";
    if (u.loadTime > t) return "装填";
    if (u.lockUntil > t) return "锁定";
    if (u.working) return u.researched ? "培育" : "科研";
    if (u.hidden > t) return "隐身";
    if (u.safe > t) return "复活";
    if (u.loaded) return "已装填";
    return "";
  }

  void gear(Canvas c, Unit u, int t, int r, boolean side, boolean left) {
    boolean ranged = u.r.ranged > 0;
    if (u.type == WOLF) {
      Unit b = game.nearest(u, false, false);
      ranged = t - u.swung >= 18 && (b == null || u.dist(b) > 100);
    }
    String id = null;
    switch (u.type) {
      case HUMAN:
        if (u.sword > 0) id = "Monosword";
        break;
      case SNIPER:
        id = "ranged_ratkin_sniper";
        break;
      case GUNNER:
        id = "melee_ratkin";
        break;
      case WOLF:
        id = ranged ? "ranged_woffen" : "melee_woffen";
        break;
      case HEAVY:
        id = "melee_woffen_heavy";
        break;
      case GUARD:
        id = "melee_milian";
        break;
      case INFANTRY:
        id = "ranged_milian";
        break;
      case MILIRA:
        if (t - u.swung < 18) ring(c, r + (t - u.swung) * 4, 0x99bbe6fa);
        break;
    }
    if (id == null) return;
    c.save();
    c.rotate((float) toDegrees(u.face));
    if (left) c.scale(1, -1);
    if (u.aimTarget != null) {
      p.setColor(0x9affe1a5);
      p.setStrokeWidth(3);
      c.drawLine(r, 0, 2 * r, 0, p);
    }
    float swing = (float) sin(PI * min(18, t - u.swung) / 18);
    if (!ranged && u.type != GUNNER) c.rotate(-55 + swing * 105);
    float reach = u.type == GUNNER ? swing * .67f : 0;
    float recoil = ranged ? max(0, 1 - (t - u.fired) / 7f) * .25f : 0;
    c.save();
    if (u.type == SNIPER || u.type == GUNNER || u.type == HEAVY || (!ranged && u.type == WOLF))
      c.rotate(45, (.8f + reach - recoil) * r, 0);
    p.setAlpha(u.hidden > t ? 90 : 255);
    bitmap(c, art.get(id), (.8f + reach - recoil) * r, 0, 1.72f * r, 1.45f * r);
    p.setAlpha(255);
    c.restore();
    if (t - u.fired < 4) {
      p.setColor(0xffffe2aa);
      c.drawCircle(r * 1.65f, 0, 11, p);
    }
    c.restore();
    if (u.shieldTime > t) {
      c.save();
      if (!left) c.scale(-1, 1);
      bitmap(
          c,
          art.get(side ? "shield_ratkin_west" : "shield_ratkin_south"),
          side ? -r * .55f : 0,
          r * .24f,
          r * 1.25f,
          r * 1.5f);
      c.restore();
    }
  }
}
