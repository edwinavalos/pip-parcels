# Pip’s Parcels

> **Archived standalone app.** This game is now maintained in [ALL (Amos Labs Learning)](https://github.com/edwinavalos/ALL). See the [current game source](https://github.com/edwinavalos/ALL/tree/main/src/pip-parcels) and use the ALL repository for issues and updates.

An offline Android 13+ puzzle game. Help Pip the penguin push every parcel onto a star.

Tap a neighboring parcel to push. Tap a reachable floor tile to walk around the boxes, or swipe one square at a time. Tap the arrow to take a suggested step. A green check marks a delivery. Undo reverses one action and Retry restarts the current board. Stars stay earned.

### Learning progression

1–3 introduce pushing, distance and direction. 4–6 introduce walking behind a box and around a rock. 7–9 teach turns. 10–12 have two parcels. Every puzzle is available in Levels. Automatic arrows appear on 1–4, 7 and 10. Turn on Always show arrows for the whole game or choose Hint to guide just the current puzzle. Listen repeats the spoken instruction.

Game.java defines the boards and shortest-path search. The game checks the result of every push and blocks moves that would leave no solution. The current board, move history, stars and arrow preference stay on the device. The voice clips were generated with Kokoro Heart at 0.94×.

### Build and check

Use JDK 17, Android SDK Platform 36.1, Build Tools 37.0.0, Bash and zip. Set ANDROID_HOME if the SDK is outside the default macOS location. Keep the same development signing key for updates.

```sh
./build.sh
javac -d build/test Game.java tests/PuzzleTest.java
java -ea -cp build/test local.pipparcels.PuzzleTest
```

The test prints one shortest route per puzzle. Uppercase letters are pushes and lowercase letters are walks.
