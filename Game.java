package local.pipparcels;

import java.util.*;

final class Game {
  // P = Pip, B = parcel, * = delivery, # = rock. No hidden or timed objectives.
  static final String[][] MAPS = {
    {"...", "PB*", "..."},
    {"....", "PB.*", "...."},
    {"..*.", "....", "..B.", "..P."},
    {"....", "..B*", "P..."},
    {"....", "*B..", "P...", "...."},
    {"....", "..B*", ".#..", ".P.."},
    {"....", "..*.", "PB..", "...."},
    {"....", "...*", ".B..", ".P.."},
    {".....", "...*.", ".....", "PB...", "....."},
    {"....", "PB*.", "....", ".B*.", "...."},
    {".....", "*.B.P", ".....", "..B.*", "....."},
    {".....", ".B*..", ".P..*", "...B.", "....."}
  };
  static final String[] TITLES = {
    "First delivery",
    "Two pushes",
    "Up we go",
    "Take a walk",
    "Other side",
    "Around the rock",
    "First turn",
    "Up and over",
    "A longer turn",
    "Two parcels",
    "Two directions",
    "Last delivery"
  };
  static final String[] TASKS = {
    "Tap the box to push it onto the star",
    "Push twice to reach the star",
    "Push the box up",
    "Walk to the box, then push",
    "Push from the other side",
    "Walk around the rock",
    "Push once, then walk around",
    "Push up, then right",
    "Push twice, then turn",
    "One box for each star",
    "Try one box at a time",
    "One straight, one with a turn"
  };
  final int w, h, level;
  int rocks, goals;
  long initial;
  final int[] directions;

  Game(int level) {
    this.level = level;
    String[] rows = MAPS[level];
    h = rows.length;
    w = rows[0].length();
    directions = new int[] {1, -1, w, -w};
    int start = -1, boxes = 0;
    for (int i = 0; i < w * h; i++) {
      switch (rows[i / w].charAt(i % w)) {
        case 'P':
          start = i;
          break;
        case 'B':
          boxes |= 1 << i;
          break;
        case '*':
          goals |= 1 << i;
          break;
        case '#':
          rocks |= 1 << i;
          break;
      }
    }
    initial = pack(start, boxes);
  }

  static long pack(int p, int b) {
    return ((long) b << 5) | p;
  }

  static int pip(long state) {
    return (int) (state & 31);
  }

  static int boxes(long state) {
    return (int) (state >> 5);
  }

  boolean won(long state) {
    return boxes(state) == goals;
  }

  boolean adjacent(int a, int b) {
    return b >= 0 && b < w * h && Math.abs(a % w - b % w) + Math.abs(a / w - b / w) == 1;
  }

  long move(long state, int delta) {
    int p = pip(state), b = boxes(state), next = p + delta;
    if (!adjacent(p, next) || (rocks & (1 << next)) != 0) return -1;
    if ((b & (1 << next)) != 0) {
      int dest = next + delta;
      if (!adjacent(next, dest) || ((b | rocks) & (1 << dest)) != 0) return -1;
      b ^= (1 << next) | (1 << dest);
    }
    return pack(next, b);
  }

  // Breadth-first search gives the shortest safe next step, including from detours.
  // A walking destination forbids all pushes so tapping the floor never moves a box.
  String path(long start, int walkTo) {
    ArrayDeque<Long> queue = new ArrayDeque<>();
    HashMap<Long, String> seen = new HashMap<>();
    queue.add(start);
    seen.put(start, "");
    while (!queue.isEmpty()) {
      long state = queue.remove();
      String path = seen.get(state);
      if (walkTo < 0 ? won(state) : pip(state) == walkTo) return path;
      for (int i = 0; i < 4; i++) {
        long next = move(state, directions[i]);
        if (next < 0 || seen.containsKey(next) || (walkTo >= 0 && boxes(next) != boxes(start)))
          continue;
        seen.put(next, path + (char) ('0' + i));
        queue.add(next);
      }
    }
    return null;
  }
}
