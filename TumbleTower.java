import java.util.*;

// ================= CUSTOM EXCEPTION =================
class InvalidMoveException extends Exception {
    public InvalidMoveException(String message) {
        super(message);
    }
}

// ================= BLOCK =================
class Block {
    private final int number;
    private final String colour;
    private int level;                       // position from the bottom (1 = base)

    public Block(int number, String colour, int level) {
        this.number = number;
        this.colour = colour;
        this.level = level;
    }

    public int getNumber()    { return number; }
    public String getColour() { return colour; }
    public int getLevel()     { return level; }
    public void setLevel(int level) { this.level = level; }

    @Override
    public String toString() {
        return "Block #" + number + " (" + colour + ")";
    }
}

// ================= MOVE (stored in the history stack) =================
class Move {
    final String player;
    final Block block;
    final int fromLevel;
    final int risk;

    Move(String player, Block block, int fromLevel, int risk) {
        this.player = player;
        this.block = block;
        this.fromLevel = fromLevel;
        this.risk = risk;
    }
}

// ================= QUALITY 3: LINKED LIST OF BLOCKS =================
class BlockNode {
    Block block;
    BlockNode next;
    BlockNode(Block block) { this.block = block; }
}

// Singly linked list: head = bottom level, last node = top level
class TowerLinkedList {
    private BlockNode head;
    private int size;

    public int size() { return size; }

    // insert a newly placed block at the top (end of the list)
    public void insertAtTop(Block b) {
        BlockNode node = new BlockNode(b);
        if (head == null) {
            head = node;
        } else {
            BlockNode cur = head;
            while (cur.next != null) cur = cur.next;
            cur.next = node;
        }
        size++;
        refreshLevels();
    }

    // insert a block so that it becomes the given level (used by undo)
    public void insertAtLevel(int level, Block b) {
        BlockNode node = new BlockNode(b);
        if (level == 1) {
            node.next = head;
            head = node;
        } else {
            BlockNode cur = head;
            for (int i = 1; i < level - 1 && cur != null; i++) cur = cur.next;
            node.next = cur.next;
            cur.next = node;
        }
        size++;
        refreshLevels();
    }

    // delete a removed block by unlinking its node
    public boolean deleteByNumber(int number) {
        if (head == null) return false;
        if (head.block.getNumber() == number) {
            head = head.next;
        } else {
            BlockNode cur = head;
            while (cur.next != null && cur.next.block.getNumber() != number) cur = cur.next;
            if (cur.next == null) return false;
            cur.next = cur.next.next;          // unlink the node
        }
        size--;
        refreshLevels();
        return true;
    }

    // update the level number stored in every block
    private void refreshLevels() {
        int level = 1;
        for (BlockNode cur = head; cur != null; cur = cur.next) {
            cur.block.setLevel(level++);
        }
    }

    // display the tower level by level (top level printed first)
    public void display() {
        if (head == null) {
            System.out.println("The tower is empty.");
            return;
        }
        List<String> lines = new ArrayList<>();
        for (BlockNode cur = head; cur != null; cur = cur.next) {
            lines.add(String.format("Level %2d : [#%-2d %-7s]",
                    cur.block.getLevel(), cur.block.getNumber(), cur.block.getColour()));
        }
        System.out.println("\n        TUMBLE TOWER (top)");
        for (int i = lines.size() - 1; i >= 0; i--) {
            System.out.println("        " + lines.get(i));
        }
        System.out.println("        ------ base ------");
    }
}

// ================= QUALITY 1: STACK OF BLOCKS =================
class Tower {
    private final Stack<Block> stack = new Stack<>();            // bottom ... top
    private final TowerLinkedList levels = new TowerLinkedList(); // same blocks, level by level
    private static final String[] COLOURS =
            {"Red", "Green", "Blue", "Yellow", "Pink", "Purple"};

    public Tower(int blockCount) {
        for (int i = 1; i <= blockCount; i++) {
            Block b = new Block(i, COLOURS[(i - 1) % COLOURS.length], i);
            stack.push(b);                    // push each new block on the top
            levels.insertAtTop(b);
        }
    }

    public int height() { return stack.size(); }
    public Block top()  { return stack.peek(); }

    // Rules: base block and the two top blocks cannot be removed
    public void validateLevel(int level) throws InvalidMoveException {
        int h = height();
        if (level < 1 || level > h) {
            throw new InvalidMoveException("Level " + level + " does not exist. Choose 1 to " + h + ".");
        }
        if (level == 1) {
            throw new InvalidMoveException("The base block (level 1) supports the whole tower and cannot be removed.");
        }
        if (level >= h - 1) {
            throw new InvalidMoveException("Level " + level + " is not accessible: the top two blocks cannot be removed.");
        }
    }

    // QUALITY 1 + temporary stack: remove a block from any allowed level
    public Block removeFromLevel(int level) throws InvalidMoveException {
        validateLevel(level);
        Stack<Block> temp = new Stack<>();                // additional stack
        int above = stack.size() - level;                 // blocks above the selected one
        for (int i = 0; i < above; i++) {
            temp.push(stack.pop());                       // temporarily remove them
        }
        Block target = stack.pop();                       // the selected block
        while (!temp.isEmpty()) {
            stack.push(temp.pop());                       // restore the remaining blocks
        }
        levels.deleteByNumber(target.getNumber());        // unlink from the linked list
        return target;
    }

    // a removed block may be placed only on the top
    public void placeOnTop(Block b) {
        stack.push(b);
        levels.insertAtTop(b);
    }

    // used by undo: take the top block off again
    public Block takeFromTop() {
        Block b = stack.pop();
        levels.deleteByNumber(b.getNumber());
        return b;
    }

    // used by undo: put a block back at its old level
    public void insertAtLevel(int level, Block b) {
        Stack<Block> temp = new Stack<>();
        int above = stack.size() - (level - 1);
        for (int i = 0; i < above; i++) {
            temp.push(stack.pop());
        }
        stack.push(b);
        while (!temp.isEmpty()) {
            stack.push(temp.pop());
        }
        levels.insertAtLevel(level, b);
    }

    // search by number or colour - returns the matching blocks
    public Block findByNumber(int number) {
        for (Block b : stack) {
            if (b.getNumber() == number) return b;
        }
        return null;
    }

    public List<Block> findByColour(String colour) {
        List<Block> result = new ArrayList<>();
        for (Block b : stack) {
            if (b.getColour().equalsIgnoreCase(colour)) result.add(b);
        }
        return result;
    }

    public void display() { levels.display(); }
}

// ================= GAME (players queue, history stack, statistics) =================
class TumbleTowerGame {
    private final Tower tower;
    private final Deque<String> players = new ArrayDeque<>();           // QUALITY 2: queue
    private final Stack<Move> history = new Stack<>();                  // undo history
    private final Map<String, Integer> playerMoves = new LinkedHashMap<>();
    private int stability = 100;
    private int totalMoves = 0, blocksRemoved = 0, blocksPlaced = 0;
    private boolean gameOver = false;
    private String loser = null;

    public TumbleTowerGame(int blocks, List<String> names) {
        tower = new Tower(blocks);
        for (String n : names) addPlayer(n);
    }

    public boolean isGameOver() { return gameOver; }
    public Tower getTower()     { return tower; }

    // ---- QUEUE operations ----
    public void addPlayer(String name) {
        players.offer(name);                              // add at the rear
        playerMoves.put(name, 0);
    }

    public String currentPlayer() { return players.peek(); }

    public void showQueue() {
        System.out.println("\n--- PLAYER QUEUE (front -> rear) ---");
        int pos = 1;
        for (String p : players) {
            System.out.println(pos + ". " + p + (pos == 1 ? "   <- current turn" : ""));
            pos++;
        }
    }

    // ---- one complete turn ----
    public void playTurn(int level) throws InvalidMoveException {
        if (gameOver) throw new InvalidMoveException("The game is over.");
        String player = players.poll();                   // remove the player at the front
        try {
            int risk = 1 + (tower.height() - level) / 4;  // deeper block = higher risk
            Block b = tower.removeFromLevel(level);       // may throw InvalidMoveException
            tower.placeOnTop(b);
            stability -= risk;
            totalMoves++; blocksRemoved++; blocksPlaced++;
            playerMoves.put(player, playerMoves.get(player) + 1);
            history.push(new Move(player, b, level, risk));
            System.out.println(player + " removed " + b + " from level " + level
                    + " and placed it on the top (level " + b.getLevel() + ").");
            System.out.println("Risk added: " + risk + "   Stability: " + Math.max(stability, 0) + "%");
            if (stability <= 0) {
                gameOver = true;
                loser = player;
                System.out.println("\n*** THE TOWER HAS COLLAPSED! " + player + " loses. ***");
            }
        } catch (InvalidMoveException e) {
            players.addFirst(player);                     // invalid move: same player tries again
            throw e;
        }
        players.offer(player);                            // move the player to the rear
    }

    // ---- undo the last valid move ----
    public void undo() throws InvalidMoveException {
        if (gameOver) throw new InvalidMoveException("The game is over; undo is not allowed.");
        if (history.isEmpty()) throw new InvalidMoveException("There is no move to undo.");
        Move m = history.pop();
        Block b = tower.takeFromTop();                    // block goes back from the top ...
        tower.insertAtLevel(m.fromLevel, b);              // ... to its old level
        stability += m.risk;
        totalMoves--; blocksRemoved--; blocksPlaced--;
        playerMoves.put(m.player, playerMoves.get(m.player) - 1);
        String last = players.pollLast();                 // the player returns to the front
        players.addFirst(last);
        System.out.println("Undo done: " + b + " is back at level " + m.fromLevel
                + ". It is " + m.player + "'s turn again.");
    }

    public void showHistory() {
        System.out.println("\n--- MOVE HISTORY (latest first) ---");
        if (history.isEmpty()) {
            System.out.println("No moves have been made.");
            return;
        }
        int n = history.size();
        for (int i = history.size() - 1; i >= 0; i--) {
            Move m = history.get(i);
            System.out.println("Move " + (i + 1) + ": " + m.player + " moved " + m.block
                    + " from level " + m.fromLevel + " to the top");
        }
    }

    // ---- block tracking ----
    public void searchByNumber(int number) {
        Block b = tower.findByNumber(number);
        if (b == null) System.out.println("No block with number " + number + " in the tower.");
        else System.out.println(b + " is at level " + b.getLevel() + " of " + tower.height() + ".");
    }

    public void searchByColour(String colour) {
        List<Block> list = tower.findByColour(colour);
        if (list.isEmpty()) {
            System.out.println("No " + colour + " blocks found.");
            return;
        }
        for (Block b : list) {
            System.out.println(b + " is at level " + b.getLevel());
        }
    }

    // ---- tower status and statistics ----
    public String status() {
        if (stability <= 0)  return "COLLAPSED";
        if (stability < 30)  return "UNSTABLE";
        if (stability < 60)  return "WARNING";
        return "STABLE";
    }

    public void showStatus() {
        System.out.println("\n--- TOWER STATUS ---");
        System.out.println("Blocks in tower : " + tower.height());
        System.out.println("Levels          : " + tower.height());
        System.out.println("Stability       : " + Math.max(stability, 0) + "%  (" + status() + ")");
    }

    public void showStatistics() {
        showStatus();
        System.out.println("\n--- GAME STATISTICS ---");
        System.out.println("Total moves    : " + totalMoves);
        System.out.println("Blocks removed : " + blocksRemoved);
        System.out.println("Blocks placed  : " + blocksPlaced);
        System.out.println("Player-wise moves:");
        for (Map.Entry<String, Integer> e : playerMoves.entrySet()) {
            System.out.println("  " + e.getKey() + " : " + e.getValue());
        }
        if (gameOver) System.out.println("Result: tower collapsed, " + loser + " loses.");
    }
}

// ================= MAIN CLASS =================
public class TumbleTower {
    private static final Scanner sc = new Scanner(System.in);

    public static void main(String[] args) {
        System.out.println("===== TUMBLE TOWER =====");
        System.out.print("Enter player names separated by commas: ");
        List<String> names = new ArrayList<>();
        for (String n : sc.nextLine().split(",")) {
            if (!n.trim().isEmpty()) names.add(n.trim());
        }
        if (names.size() < 2) {
            System.out.println("At least two players are needed. Using Player1 and Player2.");
            names = Arrays.asList("Player1", "Player2");
        }
        TumbleTowerGame game = new TumbleTowerGame(18, names);
        game.getTower().display();

        int choice = 0;
        try {
            do {
                System.out.println("\n===== TUMBLE TOWER MENU =====");
                System.out.println("Current turn: " + game.currentPlayer());
                System.out.println("1. Show tower (level by level)");
                System.out.println("2. Take turn (remove a block and place it on top)");
                System.out.println("3. Search block by number");
                System.out.println("4. Search blocks by colour");
                System.out.println("5. Add a new player (rear of the queue)");
                System.out.println("6. Show player queue");
                System.out.println("7. Undo last move");
                System.out.println("8. Show move history");
                System.out.println("9. Show tower status and statistics");
                System.out.println("10. Exit");
                System.out.print("Enter choice: ");
                try {
                    choice = readInt("menu choice");
                    handleChoice(choice, game);
                } catch (InvalidMoveException e) {
                    System.out.println("Invalid move: " + e.getMessage());
                } catch (NoSuchElementException e) {
                    System.out.println("\nNo more input available. Exiting.");
                    choice = 10;
                }
            } while (choice != 10);
        } finally {
            game.showStatistics();
            sc.close();
        }
    }

    private static void handleChoice(int choice, TumbleTowerGame game) throws InvalidMoveException {
        switch (choice) {
            case 1:
                game.getTower().display();
                break;
            case 2:
                System.out.print(game.currentPlayer() + ", enter the level to remove: ");
                int level = readInt("level");
                game.playTurn(level);
                game.getTower().display();
                break;
            case 3:
                System.out.print("Enter block number: ");
                game.searchByNumber(readInt("block number"));
                break;
            case 4:
                System.out.print("Enter colour: ");
                game.searchByColour(sc.nextLine().trim());
                break;
            case 5:
                System.out.print("Enter new player name: ");
                String name = sc.nextLine().trim();
                if (name.isEmpty()) throw new InvalidMoveException("Player name cannot be empty.");
                game.addPlayer(name);
                System.out.println(name + " joined at the rear of the queue.");
                break;
            case 6:
                game.showQueue();
                break;
            case 7:
                game.undo();
                game.getTower().display();
                break;
            case 8:
                game.showHistory();
                break;
            case 9:
                game.showStatistics();
                break;
            case 10:
                System.out.println("Thank you for playing Tumble Tower!");
                break;
            default:
                System.out.println("Invalid menu choice. Please enter 1 to 10.");
        }
    }

    private static int readInt(String field) throws InvalidMoveException {
        String input = sc.nextLine().trim();
        try {
            return Integer.parseInt(input);
        } catch (NumberFormatException e) {
            throw new InvalidMoveException("Please enter a valid number for " + field + ".");
        }
    }
}
