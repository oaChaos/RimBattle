package com.example.ballbattle;

import static com.example.ballbattle.Battle.*;

import android.app.*;
import android.graphics.*;
import android.os.Bundle;
import android.view.*;
import android.widget.*;
import java.util.*;

public class GuideActivity extends GamePage {
  LinearLayout portrait(int id, String title, int color, String info) {
    LinearLayout line = row();
    line.setBackground(fill(CARD));
    line.setPadding(dp(9), dp(6), dp(9), dp(6));
    ImageView avatar = new ImageView(this);
    avatar.setScaleType(ImageView.ScaleType.FIT_CENTER);
    avatar.setImageBitmap(art.body(roles[id].id, false));
    line.addView(avatar, dp(56), dp(66));
    LinearLayout desc = column();
    TextView name = text(title, 16, color);
    name.setTypeface(Typeface.DEFAULT_BOLD);
    desc.addView(name);
    desc.addView(text(info, 13, MUTED));
    share(line, desc);
    return line;
  }

  @Override
  protected void onCreate(Bundle state) {
    super.onCreate(state);
    setContentView(R.layout.activity_guide);
    click(R.id.back, this::finish);
    click(R.id.home, this::finish);
    LinearLayout body = findViewById(R.id.cards);
    for (int i = 0; i < roles.length; i++) {
      if (i == 6) add(body, text("米莉安  /  召唤单位", 18, ACCENT));
      Role r = roles[i];
      String info = attributes(r) + "\n半径 " + r.radius;
      if (r.melee > 0) info += "   近战间隔 " + r.interval / 60f + " 秒";
      if (r.ranged > 0)
        info += "\n射程 " + r.range + "   瞄准 " + r.aim / 60f + " 秒   冷却 " + r.cooldown / 60f + " 秒";
      add(body, portrait(i, r.name, TEXT, info + "\n" + r.description));
    }
    String[] tips = {
      "恢复 20 点生命",
      "抵挡一次伤害",
      "5 秒内攻击、移速 +30%",
      "4 秒内无法被远程锁定",
      "随机敌方主角混乱 3 秒",
      "最近敌方主角休克 1.5 秒",
      "复活恢复 30% 生命，无敌 1 秒，每局一次",
      "移速 +20%，最多三层",
      "减伤 20%，更换外观",
      "近战 +5，最多三层",
      "随机获得一种超凡能力"
    };
    for (int i = 0; i < ITEMS.length; i++) {
      if (i == 0 || i == 7) add(body, text(i == 0 ? "公共道具" : "智人专属  /  每 8 秒刷新", 18, ACCENT));
      LinearLayout l = row();
      ImageView im = new ImageView(this);
      im.setImageBitmap(art.get(Art.ITEMS[i]));
      l.addView(im, dp(41), dp(41));
      share(l, text(ITEMS[i] + "  ·  " + CHANCE[i] + "%\n" + tips[i], 14, TEXT));
      add(body, l);
    }
    add(
        body,
        text("学习助手   已有和后续常规强化翻倍\n超凡护盾   立即获得护盾，每 8 秒补充\n赫血种基因   攻击造成伤害时恢复 5 HP", 14, ACCENT));
  }
}
