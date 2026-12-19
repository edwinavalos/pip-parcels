package local.pipparcels;

import android.app.Activity;
import android.content.SharedPreferences;
import android.graphics.*;
import android.media.MediaPlayer;
import android.os.Bundle;
import android.view.*;
import java.util.*;

public class Main extends Activity {
  SharedPreferences prefs;
  MediaPlayer voice;
  Board board;

  public void onCreate(Bundle b) {
    super.onCreate(b);
    prefs = getPreferences(MODE_PRIVATE);
    board = new Board();
    setContentView(board);
  }

  protected void onResume() {
    super.onResume();
    if (!board.menu) board.read();
  }

  void quiet() {
    if (voice != null) {
      voice.release();
      voice = null;
    }
  }

  protected void onPause() {
    quiet();
    super.onPause();
  }

  void speak(int i) {
    quiet();
    voice =
        MediaPlayer.create(this, getResources().getIdentifier("pip" + i, "raw", getPackageName()));
    if (voice != null) voice.start();
  }

  public void onBackPressed() {
    if (board.menu) {
      board.menu = false;
      board.invalidate();
    } else super.onBackPressed();
  }

  class Board extends View {
    final int ink = 0xff173448,
        white = 0xffffffff,
        teal = 0xff00685f,
        ice = 0xffd8f0ef,
        gold = 0xffffcc42,
        orange = 0xfff49b41,
        mint = 0xffb0e6c6;
    final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    final ArrayList<Long> history = new ArrayList<>();
    int cleared = prefs.getInt("cleared", 0);
    Game g;
    long state;
    boolean menu, help;
    boolean always = prefs.getBoolean("always", false);

    boolean tutorial() {
      return always || g.level < 4 || g.level == 6 || g.level == 9;
    }

    String note = "";
    float dx, dy, scale = 1, x0, y0, step, downX, downY;
    int pressed = -1, arrow;

    Board() {
      super(Main.this);
      setBackgroundColor(white);
      p.setStrokeCap(Paint.Cap.ROUND);
      p.setStrokeJoin(Paint.Join.ROUND);
      p.setTypeface(Typeface.DEFAULT_BOLD);
      p.setTextAlign(Paint.Align.CENTER);
      setOnApplyWindowInsetsListener(
          (v, insets) -> {
            Insets a =
                insets.getInsets(
                    WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
            setPadding(a.left, a.top, a.right, a.bottom);
            return insets;
          });
      load(prefs.getInt("level", 0), true);
    }

    void load(int level, boolean resume) {
      g = new Game(level);
      history.clear();
      menu = false;
      help = tutorial();
      state = g.initial;
      if (resume) {
        state = prefs.getLong("position", state);
        for (String s : prefs.getString("history", "").split(","))
          if (!s.isEmpty()) history.add(Long.parseLong(s));
        help = prefs.getBoolean("help", help);
      }
      refresh();
      if (!resume) read();
    }

    boolean won() {
      return g.won(state);
    }

    void read() {
      speak(won() ? (cleared == 4095 ? 15 : 12) : g.level);
    }

    void refresh() {
      note = "";
      arrow = 0;
      if (won()) cleared |= 1 << g.level;
      else if (help) {
        String path = g.path(state, -1);
        if (path != null && !path.isEmpty()) arrow = g.directions[path.charAt(0) - '0'];
      }
      StringBuilder text = new StringBuilder();
      for (long old : history) text.append(old).append(',');
      prefs
          .edit()
          .putInt("level", g.level)
          .putInt("cleared", cleared)
          .putLong("position", state)
          .putBoolean("help", help)
          .putString("history", text.toString())
          .apply();
      invalidate();
    }

    void hint() {
      help = true;
      refresh();
      note = "Follow the arrow";
      speak(13);
    }

    void move(int d) {
      long next = g.move(state, d);
      if (next < 0) {
        hint();
        return;
      }
      if (Game.boxes(next) != Game.boxes(state) && g.path(next, -1) == null) {
        help = true;
        refresh();
        note = "Try the other side";
        speak(14);
        return;
      }
      accept(next);
    }

    void accept(long next) {
      if (next == state) return;
      history.add(state);
      state = next;
      refresh();
      if (won()) read();
    }

    void tapTile(int i) {
      if (i == Game.pip(state)) {
        read();
        return;
      }
      if ((Game.boxes(state) & 1 << i) != 0) {
        if (g.adjacent(Game.pip(state), i)) move(i - Game.pip(state));
        else hint();
        return;
      }
      String route = g.path(state, i);
      if (route == null) {
        hint();
        return;
      }
      accept(Game.pack(i, Game.boxes(state)));
    }

    void paint(int color, float width) {
      p.setColor(color);
      p.setStyle(width == 0 ? Paint.Style.FILL : Paint.Style.STROKE);
      p.setStrokeWidth(width);
    }

    void label(Canvas c, String s, float x, float y, int size, int color) {
      paint(color, 0);
      p.setTextSize(size);
      c.drawText(s, x, y - (p.ascent() + p.descent()) / 2, p);
    }

    void box(
        Canvas c, float x, float y, float w, float h, float r, int fill, int line, float width) {
      paint(fill, 0);
      c.drawRoundRect(x, y, x + w, y + h, r, r, p);
      if (width > 0) {
        paint(line, width);
        c.drawRoundRect(x, y, x + w, y + h, r, r, p);
      }
    }

    void oval(Canvas c, float x, float y, float rx, float ry, int color) {
      paint(color, 0);
      c.drawOval(x - rx, y - ry, x + rx, y + ry, p);
    }

    void star(Canvas c, float x, float y, float r) {
      Path path = new Path();
      for (int j = 0; j < 10; j++) {
        double a = j * Math.PI / 5 - Math.PI / 2;
        float t = j % 2 == 0 ? r : r * .51f;
        float u = x + t * (float) Math.cos(a), v = y + t * (float) Math.sin(a);
        if (j == 0) path.moveTo(u, v);
        else path.lineTo(u, v);
      }
      path.close();
      paint(gold, 0);
      c.drawPath(path, p);
      paint(ink, r * .085f);
      c.drawPath(path, p);
    }

    // Each character is drawn locally in a 100-unit tile.
    void pip(Canvas c) {
      oval(c, -16, 34, 16, 8, ink);
      oval(c, 16, 34, 16, 8, ink);
      oval(c, -16, 34, 13, 5, orange);
      oval(c, 16, 34, 13, 5, orange);
      oval(c, -31, 8, 9, 19, ink);
      oval(c, 31, 8, 9, 19, ink);
      oval(c, 0, -2, 34, 40, ink);
      oval(c, 0, 12, 25, 22, white);
      oval(c, -12, -8, 15, 18, white);
      oval(c, 12, -8, 15, 18, white);
      for (int j : new int[] {-1, 1}) {
        oval(c, j * 12, -9, 4.7f, 6, ink);
        oval(c, j * 12 + 1, -11, 1.6f, 2, white);
        oval(c, j * 20, 0, 4, 2.5f, 0xffff9483);
      }
      oval(c, 0, 0, 8, 5, orange);
      box(c, 11, 12, 9, 18, 3, 0xffef684b, ink, 1.8f);
      box(c, -29, 9, 58, 9, 4, 0xffff7052, ink, 2);
    }

    void parcel(Canvas c, boolean delivered) {
      box(c, -36, -34, 72, 69, 6, delivered ? mint : orange, ink, 3.5f);
      box(c, -37, -34, 74, 16, 4, delivered ? 0xff63c998 : 0xffffc06a, ink, 3);
      box(c, -8, -34, 16, 68, 1, 0xffffebbd, ink, 1.8f);
      if (delivered) {
        oval(c, 0, 5, 23, 23, teal);
        paint(white, 6);
        c.drawLine(-11, 5, -3, 13, p);
        c.drawLine(-3, 13, 13, -5, p);
      } else {
        c.save();
        c.rotate(-10, 0, 7);
        box(c, -19, -7, 38, 29, 3, white, ink, 2);
        star(c, 0, 7, 11);
        c.restore();
      }
    }

    void tile(Canvas c, int i) {
      c.save();
      c.translate(x0 + (i % g.w + .5f) * step, y0 + (i / g.w + .5f) * step);
      c.scale(step / 100, step / 100);
      int bit = 1 << i;
      boolean target = (g.goals & bit) != 0;
      box(c, -47, -47, 94, 94, 12, target ? 0xfffff0bb : ice, 0xff76989c, 1.5f);
      if ((g.rocks & bit) != 0) {
        box(c, -37, -29, 74, 62, 19, 0xff82969e, ink, 3);
        box(c, -31, -35, 58, 48, 16, 0xffb8c8cd, ink, 3);
        oval(c, -14, -20, 9, 4, white);
      } else if ((Game.boxes(state) & bit) != 0) parcel(c, target);
      else {
        if (target) star(c, 0, 0, 35);
        if (Game.pip(state) == i) {
          pip(c);
          if (target) star(c, 30, -30, 14);
        }
      }
      c.restore();
    }

    void button(Canvas c, String text, int x, int y, int w, boolean on) {
      box(c, x, y, w, 68, 18, on ? teal : white, ink, on ? 0 : 2.6f);
      label(c, text, x + w / 2f, y + 34, 26, on ? white : ink);
    }

    protected void onDraw(Canvas c) {
      int width = getWidth() - getPaddingLeft() - getPaddingRight(),
          height = getHeight() - getPaddingTop() - getPaddingBottom();
      scale = Math.min(width / 720f, height / 960f);
      dx = getPaddingLeft() + (width - scale * 720) / 2;
      dy = getPaddingTop() + (height - scale * 960) / 2;
      c.save();
      c.translate(dx, dy);
      c.scale(scale, scale);
      c.save();
      c.translate(66, 61);
      c.scale(.85f, .85f);
      pip(c);
      c.restore();
      label(c, "Pip’s Parcels", 222, 60, 35, ink);
      button(c, menu ? "Close" : "Levels", 527, 27, 161, false);
      if (menu) {
        label(c, "Pick a puzzle", 184, 154, 33, ink);
        button(c, always ? "✓  Always show arrows" : "Always show arrows", 348, 120, 334, always);
        for (int i = 0; i < 12; i++) {
          int x = 35 + i % 3 * 220, y = 218 + i / 3 * 173;
          box(c, x, y, 208, 148, 20, i == g.level ? ice : white, ink, i == g.level ? 5 : 2);
          label(c, "" + (i + 1), x + 104, y + 51, 47, teal);
          label(c, Game.TITLES[i], x + 104, y + 108, 21, ink);
          if ((cleared & (1 << i)) != 0) star(c, x + 171, y + 31, 21);
        }
        c.restore();
        return;
      }
      for (int i = 0; i < 12; i++) {
        int x = 55 + i * 55;
        if ((cleared & (1 << i)) != 0) star(c, x, 124, 16);
        else oval(c, x, 124, 8, 8, i == g.level ? teal : 0xff9eb7bc);
        if (i == g.level) {
          paint(ink, 2.5f);
          c.drawCircle(x, 124, 21, p);
        }
      }
      label(
          c,
          won() ? "Delivered!" : (g.level + 1) + "  ·  " + Game.TITLES[g.level],
          360,
          190,
          37,
          teal);
      step = Math.min(628f / g.w, 498f / g.h);
      x0 = (720 - step * g.w) / 2;
      y0 = 484 - step * g.h / 2;
      for (int i = 0; i < g.w * g.h; i++) tile(c, i);
      if (arrow != 0) {
        int i = Game.pip(state);
        c.save();
        c.translate(x0 + (i % g.w + .5f) * step, y0 + (i / g.w + .5f) * step);
        c.rotate(arrow == 1 ? 0 : arrow == -1 ? 180 : arrow == g.w ? 90 : -90);
        c.scale(step / 100, step / 100);
        for (int k = 0; k < 2; k++) {
          paint(k == 0 ? white : teal, k == 0 ? 14 : 8);
          c.drawLine(34, 0, 67, 0, p);
          c.drawLine(56, -12, 68, 0, p);
          c.drawLine(56, 12, 68, 0, p);
        }
        c.restore();
      }
      String task =
          won()
              ? (cleared == 4095 ? "All 12 stars collected!" : "Great job, little helper!")
              : !note.isEmpty()
                  ? note
                  : history.isEmpty()
                      ? Game.TASKS[g.level]
                      : help ? "Follow the arrow" : "Get each box onto a star";
      label(c, task, 360, 782, 28, ink);
      button(c, "Undo", 32, 848, 135, false);
      button(c, "Retry", 180, 848, 134, false);
      button(c, "Listen", 327, 848, 149, false);
      button(c, won() ? (g.level == 11 ? "Levels" : "Next  ›") : "Hint", 489, 848, 199, true);
      c.restore();
    }

    int hit(float x, float y) {
      if (y >= 27 && y <= 95 && x >= 527 && x <= 688) return 30;
      if (menu) {
        if (x >= 348 && x <= 682 && y >= 120 && y <= 188) return 35;
        for (int i = 0; i < 12; i++) {
          float a = x - 35 - i % 3 * 220, b = y - 218 - i / 3 * 173;
          if (a >= 0 && a <= 208 && b >= 0 && b <= 148) return 40 + i;
        }
      } else {
        if (y >= 848 && y <= 916 && x >= 32 && x <= 688)
          return x < 174 ? 31 : x < 321 ? 32 : x < 483 ? 33 : 34;
        if (arrow != 0) {
          int at = Game.pip(state);
          float ax = (x - x0) / step - (at % g.w + .5f), ay = (y - y0) / step - (at / g.w + .5f);
          float along = Math.abs(arrow) == 1 ? ax : ay, across = Math.abs(arrow) == 1 ? ay : ax;
          if (Math.abs(across) < .25
              && along * Math.signum(arrow) > .29
              && along * Math.signum(arrow) < .8) return at + arrow;
        }
        if (x >= x0 && y >= y0 && x < x0 + step * g.w && y < y0 + step * g.h)
          return (int) ((x - x0) / step) + g.w * (int) ((y - y0) / step);
      }
      return -1;
    }

    void tap(int code) {
      if (code == 35) {
        always = !always;
        prefs.edit().putBoolean("always", always).apply();
        help = tutorial();
        refresh();
      } else if (code == 30) {
        quiet();
        menu = !menu;
        invalidate();
      } else if (code >= 40) load(code - 40, false);
      else if (code == 31) {
        if (!history.isEmpty()) {
          quiet();
          state = history.remove(history.size() - 1);
          refresh();
        }
      } else if (code == 32) load(g.level, false);
      else if (code == 33) read();
      else if (code == 34) {
        if (!won()) hint();
        else if (g.level == 11) {
          menu = true;
          invalidate();
        } else load(g.level + 1, false);
      } else if (code >= 0 && !won()) tapTile(code);
    }

    public boolean onTouchEvent(MotionEvent e) {
      float x = (e.getX() - dx) / scale, y = (e.getY() - dy) / scale;
      if (e.getActionMasked() == MotionEvent.ACTION_DOWN) {
        downX = x;
        downY = y;
        pressed = hit(x, y);
      } else if (e.getActionMasked() == MotionEvent.ACTION_UP) {
        float a = x - downX, b = y - downY;
        if (!menu
            && !won()
            && pressed >= 0
            && pressed < 25
            && Math.max(Math.abs(a), Math.abs(b)) > step * .32f)
          move(Math.abs(a) > Math.abs(b) ? (a > 0 ? 1 : -1) : (b > 0 ? g.w : -g.w));
        else if (pressed == hit(x, y)) tap(pressed);
        pressed = -1;
      } else if (e.getActionMasked() == MotionEvent.ACTION_CANCEL) pressed = -1;
      return true;
    }
  }
}
