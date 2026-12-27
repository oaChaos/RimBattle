package com.example.ballbattle;

import static java.lang.Math.*;

import android.content.res.AssetManager;
import android.graphics.*;
import java.io.*;
import java.util.*;

final class Art {
  static final String[] ITEMS = {
    "Medicine_industrial_a",
    "ShieldBelt",
    "Gojuice_b",
    "Smokepop",
    "Psychic_insanity_lance",
    "Psychic_shock_lance",
    "Resurrector_mech_serum",
    "Health_item_bionic",
    "PoweredArmor",
    "Monosword",
    "AI_persona_core"
  };
  private final Map<String, Bitmap> images = new HashMap<>();

  Art(AssetManager assets) throws IOException {
    for (String file : assets.list("art")) {
      try (InputStream in = assets.open("art/" + file)) {
        BitmapFactory.Options opt = new BitmapFactory.Options();
        opt.inSampleSize =
            file.contains("heavy.webp")
                    || file.equals("milira_south.webp")
                    || file.equals("ratkin_sniper_west.webp")
                ? 2
                : 1;
        Bitmap b = BitmapFactory.decodeStream(in, null, opt);
        if (b == null) throw new IOException(file);
        images.put(file.substring(0, file.lastIndexOf('.')), trim(b));
      }
    }
  }

  // 按不透明区域统一对齐，WebP 贴图保留在 assets。
  private Bitmap trim(Bitmap b) {
    int w = b.getWidth(), h = b.getHeight(), left = w, top = h, right = 0, bottom = 0;
    int[] line = new int[w];
    for (int y = 0; y < h; y++) {
      b.getPixels(line, 0, w, 0, y, w, 1);
      for (int x = 0; x < w; x++)
        if ((line[x] >>> 24) > 24) {
          left = min(left, x);
          right = max(right, x);
          top = min(top, y);
          bottom = max(bottom, y);
        }
    }
    if (right <= left || bottom <= top) return b;
    return Bitmap.createBitmap(b, left, top, right - left + 1, bottom - top + 1);
  }

  Bitmap get(String id) {
    return images.get(id);
  }

  Bitmap body(String name, boolean side) {
    if (!side) return get(name + "_south");
    Bitmap b = get(name + "_east");
    return b == null ? get(name + "_west") : b;
  }
}
