package com.example.ballbattle;

import java.io.*;
import org.json.*;

final class Roster {
  static Battle.Role[] read(InputStream input) throws Exception {
    StringBuilder data = new StringBuilder();
    try (BufferedReader in = new BufferedReader(new InputStreamReader(input, "UTF-8"))) {
      String s;
      while ((s = in.readLine()) != null) data.append(s);
    }
    JSONArray a = new JSONArray(data.toString());
    if (a.length() != 9) throw new IOException("需要 9 个角色");
    Battle.Role[] roles = new Battle.Role[9];
    for (int i = 0; i < roles.length; i++) {
      JSONObject o = a.getJSONObject(i);
      Battle.Role r = roles[i] = new Battle.Role();
      r.name = o.getString("name");
      r.id = o.getString("id");
      r.description = o.getString("description");
      r.hp = o.getInt("hp");
      r.radius = o.getInt("radius");
      r.speed = o.getInt("speed");
      r.melee = o.getInt("melee");
      r.ranged = o.getInt("ranged");
      r.range = o.getInt("range");
      r.aim = frames(o, "aim");
      r.cooldown = frames(o, "cooldown");
      r.interval = frames(o, "meleeInterval");
      if (r.hp < 1 || r.radius < 1 || r.speed < 1) throw new IOException(r.name + " 的数值无效");
    }
    return roles;
  }

  static int frames(JSONObject o, String name) throws JSONException {
    return (int) Math.round(o.getDouble(name) * Battle.FPS);
  }
}
