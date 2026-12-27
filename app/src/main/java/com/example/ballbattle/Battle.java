package com.example.ballbattle;

import static java.lang.Math.*;

import java.util.*;

/** 固定步长，所有坐标均为地图单位。战斗逻辑不依赖 Android 界面。 */
final class Battle {
  static final int FPS = 60;
  static final int HUMAN = 0,
      SNIPER = 1,
      GUNNER = 2,
      WOLF = 3,
      HEAVY = 4,
      MILIRA = 5,
      GUARD = 6,
      INFANTRY = 7,
      BISHOP = 8;
  static final String[] ITEMS = {
    "医疗包", "护盾腰带", "活力水", "隐身装置", "心灵疯狂", "心灵休克", "复活机械液", "仿生腿", "动力甲", "分子剑", "超凡科技核心"
  };
  static final String[] CORES = {"", "学习助手", "超凡护盾", "赫血种基因"};
  static final String[] MAPS = {"平原", "沼泽", "冰原"};
  static final int[] TEAM = {
    0xffff837a, 0xff79c5ff, 0xfff3cd70, 0xffbda3ff, 0xff89e6ad, 0xffffa4d3
  };
  static final int[] CHANCE = {22, 22, 22, 22, 5, 5, 2, 30, 25, 35, 10};

  static class Role {
    String id, name, description;
    int hp, speed, radius, melee, ranged, range, aim, cooldown, interval;
  }

  static class Unit {
    final Role r;
    final int type, team, born;
    double x, y, angle, face, turn, aimAngle;
    int hp, lastHit, lastHurt, flash, dead = -1;
    int nextShield = 480, nextDash = 300, nextHeal;
    int leg, sword, armor, core, coreTime;
    int shieldTime, loadTime, juice, hidden, mad, stun, safe;
    int fireAt, aimAt, swung = -100, fired = -100, lockUntil, dashTime;
    int damage, taken, healed, kills, place;
    boolean belt, revive, revived, coreShield, loaded, charged, still;
    boolean researched, working;
    int progress, summoned;
    double stationX, stationY;
    Unit aimTarget, chargeTarget, killer;
    int pending;
    IdentityHashMap<Unit, Integer> nextMelee = new IdentityHashMap<>();
    IdentityHashMap<Unit, Integer> contacts = new IdentityHashMap<>();

    Unit(Role role, int type, int team, int now, double x, double y, double a) {
      r = role;
      this.type = type;
      this.team = team;
      born = lastHit = lastHurt = now;
      this.x = x;
      this.y = y;
      angle = face = a;
      hp = r.hp;
      nextHeal = now + 600;
    }

    boolean alive() {
      return dead < 0;
    }

    boolean main() {
      return type < 6;
    }

    int factor() {
      return core == 1 ? 2 : 1;
    }

    double speed(int t) {
      return r.speed * (1 + .2 * leg * factor()) * (juice > t ? 1.3 : 1);
    }

    int melee() {
      return r.melee + 5 * sword * factor() + (loaded ? 8 : 0);
    }

    double dist(Unit b) {
      return hypot(b.x - x, b.y - y) - r.radius - b.r.radius;
    }

    double toward(Unit b) {
      return atan2(b.y - y, b.x - x);
    }

    boolean canTake(int id) {
      switch (id) {
        case 0:
          return hp < r.hp;
        case 1:
          return !belt;
        case 6:
          return !revive && !revived;
        case 7:
          return type == HUMAN && leg < 3;
        case 8:
          return type == HUMAN && armor == 0;
        case 9:
          return type == HUMAN && sword < 3;
        case 10:
          return type == HUMAN && core == 0;
        default:
          return id < 7;
      }
    }
  }

  static class Drop {
    int id, expiry;
    double x, y;

    Drop(int id, int expiry, double x, double y) {
      this.id = id;
      this.expiry = expiry;
      this.x = x;
      this.y = y;
    }
  }

  static class Shot {
    Unit source;
    int power;
    double x, y, vx, vy;
  }

  static class Pop {
    String text;
    int color, born;
    double x, y;
  }

  final List<Unit> units = new ArrayList<>(), players = new ArrayList<>();
  final List<Drop> drops = new ArrayList<>();
  final List<Shot> shots = new ArrayList<>();
  final List<Pop> effects = new ArrayList<>();
  final ArrayList<String> log = new ArrayList<>();
  final Random rand;
  final Role[] roles;
  final boolean chaos, items;
  final int size, map;
  int tick, end = -1, noticeAt;
  String result;

  Battle(Role[] roles, int[] roster, int map, boolean items, long seed) {
    this.roles = roles;
    this.map = map;
    this.items = items;
    rand = new Random(seed);
    chaos = roster.length > 2;
    size = chaos ? 1400 : 1000;
    double offset = rand.nextDouble() * 2 * PI;
    for (int i = 0; i < roster.length; i++) {
      int k = roster[i];
      double a = offset + i * 2 * PI / roster.length;
      Unit u =
          new Unit(
              roles[k],
              k,
              i,
              0,
              size * (.5 + .32 * cos(a)),
              size * (.5 + .32 * sin(a)),
              randomAngle());
      players.add(u);
      units.add(u);
    }
    for (Unit u : players) if (u.type == MILIRA) station(u);
  }

  double randomAngle() {
    return rand.nextDouble() * 2 * PI;
  }

  void note(String s) {
    if (log.size() >= 80) log.remove(0);
    log.add(time() + "  " + s);
    noticeAt = tick;
  }

  String time() {
    return String.format(Locale.ROOT, "%02d:%02d", tick / 3600, tick / 60 % 60);
  }

  void pop(Unit u, String s, int color) {
    Pop p = new Pop();
    p.born = tick;
    p.x = u.x;
    p.y = u.y - u.r.radius - 12;
    p.text = s;
    p.color = color;
    effects.add(p);
  }

  Unit nearest(Unit u, boolean ranged, boolean mainOnly) {
    Unit best = null;
    double min = Double.MAX_VALUE;
    for (Unit b : units) {
      if (!b.alive() || b.team == u.team || (mainOnly && !b.main()) || (ranged && b.hidden > tick))
        continue;
      double d = u.dist(b);
      if (d < min || (d == min && b.main())) {
        best = b;
        min = d;
      }
    }
    return best;
  }

  void step() {
    if (end >= 0) return;
    tick++;
    effects.removeIf(p -> tick - p.born >= 45);
    spawn();
    // 所有道具在移动前按同一时刻的位置判定。
    pickup();
    int count = units.size();
    for (int i = 0; i < count; i++) {
      Unit u = units.get(i);
      if (u.alive()) update(u);
    }
    for (int i = 0; i < units.size(); i++) {
      Unit u = units.get(i);
      if (!u.alive()) continue;
      for (int j = i + 1; j < units.size(); j++) {
        Unit v = units.get(j);
        if (v.alive() && u.team != v.team) collide(u, v);
      }
    }
    projectiles();
    for (Unit u : units) if (u.alive() && u.dashTime > 0) u.dashTime--;
    settle();
    if (tick % 120 == 0) {
      units.removeIf(u -> !u.main() && !u.alive() && tick - u.dead > 60);
      for (Unit u : units) {
        u.contacts.keySet().removeIf(b -> !b.alive());
        u.nextMelee.keySet().removeIf(b -> !b.alive());
      }
    }
  }

  void update(Unit u) {
    u.still = u.working = false;

    if (u.core != 0) {
      int age = tick - u.coreTime;
      if (u.core == 2 && age % 480 == 0) u.coreShield = true;
    }
    if (u.stun > tick) {
      u.still = true;
      u.aimTarget = null;
      u.dashTime = u.lockUntil = 0;
      return;
    }
    if (u.mad > tick && (u.mad - tick) % 18 == 0) u.angle = randomAngle();
    if (u.type == GUNNER) {
      if (tick >= u.nextShield) {
        u.nextShield = tick + 480;
        u.shieldTime = tick + 60;
        u.loadTime = 0;
      }
      if (u.shieldTime > tick) u.still = true;
      else if (u.loadTime != 0 && tick >= u.loadTime) {
        u.loaded = true;
        u.loadTime = 0;
      } else if (!u.loaded && tick - u.lastHit >= 120) {
        if (u.loadTime == 0) u.loadTime = tick + 60;
        u.still = true;
      }
    }
    if (u.type == MILIRA && tick - u.lastHurt >= 120 && u.mad <= tick) research(u);
    if (u.type == BISHOP && tick >= u.nextHeal) {
      u.nextHeal = tick + 600;
      for (Unit m : units) if (m.alive() && m.team == u.team && !m.main()) heal(m, 5);
    }
    if (u.type == SNIPER && !u.charged && u.hp > 0 && u.hp < 20) {
      u.charged = true;
      u.chargeTarget = nearest(u, false, false);
      u.lockUntil = tick + 60;
      u.aimTarget = null;
    }
    if (u.lockUntil > 0) {
      if (u.chargeTarget == null || !u.chargeTarget.alive()) u.lockUntil = 0;
      else if (tick >= u.lockUntil) {
        dash(u, u.chargeTarget);
        u.lockUntil = 0;
      } else {
        u.still = true;
        u.face = u.toward(u.chargeTarget);
      }
    }
    if (u.type == HEAVY && tick >= u.nextDash) {
      u.nextDash = tick + 300;
      dash(u, nearest(u, false, false));
    }
    if (u.r.ranged > 0 && u.lockUntil == 0 && u.dashTime == 0) aim(u);
    if (u.still) return;
    double base = u.speed(tick) * (map == 1 ? .75 : map == 2 ? 1.25 : 1) / FPS;
    double distance = u.dashTime > 0 ? min(22, u.turn) : base;
    if (u.dashTime > 0) {
      u.angle = u.aimAngle;
      u.turn -= distance;
    }
    u.x += cos(u.angle) * distance;
    u.y += sin(u.angle) * distance;
    walls(u);
    if (u.aimTarget == null && tick - u.swung > 17 && tick - u.fired > 7) u.face = u.angle;
  }

  void dash(Unit u, Unit b) {
    if (b == null) return;
    u.aimAngle = u.toward(b);
    u.turn = hypot(u.x - b.x, u.y - b.y);
    u.dashTime = max(1, (int) ceil(u.turn / 22));
    u.face = u.aimAngle;
  }

  void aim(Unit u) {
    Unit b = u.aimTarget;
    Unit near = nearest(u, false, false);
    if (u.type == WOLF && near != null && u.dist(near) <= 100) {
      u.aimTarget = null;
      return;
    }
    if (b != null && (!b.alive() || b.hidden > tick || u.dist(b) > u.r.range))
      u.aimTarget = b = null;
    if (tick < u.fireAt) return;
    if (b == null) {
      b = nearest(u, true, false);
      if (b == null || u.dist(b) > u.r.range) return;
      u.aimTarget = b;
      u.aimAt = tick;
    }
    u.face = u.toward(b);
    if (tick - u.aimAt < u.r.aim) return;
    Shot s = new Shot();
    s.source = u;
    s.x = u.x;
    s.y = u.y;
    s.vx = cos(u.face) * 800 / FPS;
    s.vy = sin(u.face) * 800 / FPS;
    s.power = boost(u, u.r.ranged);
    shots.add(s);
    u.fireAt = tick + u.r.cooldown;
    u.fired = tick;
    u.aimTarget = null;
  }

  void projectiles() {
    for (Iterator<Shot> it = shots.iterator(); it.hasNext(); ) {
      Shot s = it.next();
      s.x += s.vx;
      s.y += s.vy;
      if (s.x < 8 || s.y < 8 || s.x > size - 8 || s.y > size - 8) {
        it.remove();
        continue;
      }
      for (Unit b : units)
        if (b.alive() && s.source.team != b.team && hypot(s.x - b.x, s.y - b.y) <= b.r.radius + 8) {
          hit(s.source, b, s.power);
          it.remove();
          break;
        }
    }
  }

  void walls(Unit u) {
    int r = u.r.radius;
    boolean x = u.x < r || u.x > size - r, y = u.y < r || u.y > size - r;
    if (!x && !y) return;
    double a = u.angle + (rand.nextDouble() - .5) * PI / 30;
    double vx = cos(a), vy = sin(a);
    if (x) vx = copySign(abs(vx), size / 2. - u.x);
    if (y) vy = copySign(abs(vy), size / 2. - u.y);
    u.angle = atan2(vy, vx);
    u.x = max(r, min(size - r, u.x));
    u.y = max(r, min(size - r, u.y));
  }

  void collide(Unit a, Unit b) {
    double d = a.dist(b);
    if (d > 0) {
      if (d > 1) {
        a.contacts.remove(b);
        b.contacts.remove(a);
      }
      return;
    }
    double n = a.toward(b);
    boolean first = !a.contacts.containsKey(b);
    if (first) {
      strike(a, b);
      strike(b, a);
      a.contacts.put(b, tick);
      b.contacts.put(a, tick);
    }
    double shift = (-d + .05) / (a.still || b.still ? 1 : 2);
    bounce(a, n, shift, first);
    bounce(b, n + PI, shift, first);
  }

  void bounce(Unit u, double n, double shift, boolean first) {
    if (u.still && !u.working) return;
    if (u.working) {
      u.still = u.working = false;
      u.angle = n + PI;
    }
    u.x -= cos(n) * shift;
    u.y -= sin(n) * shift;
    if (first && cos(u.angle - n) > 0) u.angle = 2 * n + PI - u.angle;
    walls(u);
  }

  void strike(Unit a, Unit b) {
    if (a.dashTime > 0) {
      a.dashTime = 0;
      a.swung = tick;
      a.face = a.toward(b);
      hit(a, b, boost(a, a.type == SNIPER ? 35 : a.r.melee));
      return;
    }
    if ((a.still && !a.working) || a.r.melee == 0 || tick < a.nextMelee.getOrDefault(b, 0)) return;
    a.nextMelee.put(b, tick + a.r.interval);
    a.swung = tick;
    a.face = a.toward(b);
    if (hit(a, b, boost(a, a.melee()))) {
      a.loaded = false;
      a.lastHit = tick;
    }
  }

  int boost(Unit a, int amount) {
    return (int) round(amount * (a.juice > tick ? 1.3 : 1));
  }

  boolean hit(Unit a, Unit b, int amount) {
    if (b.safe > tick || b.shieldTime > tick) {
      if (b.shieldTime > tick) {
        b.loaded = true;
        b.loadTime = 0;
      }
      pop(b, "格挡", 0xff8ddcff);
      return false;
    }
    if (b.type == SNIPER && rand.nextDouble() < .25) {
      pop(b, "闪避", 0xffc3cdfa);
      return false;
    }
    if (b.coreShield || b.belt) {
      if (b.coreShield) b.coreShield = false;
      else b.belt = false;
      pop(b, "护盾", 0xff78d6ff);
      return false;
    }
    int dmg = max(1, (int) round(amount * (1 - .2 * b.armor * b.factor())));
    int actual = min(dmg, max(0, b.hp));
    b.hp -= dmg;
    b.flash = tick + 8;
    b.lastHurt = tick;
    if (b.hp <= 0 && b.killer == null) b.killer = a;
    players.get(a.team).damage += actual;
    players.get(b.team).taken += actual;
    pop(b, "−" + dmg, 0xffff8682);
    if (a.core == 3) a.pending += 5;
    return true;
  }

  void heal(Unit b, int amount) {
    int n = min(b.r.hp - b.hp, amount);
    if (n <= 0) return;
    b.hp += n;
    players.get(b.team).healed += n;
    pop(b, "+" + n, 0xff7effbc);
  }

  void settle() {
    int left = 0;
    for (Unit u : units)
      if (u.alive()) {
        if (u.pending > 0) {
          heal(u, u.pending);
          u.pending = 0;
        }
        if (u.hp <= 0 && u.revive) {
          u.revive = false;
          u.revived = true;
          u.safe = tick + 60;
          u.hp = (int) round(.3 * u.r.hp);
          u.stun = u.mad = u.lockUntil = u.dashTime = 0;
          note(u.r.name + " 复活");
          pop(u, "复活", 0xff77ffb2);
        }
        if (u.hp <= 0) {
          u.hp = 0;
          u.dead = tick;
          if (u.killer != null) players.get(u.killer.team).kills++;
          note(u.r.name + " 阵亡");
        } else if (u.main()) left++;
        u.killer = null;
      }
    Unit winner = null;
    for (Unit u : units) {
      if (!u.main() && !players.get(u.team).alive() && u.alive()) u.dead = tick;
      if (u.main() && u.dead == tick) u.place = left + 1;
      if (u.main() && u.alive()) winner = u;
    }
    if (left <= 1) {
      end = tick;
      if (winner != null) winner.place = 1;
      result = left == 0 ? "平局" : (winner.team + 1) + "号 · " + winner.r.name + " 获胜";
      note(result);
    }
  }

  int allies(Unit a) {
    int count = 0;
    for (Unit m : units) if (!m.main() && m.team == a.team && m.alive()) count++;
    return count;
  }

  void station(Unit u) {
    double[] p = point(100);
    u.stationX = p[0];
    u.stationY = p[1];
  }

  void research(Unit u) {
    if (allies(u) >= 3) return;
    if (hypot(u.stationX - u.x, u.stationY - u.y) > 120) {
      u.angle = atan2(u.stationY - u.y, u.stationX - u.x);
      return;
    }
    u.still = u.working = true;
    if (++u.progress < (u.researched ? 480 : 360)) return;
    u.progress = 0;
    u.working = false;
    if (!u.researched) {
      u.researched = true;
      note("科研完成 · 培育仓已解锁");
    } else {
      boolean bishop = false;
      for (Unit m : units) if (m.team == u.team && m.type == BISHOP && m.alive()) bishop = true;
      int k =
          (u.summoned > 0 && !bishop && rand.nextInt(5) == 0)
              ? BISHOP
              : rand.nextBoolean() ? GUARD : INFANTRY;
      units.add(new Unit(roles[k], k, u.team, tick, u.stationX, u.stationY, randomAngle()));
      u.summoned++;
      note("培育成功 · " + roles[k].name);
    }
    station(u);
  }

  double[] point(int margin) {
    double x = 0, y = 0;
    for (int i = 0; i < 150; i++) {
      x = margin + rand.nextInt(size - 2 * margin);
      y = margin + rand.nextInt(size - 2 * margin);
      boolean ok = true;
      for (Unit u : units)
        if (u.alive()
            && (hypot(u.x - x, u.y - y) < u.r.radius + margin
                || (u.type == MILIRA && hypot(u.stationX - x, u.stationY - y) < 90 + margin)))
          ok = false;
      for (Drop d : drops) if (hypot(d.x - x, d.y - y) < 35 + margin) ok = false;
      if (ok) break;
    }
    return new double[] {x, y};
  }

  void spawn() {
    drops.removeIf(d -> d.expiry <= tick);
    if (items && tick >= 300 && (tick - 300) % (chaos ? 360 : 600) == 0) {
      int n = 0;
      for (Drop d : drops) if (d.id < 7) n++;
      if (n < (chaos ? 4 : 2)) addDrop(0, 7, 900);
    }
    if (tick % 480 == 0) addDrop(7, 11, 480);
  }

  void addDrop(int start, int stop, int duration) {
    int total = 0;
    int[] weights = new int[11];
    for (int i = start; i < stop; i++) {
      for (Unit u : players)
        if (u.alive() && (i < 7 || u.canTake(i))) {
          weights[i] = CHANCE[i];
          total += weights[i];
          break;
        }
    }
    if (total == 0) return;
    int roll = rand.nextInt(total);
    for (int i = start; i < stop; i++)
      if ((roll -= weights[i]) < 0) {
        double[] p = point(35);
        drops.add(new Drop(i, tick + duration, p[0], p[1]));
        break;
      }
  }

  void pickup() {
    for (Iterator<Drop> it = drops.iterator(); it.hasNext(); ) {
      Drop d = it.next();
      Unit u = null;
      int count = 0;
      for (Unit candidate : players) {
        if (!candidate.alive()
            || !candidate.canTake(d.id)
            || hypot(d.x - candidate.x, d.y - candidate.y)
                > candidate.r.radius + (d.id < 7 ? 25 : 30)) continue;
        if (++count == 1 || rand.nextInt(count) == 0) u = candidate;
      }
      if (u == null) continue;
      it.remove();
      apply(u, d.id);
      pop(u, ITEMS[d.id], 0xffffdc87);
    }
  }

  void apply(Unit u, int id) {
    switch (id) {
      case 0:
        heal(u, 20);
        break;
      case 1:
        u.belt = true;
        break;
      case 2:
        u.juice = tick + 300;
        break;
      case 3:
        u.hidden = tick + 240;
        break;
      case 4:
        ArrayList<Unit> targets = new ArrayList<>();
        for (Unit b : players) if (b != u && b.alive()) targets.add(b);
        if (!targets.isEmpty()) targets.get(rand.nextInt(targets.size())).mad = tick + 180;
        break;
      case 5:
        Unit b = nearest(u, false, true);
        if (b != null) {
          b.stun = tick + 90;
          b.shieldTime = b.loadTime = 0;
          b.aimTarget = null;
        }
        break;
      case 6:
        u.revive = true;
        break;
      case 7:
        u.leg++;
        break;
      case 8:
        u.armor = 1;
        break;
      case 9:
        u.sword++;
        break;
      case 10:
        u.core = 1 + rand.nextInt(3);
        u.coreTime = tick;
        u.coreShield = u.core == 2;
        note("智人获得 " + CORES[u.core]);
        break;
    }
  }
}
