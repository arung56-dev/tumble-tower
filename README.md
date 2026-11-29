# Tumble Tower

Console version of the Tumble Tower block-stacking game in Java.

## Data structures used
- **Stack** - the tower (push/pop), temporary stack for removing a block from a lower level, move history for undo
- **Queue** - players waiting for their turn (add at rear, remove from front, move to rear after the turn)
- **Linked List** - tower state level by level (insert a placed block, unlink a removed block, display after every move)

## Features
Block search by number or colour, rule checking with messages for invalid moves, undo, move history,
tower stability status, game statistics (total moves, blocks removed/placed, player-wise moves).

## How to run
```
javac TumbleTower.java
java TumbleTower
```
Requires JDK 11 or later (tested with Java 21).

## Rules used
- Level 1 (base) and the two top blocks cannot be removed.
- A removed block is always placed on the top.
- Taking a block from a lower level adds more risk; the tower collapses when stability reaches 0%.
