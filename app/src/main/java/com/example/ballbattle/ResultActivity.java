package com.example.ballbattle;

import static com.example.ballbattle.Battle.*;

import android.app.*;
import android.content.Intent;
import android.graphics.*;
import android.os.Bundle;
import android.view.*;
import android.widget.*;
import java.util.*;

/** ListView 用 SimpleAdapter 显示排名，战斗日志与成绩一起滚动。 */
public class  ResultActivity extends GamePage {
  @Override
  protected void onCreate(Bundle state) {
    super.onCreate(state);
    setContentView(R.layout.activity_result);
    Intent data = getIntent();
    boolean done = data.getBooleanExtra(BattleActivity.FINISHED, false);
    int mode = data.getIntExtra(MODE, 0);
    ((TextView) findViewById(R.id.title)).setText(data.getStringExtra(BattleActivity.TITLE));
    ArrayList<Bundle> rows = data.getParcelableArrayListExtra(BattleActivity.ROWS);
    if (rows == null) {
      finish();
      return;
    }
    List<Map<String, Object>> scores = new ArrayList<>();
    for (Bundle row : rows) {
      Map<String, Object> record = new HashMap<>();
      record.put("avatar", art.body(roles[row.getInt("role")].id, false));
      android.text.SpannableString title = new android.text.SpannableString(row.getString("title"));
      title.setSpan(
          new android.text.style.ForegroundColorSpan(row.getInt("color")),
          0,
          title.length(),
          android.text.Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
      record.put("name", title);
      record.put("info", row.getString("detail"));
      scores.add(record);
    }
    ListView list = findViewById(R.id.list);
    TextView footer = text("数据包含召唤物，击杀计入敌方召唤物。", 13, MUTED);
    ArrayList<String> log = data.getStringArrayListExtra(BattleActivity.LOG);
    if (log != null && !log.isEmpty()) {
      footer.append("\n\n战斗记录\n");
      for (int i = log.size() - 1; i >= 0; i--) footer.append("\n" + log.get(i));
    }
    list.addFooterView(footer, null, false);
    SimpleAdapter adapter =
        new SimpleAdapter(
            this,
            scores,
            R.layout.item_result,
            new String[] {"avatar", "name", "info"},
            new int[] {R.id.avatar, R.id.name, R.id.info});
    adapter.setViewBinder(
        (view, value, label) -> {
          if (view instanceof ImageView) {
            ((ImageView) view).setImageBitmap((Bitmap) value);
            return true;
          }
          if (view.getId() == R.id.name) {
            ((TextView) view).setText((CharSequence) value);
            return true;
          }
          return false;
        });
    list.setAdapter(adapter);
    if (!done) {
      ((TextView) findViewById(R.id.again)).setText("返回战场");
      findViewById(R.id.choose).setVisibility(View.GONE);
      findViewById(R.id.home).setVisibility(View.GONE);
    }
    if (!done || mode == 0) findViewById(R.id.shuffle).setVisibility(View.GONE);
    click(R.id.again, () -> send(done ? BattleActivity.AGAIN : RESULT_CANCELED));
    click(R.id.shuffle, () -> send(BattleActivity.RESHUFFLE));
    click(R.id.choose, () -> send(BattleActivity.CHOOSE));
    click(R.id.home, () -> send(BattleActivity.HOME));
  }

  void send(int code) {
    setResult(code);
    finish();
  }
}
