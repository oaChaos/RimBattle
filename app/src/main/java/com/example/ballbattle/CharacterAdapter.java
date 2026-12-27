package com.example.ballbattle;

import static com.example.ballbattle.Battle.*;

import android.app.*;
import android.graphics.*;
import android.view.*;
import android.widget.*;
import java.util.*;

/** 选角网格的数据源。复用旧卡片，每次绑定都重新设置头像、颜色和属性。 */
final class CharacterAdapter extends BaseAdapter {
  final SelectActivity page;

  CharacterAdapter(SelectActivity page) {
    this.page = page;
  }

  @Override
  public int getCount() {
    return page.roster.length;
  }

  @Override
  public Role getItem(int position) {
    return page.roles[page.roster[position]];
  }

  @Override
  public long getItemId(int position) {
    return position;
  }

  @Override
  public View getView(int position, View convertView, ViewGroup parent) {
    if (convertView == null)
      convertView = page.getLayoutInflater().inflate(R.layout.item_character, parent, false);
    Role role = getItem(position);
    ImageView avatar = convertView.findViewById(R.id.avatar);
    avatar.setImageBitmap(page.art.body(role.id, false));
    TextView title = convertView.findViewById(R.id.name);
    title.setTextColor(TEAM[position]);
    title.setText((position + 1) + "   " + role.name);
    TextView info = convertView.findViewById(R.id.info);
    info.setText(
        "生命 "
            + role.hp
            + "    移速 "
            + role.speed
            + "\n"
            + (role.melee > 0 ? "近战 " + role.melee + "  " : "")
            + (role.ranged > 0 ? "远程 " + role.ranged : ""));
    return convertView;
  }
}
