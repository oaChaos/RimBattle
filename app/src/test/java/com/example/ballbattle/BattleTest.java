package com.example.ballbattle;

import static com.example.ballbattle.Battle.*;
import static org.junit.Assert.*;

import java.io.*;
import org.junit.*;

public class BattleTest {
  private Role[] roles;

  @Before
  public void config() throws Exception {
    roles = Roster.read(new FileInputStream("src/main/assets/characters.json"));
  }

  @Test
  public void learningAndArmor() {
    Battle g = new Battle(roles, new int[] {0, 4}, 0, false, 3);
    Unit h = g.players.get(0);
    g.apply(h, 7);
    g.apply(h, 8);
    g.apply(h, 9);
    assertEquals(360, h.speed(0), .01);
    h.core = 1;
    assertEquals(420, h.speed(0), .01);
    g.apply(h, 9);
    assertEquals(30, h.melee());
    g.hit(g.players.get(1), h, 10);
    assertEquals(94, h.hp);
  }

  @Test
  public void simultaneousReviveAndTie() {
    Battle g = new Battle(roles, new int[] {0, 0}, 0, false, 2);
    Unit a = g.players.get(0), b = g.players.get(1);
    g.apply(a, 6);
    g.apply(b, 6);
    a.hp = b.hp = 0;
    g.settle();
    assertTrue(a.revived && b.revived);
    assertNull(g.result);
    assertEquals(30, a.hp);
    assertFalse(a.canTake(6));
    assertFalse(g.hit(a, b, 100));
    g.tick = 61;
    g.hit(a, b, 100);
    g.hit(b, a, 100);
    g.settle();
    assertEquals("平局", g.result);
  }

  @Test
  public void simultaneousDrain() {
    Battle g = new Battle(roles, new int[] {0, 0}, 0, false, 3);
    Unit a = g.players.get(0), b = g.players.get(1);
    a.core = 3;
    a.hp = 10;
    b.hp = 10;
    g.hit(a, b, 10);
    g.hit(b, a, 10);
    g.settle();
    assertEquals(5, a.hp);
    assertEquals(1, a.place);
  }

  @Test
  public void cooldownAndShield() {
    Battle g = new Battle(roles, new int[] {2, 4}, 0, false, 1);
    Unit a = g.players.get(0), b = g.players.get(1);
    g.tick = 480;
    g.update(a);
    assertFalse(g.hit(b, a, 18));
    assertTrue(a.loaded);
    g.tick = 541;
    g.update(a);
    g.strike(a, b);
    g.strike(a, b);
    assertEquals(b.r.hp - 23, b.hp);
    assertFalse(a.loaded);
  }

  @Test
  public void movingAimAndHide() {
    Battle g = new Battle(roles, new int[] {1, 0}, 0, false, 1);
    Unit a = g.players.get(0), b = g.players.get(1);
    a.x = 200;
    b.x = 500;
    a.y = b.y = 400;
    a.angle = 0;
    g.tick = 1;
    g.update(a);
    assertTrue(a.x > 200);
    assertSame(b, a.aimTarget);
    g.apply(b, 3);
    g.tick++;
    g.update(a);
    assertNull(a.aimTarget);
    g.tick = 242;
    g.aim(a);
    g.tick += a.r.aim;
    g.aim(a);
    assertEquals(1, g.shots.size());
  }

  @Test
  public void researchAndCap() {
    Battle g = new Battle(roles, new int[] {5, 0}, 0, false, 33);
    Unit a = g.players.get(0);
    g.tick = 121;
    for (int i = 0; i < 360 + 4 * 480; i++) {
      a.x = a.stationX;
      a.y = a.stationY;
      g.research(a);
    }
    assertTrue(a.researched);
    assertEquals(3, g.allies(a));
    a.hp = 0;
    g.settle();
    assertEquals(0, g.allies(a));
  }

  @Test
  public void automatedMatches() {
    int count = 0;
    for (int i = 0; i < 6; i++)
      for (int j = i; j < 6; j++)
        for (int k = 0; k < 9; k++) {
          int[] team = k < 8 ? new int[] {i, j} : new int[] {0, 1, 2, 3, 4, 5};
          Battle g = new Battle(roles, team, k % 3, k % 2 == 0, 1500 + count++);
          // 600 秒仅为测试看门狗，不参与游戏判胜。
          while (g.tick < 36000 && g.end < 0) {
            g.step();
            for (Unit a : g.units) {
              assertTrue(Double.isFinite(a.x + a.y));
              assertTrue(
                  a.hp >= 0
                      && a.hp <= a.r.hp
                      && a.x >= 0
                      && a.y >= 0
                      && a.x <= g.size
                      && a.y <= g.size);
              if (a.type == MILIRA) assertTrue(g.allies(a) <= 3);
            }
          }
          assertNotNull("seed " + (1499 + count), g.result);
        }
    assertEquals(189, count);
  }
}
