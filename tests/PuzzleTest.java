package local.pipparcels;

public class PuzzleTest {
  public static void main(String[] args) {
    for (int i = 0; i < Game.MAPS.length; i++) {
      Game g = new Game(i);
      long s = g.initial;
      String path = g.path(s, -1);
      if (path == null) throw new AssertionError("Unsolvable " + i);
      int pushes = 0;
      String moves = "";
      for (char c : path.toCharArray()) {
        long n = g.move(s, g.directions[c - '0']);
        boolean push = Game.boxes(n) != Game.boxes(s);
        if (push) pushes++;
        moves += (push ? "RLDU" : "rldu").charAt(c - '0');
        s = n;
      }
      assert g.won(s);
      assert pushes <= 4 && path.length() <= 10;
      assert g.path(g.initial, Game.pip(g.initial)).isEmpty();
      if (i == 6) {
        long first = g.move(g.initial, 1);
        assert g.path(first, -1) != null;
        assert g.path(g.move(first, 1), -1) == null;
      }
      System.out.println((i + 1) + " " + moves + " " + pushes + " pushes");
    }
  }
}
