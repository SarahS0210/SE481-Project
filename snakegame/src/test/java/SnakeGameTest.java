

import java.lang.reflect.*;
import java.awt.event.*;
import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import edu.se481.Direction;
import edu.se481.SnakeGame;
import edu.se481.BoardPanel;
import edu.se481.TileType;
import edu.se481.Clock;

import java.awt.Point;
import java.awt.Robot;
import java.awt.event.KeyEvent;
import java.util.LinkedList;

class SnakeGameTest {

    private SnakeGame instance;
    private Robot robot;

    @BeforeEach
    void setUp() throws Exception {
        Constructor<SnakeGame> constructor = SnakeGame.class.getDeclaredConstructor();
        constructor.setAccessible(true);
        instance = constructor.newInstance();

        robot = new Robot();

        instance.requestFocus();
        Thread.sleep(100);

        Method startGame = SnakeGame.class.getDeclaredMethod("startGame");
        startGame.setAccessible(true);

        new Thread(() -> {
            try {
                startGame.invoke(instance);
            } catch (Exception e) {}
        }).start();

        Thread.sleep(200);
    }

    @AfterEach
    void tearDown() throws Exception {
        robot = null;
        instance.dispose();
    }

    /**
     * Sends a key press straight to the game window's key listener. A real
     * java.awt.Robot key press goes to whichever window has keyboard focus,
     * which on macOS is usually the terminal, not the test's game window.
     */
    private void pressKey(int keyCode) {
        long now = System.currentTimeMillis();
        instance.dispatchEvent(new KeyEvent(instance, KeyEvent.KEY_PRESSED, now, 0, keyCode, KeyEvent.CHAR_UNDEFINED));
        instance.dispatchEvent(new KeyEvent(instance, KeyEvent.KEY_RELEASED, now, 0, keyCode, KeyEvent.CHAR_UNDEFINED));
    }

    private Object getField(String fieldName) throws Exception {
        Field field = SnakeGame.class.getDeclaredField(fieldName);
        field.setAccessible(true);
        return field.get(instance);
    }

    private void setField(String fieldName, Object value) throws Exception {
        Field field = SnakeGame.class.getDeclaredField(fieldName);
        field.setAccessible(true);
        field.set(instance, value);
    }

    private Object invokeMethod(String methodName) throws Exception {
        Method method = SnakeGame.class.getDeclaredMethod(methodName);
        method.setAccessible(true);
        return method.invoke(instance);
    }

    @Test
    void testInitializeScore() throws Exception {
        int score = (int) getField("score");
        assertEquals(0, score);
    }

    @Test
    void testFruitsEaten() throws Exception {
        int fruitsEaten = (int) getField("fruitsEaten");
        assertEquals(0, fruitsEaten);
    }

    @Test
    void testFruitsSpawn() throws Exception {
        int nextFruit = (int) getField("nextFruitScore");
        assertEquals(0, nextFruit);
    }

    @Test
    void testPPC_DirectExit() throws Exception {
        assertNotNull(instance);
        assertEquals("Snake Remake", instance.getTitle());
        assertTrue(instance.getLayout() instanceof java.awt.BorderLayout);
    }

    @Test
    void testWKey_Path1() throws Exception {
        setField("isPaused", false);
        setField("isGameOver", false);

        LinkedList<Direction> dirs = (LinkedList<Direction>) getField("directions");
        int sizeBefore = dirs.size();

        pressKey(KeyEvent.VK_W);

        Thread.sleep(100);

        assertTrue(dirs.size() >= sizeBefore);
    }

    @Test
    void testBlockedWhenPaused_Path2() throws Exception {
        setField("isPaused", true);
        setField("isGameOver", false);

        LinkedList<Direction> dirs = (LinkedList<Direction>) getField("directions");
        int sizeBefore = dirs.size();

        pressKey(KeyEvent.VK_W);

        Thread.sleep(100);

        assertEquals(sizeBefore, dirs.size());
    }

    @Test
    void testBlockedWhenGameOver_Path3() throws Exception {
        setField("isPaused", false);
        setField("isGameOver", true);

        LinkedList<Direction> dirs = (LinkedList<Direction>) getField("directions");
        int sizeBefore = dirs.size();

        pressKey(KeyEvent.VK_W);

        Thread.sleep(100);

        assertEquals(sizeBefore, dirs.size());
    }

    @Test
    void testMaxDirectionLimit_Path4() throws Exception {
        setField("isPaused", false);
        setField("isGameOver", false);

        LinkedList<Direction> dirs = (LinkedList<Direction>) getField("directions");

        dirs.clear();
        dirs.add(Direction.North);
        dirs.add(Direction.East);
        dirs.add(Direction.South);

        int sizeBefore = dirs.size();

        pressKey(KeyEvent.VK_W);

        Thread.sleep(100);

        assertEquals(sizeBefore, dirs.size());
    }

    @Test
    void testOppositeDirectionBlocked_Path5() throws Exception {
        setField("isPaused", false);
        setField("isGameOver", false);

        LinkedList<Direction> dirs = (LinkedList<Direction>) getField("directions");

        dirs.clear();
        dirs.add(Direction.North);

        int sizeBefore = dirs.size();

        pressKey(KeyEvent.VK_S);

        Thread.sleep(100);

        assertEquals(sizeBefore, dirs.size());
    }

    @Test
    void testPauseToggle_Path6() throws Exception {
        setField("isGameOver", false);

        boolean before = (boolean) getField("isPaused");

        pressKey(KeyEvent.VK_P);

        Thread.sleep(100);

        boolean after = (boolean) getField("isPaused");

        assertNotEquals(before, after);
    }

    @Test
    void testEnterReset_Path7() throws Exception {
        setField("isNewGame", true);

        Method resetGame = SnakeGame.class.getDeclaredMethod("resetGame");
        resetGame.setAccessible(true);

        resetGame.invoke(instance);

        boolean isNewGame = (boolean) getField("isNewGame");

        assertFalse(isNewGame);
    }

    /**
     * Puts the game in a known state for updateGame() tests: reset the game
     * (so the snake and direction list are filled in), then clear the board
     * and place only the head, so no randomly spawned fruit gets in the way.
     */
    private Point resetToKnownBoard() throws Exception {
        invokeMethod("resetGame");
        Field boardField = SnakeGame.class.getDeclaredField("board");
        boardField.setAccessible(true);
        BoardPanel bp = (BoardPanel) boardField.get(instance);
        bp.clearBoard();
        LinkedList<Point> snake = (LinkedList<Point>) getField("snake");
        Point head = snake.peekFirst();
        bp.setTile(head, TileType.SnakeHead);
        return head;
    }

    @Test
    void testUpdateGameFruit_Path8() throws Exception {
        Point head = resetToKnownBoard();
        setField("fruitsEaten", 0);
        setField("score", 0);
        setField("nextFruitScore", 50);

        // Put a fruit right in front of the snake (it starts heading North).
        Field boardField = SnakeGame.class.getDeclaredField("board");
        boardField.setAccessible(true);
        BoardPanel bp = (BoardPanel) boardField.get(instance);
        bp.setTile(head.x, head.y - 1, TileType.Fruit);

        Method updateGame = SnakeGame.class.getDeclaredMethod("updateGame");
        updateGame.setAccessible(true);

        updateGame.invoke(instance);

        assertEquals(1, (int) getField("fruitsEaten"));
        assertEquals(50, (int) getField("score"));
    }

    @Test
    void testUpdateGameGameOver_Path9() throws Exception {
        resetToKnownBoard();
        // Head on the top row, heading North: the next move hits the wall.
        setupSnakeAt(5, 0, Direction.North);

        Method updateGame = SnakeGame.class.getDeclaredMethod("updateGame");
        updateGame.setAccessible(true);

        updateGame.invoke(instance);

        boolean gameOver = (boolean) getField("isGameOver");

        assertTrue(gameOver);
    }

    @Test
    void testNextFruitScoreDecrement_Path10() throws Exception {
        resetToKnownBoard();
        setField("nextFruitScore", 20);

        Method updateGame = SnakeGame.class.getDeclaredMethod("updateGame");
        updateGame.setAccessible(true);

        updateGame.invoke(instance);

        int score = (int) getField("nextFruitScore");

        assertEquals(19, score);
    }
    @Test
    void testStartGameInitialization_Path1() throws Exception {
        Method startGame = SnakeGame.class.getDeclaredMethod("startGame");
        startGame.setAccessible(true);

        Thread t = new Thread(() -> {
            try { startGame.invoke(instance); } catch (Exception e) {}
        });
        t.start();

        Thread.sleep(200);

        assertNotNull(getField("random"));
        assertNotNull(getField("snake"));
        assertNotNull(getField("directions"));
        assertNotNull(getField("logicTimer"));
    }

    @Test
    void testStartGameInitialFlags_Path2() throws Exception {
        Method startGame = SnakeGame.class.getDeclaredMethod("startGame");
        startGame.setAccessible(true);

        Thread t = new Thread(() -> {
            try { startGame.invoke(instance); } catch (Exception e) {}
        });
        t.start();

        Thread.sleep(200);

        boolean isNewGame = (boolean) getField("isNewGame");

        assertTrue(isNewGame);
    }

    @Test
    void testStartGameInitialCollections_Path3() throws Exception {
        Method startGame = SnakeGame.class.getDeclaredMethod("startGame");
        startGame.setAccessible(true);

        Thread t = new Thread(() -> {
            try { startGame.invoke(instance); } catch (Exception e) {}
        });
        t.start();

        Thread.sleep(200);

        LinkedList<?> snake = (LinkedList<?>) getField("snake");
        LinkedList<?> dirs = (LinkedList<?>) getField("directions");

        assertNotNull(snake);
        assertNotNull(dirs);
        assertEquals(0, dirs.size());
    }
    /*UPDATE SNAKE FUNCTION TESTS*/
    private Method getUpdateSnake() throws Exception {
        Method m = SnakeGame.class.getDeclaredMethod("updateSnake");
        m.setAccessible(true);
        return m;
    }
 
    private void setupSnakeAt(int x, int y, Direction dir) throws Exception {
        LinkedList<Point> snake = new LinkedList<>();
        snake.add(new Point(x, y));
        setField("snake", snake);
 
        LinkedList<Direction> dirs = new LinkedList<>();
        dirs.add(dir);
        setField("directions", dirs);
    }
 
    private void setupSnakeAt(int x, int y, Direction dir, int snakeLength) throws Exception {
        LinkedList<Point> snake = new LinkedList<>();
        snake.add(new Point(x, y));
        for (int i = 1; i < snakeLength; i++) {
            snake.add(new Point(x, y + i));
        }
        setField("snake", snake);
 
        LinkedList<Direction> dirs = new LinkedList<>();
        dirs.add(dir);
        setField("directions", dirs);
    }
 
    @Test
    void testUpdateSnake_NorthHitsWall_Path1_2_3_7_11_12() throws Exception {
        setupSnakeAt(5, 0, Direction.North);
 
        Method updateSnake = getUpdateSnake();
        TileType result = (TileType) updateSnake.invoke(instance);
 
        assertEquals(TileType.SnakeBody, result);
    }
 
    @Test
    void testUpdateSnake_NorthMovesFreeShortSnake_Path1_2_3_7_11_13_15_18() throws Exception {
        setupSnakeAt(5, 5, Direction.North, 1);
 
        Method board = SnakeGame.class.getDeclaredMethod("resetGame");
 
        Field boardField = SnakeGame.class.getDeclaredField("board");
        boardField.setAccessible(true);
        BoardPanel bp = (BoardPanel) boardField.get(instance);
        bp.clearBoard();
 
        LinkedList<Point> snake = (LinkedList<Point>) getField("snake");
        bp.setTile(snake.peekFirst(), TileType.SnakeHead);
 
        Method updateSnake = getUpdateSnake();
        TileType result = (TileType) updateSnake.invoke(instance);
 
        assertNotEquals(TileType.SnakeBody, result);
 
        LinkedList<Point> snakeAfter = (LinkedList<Point>) getField("snake");
        assertEquals(new Point(5, 4), snakeAfter.peekFirst());
    }
 
    @Test
    void testUpdateSnake_NorthTailRemovedNoCollision_Path1_2_3_7_11_13_14_15_18() throws Exception {
        Field boardField = SnakeGame.class.getDeclaredField("board");
        boardField.setAccessible(true);
        BoardPanel bp = (BoardPanel) boardField.get(instance);
        bp.clearBoard();
 
        setupSnakeAt(5, 5, Direction.North, 6);
 
        LinkedList<Point> snake = (LinkedList<Point>) getField("snake");
        for (Point p : snake) {
            bp.setTile(p, TileType.SnakeBody);
        }
        bp.setTile(snake.peekFirst(), TileType.SnakeHead);
 
        Method updateSnake = getUpdateSnake();
        TileType result = (TileType) updateSnake.invoke(instance);
 
        assertNotEquals(TileType.SnakeBody, result);
    }
 
    @Test
    void testUpdateSnake_NorthTailRemovedCollision_Path1_2_3_7_11_13_14_15_16_18() throws Exception {
        Field boardField = SnakeGame.class.getDeclaredField("board");
        boardField.setAccessible(true);
        BoardPanel bp = (BoardPanel) boardField.get(instance);
        bp.clearBoard();
 
        setupSnakeAt(5, 5, Direction.North, 6);
 
        LinkedList<Point> snake = (LinkedList<Point>) getField("snake");
        for (Point p : snake) {
            bp.setTile(p, TileType.SnakeBody);
        }
        bp.setTile(snake.peekFirst(), TileType.SnakeHead);
        bp.setTile(5, 4, TileType.SnakeBody);
 
        int sizeBefore = snake.size();
 
        Method updateSnake = getUpdateSnake();
        updateSnake.invoke(instance);
 
        LinkedList<Point> snakeAfter = (LinkedList<Point>) getField("snake");
        assertTrue(snakeAfter.size() <= sizeBefore);
    }
 
    @Test
    void testUpdateSnake_NorthDirectionPolled_Path1_2_3_4_7_11_13_14_15_16_17_18() throws Exception {
        Field boardField = SnakeGame.class.getDeclaredField("board");
        boardField.setAccessible(true);
        BoardPanel bp = (BoardPanel) boardField.get(instance);
        bp.clearBoard();
 
        LinkedList<Point> snake = new LinkedList<>();
        snake.add(new Point(5, 5));
        for (int i = 1; i < 6; i++) snake.add(new Point(5, 5 + i));
        setField("snake", snake);
        for (Point p : snake) bp.setTile(p, TileType.SnakeBody);
        bp.setTile(snake.peekFirst(), TileType.SnakeHead);
 
        LinkedList<Direction> dirs = new LinkedList<>();
        dirs.add(Direction.North);
        dirs.add(Direction.East);
        setField("directions", dirs);
 
        Method updateSnake = getUpdateSnake();
        updateSnake.invoke(instance);
 
        LinkedList<Direction> dirsAfter = (LinkedList<Direction>) getField("directions");
        assertEquals(1, dirsAfter.size());
        assertEquals(Direction.East, dirsAfter.peekFirst());
    }
 
    @Test
    void testUpdateSnake_SouthHitsWall_Path1_2_4_8_11_12() throws Exception {
        Field boardField = SnakeGame.class.getDeclaredField("board");
        boardField.setAccessible(true);
        BoardPanel bp = (BoardPanel) boardField.get(instance);
 
        int bottomRow = BoardPanel.ROW_COUNT - 1;
        setupSnakeAt(5, bottomRow, Direction.South);
 
        Method updateSnake = getUpdateSnake();
        TileType result = (TileType) updateSnake.invoke(instance);
 
        assertEquals(TileType.SnakeBody, result);
    }
 
    @Test
    void testUpdateSnake_SouthMovesFreeShortSnake_Path1_2_4_8_11_13_15_18() throws Exception {
        Field boardField = SnakeGame.class.getDeclaredField("board");
        boardField.setAccessible(true);
        BoardPanel bp = (BoardPanel) boardField.get(instance);
        bp.clearBoard();
 
        setupSnakeAt(5, 5, Direction.South, 1);
        bp.setTile(5, 5, TileType.SnakeHead);
 
        Method updateSnake = getUpdateSnake();
        TileType result = (TileType) updateSnake.invoke(instance);
 
        assertNotEquals(TileType.SnakeBody, result);
 
        LinkedList<Point> snakeAfter = (LinkedList<Point>) getField("snake");
        assertEquals(new Point(5, 6), snakeAfter.peekFirst());
    }
 
    @Test
    void testUpdateSnake_SouthTailRemovedNoBodyCollision_Path1_2_4_8_11_13_14_15_18() throws Exception {
        Field boardField = SnakeGame.class.getDeclaredField("board");
        boardField.setAccessible(true);
        BoardPanel bp = (BoardPanel) boardField.get(instance);
        bp.clearBoard();
 
        // Body trails ABOVE the head, so moving South goes into free space.
        LinkedList<Point> snake = new LinkedList<>();
        for (int i = 0; i < 6; i++) snake.add(new Point(5, 10 - i));
        setField("snake", snake);
        LinkedList<Direction> dirs = new LinkedList<>();
        dirs.add(Direction.South);
        setField("directions", dirs);
 
        for (Point p : snake) bp.setTile(p, TileType.SnakeBody);
        bp.setTile(snake.peekFirst(), TileType.SnakeHead);
 
        Method updateSnake = getUpdateSnake();
        TileType result = (TileType) updateSnake.invoke(instance);
 
        assertNotEquals(TileType.SnakeBody, result);
        assertEquals(new Point(5, 11), ((LinkedList<Point>) getField("snake")).peekFirst());
    }
 
    @Test
    void testUpdateSnake_SouthFreeNoTailRemove_Path1_2_4_8_11_13_15_16_18() throws Exception {
        Field boardField = SnakeGame.class.getDeclaredField("board");
        boardField.setAccessible(true);
        BoardPanel bp = (BoardPanel) boardField.get(instance);
        bp.clearBoard();
 
        setupSnakeAt(5, 5, Direction.South, 1);
        bp.setTile(5, 5, TileType.SnakeHead);
 
        int sizeBefore = ((LinkedList<Point>) getField("snake")).size();
 
        Method updateSnake = getUpdateSnake();
        TileType result = (TileType) updateSnake.invoke(instance);
 
        LinkedList<Point> snakeAfter = (LinkedList<Point>) getField("snake");
        assertEquals(sizeBefore + 1, snakeAfter.size());
        assertNotEquals(TileType.SnakeBody, result);
    }
 
    @Test
    void testUpdateSnake_SouthDirectionPolled_Path1_2_4_8_11_13_15_16_17_18() throws Exception {
        Field boardField = SnakeGame.class.getDeclaredField("board");
        boardField.setAccessible(true);
        BoardPanel bp = (BoardPanel) boardField.get(instance);
        bp.clearBoard();
 
        setupSnakeAt(5, 5, Direction.South, 1);
        bp.setTile(5, 5, TileType.SnakeHead);
 
        LinkedList<Direction> dirs = (LinkedList<Direction>) getField("directions");
        dirs.add(Direction.East);
 
        Method updateSnake = getUpdateSnake();
        updateSnake.invoke(instance);
 
        LinkedList<Direction> dirsAfter = (LinkedList<Direction>) getField("directions");
        assertEquals(1, dirsAfter.size());
        assertEquals(Direction.East, dirsAfter.peekFirst());
    }
 
    @Test
    void testUpdateSnake_WestHitsWall_Path1_2_5_9_11_12() throws Exception {
        setupSnakeAt(0, 5, Direction.West);
 
        Method updateSnake = getUpdateSnake();
        TileType result = (TileType) updateSnake.invoke(instance);
 
        assertEquals(TileType.SnakeBody, result);
    }
 
    @Test
    void testUpdateSnake_WestMovesFreeShortSnake_Path1_2_5_9_11_13_15_18() throws Exception {
        Field boardField = SnakeGame.class.getDeclaredField("board");
        boardField.setAccessible(true);
        BoardPanel bp = (BoardPanel) boardField.get(instance);
        bp.clearBoard();
 
        setupSnakeAt(5, 5, Direction.West, 1);
        bp.setTile(5, 5, TileType.SnakeHead);
 
        Method updateSnake = getUpdateSnake();
        TileType result = (TileType) updateSnake.invoke(instance);
 
        assertNotEquals(TileType.SnakeBody, result);
 
        LinkedList<Point> snakeAfter = (LinkedList<Point>) getField("snake");
        assertEquals(new Point(4, 5), snakeAfter.peekFirst());
    }
 
    @Test
    void testUpdateSnake_WestTailRemovedNoBodyCollision_Path1_2_5_9_11_13_14_15_18() throws Exception {
        Field boardField = SnakeGame.class.getDeclaredField("board");
        boardField.setAccessible(true);
        BoardPanel bp = (BoardPanel) boardField.get(instance);
        bp.clearBoard();
 
        setupSnakeAt(5, 5, Direction.West, 6);
 
        LinkedList<Point> snake = (LinkedList<Point>) getField("snake");
        for (Point p : snake) bp.setTile(p, TileType.SnakeBody);
        bp.setTile(snake.peekFirst(), TileType.SnakeHead);
 
        Method updateSnake = getUpdateSnake();
        TileType result = (TileType) updateSnake.invoke(instance);
 
        assertNotEquals(TileType.SnakeBody, result);
    }
 
    @Test
    void testUpdateSnake_WestTailRemovedThenBodyCollision_Path1_2_5_9_11_13_14_15_18_dup() throws Exception {
        Field boardField = SnakeGame.class.getDeclaredField("board");
        boardField.setAccessible(true);
        BoardPanel bp = (BoardPanel) boardField.get(instance);
        bp.clearBoard();
 
        setupSnakeAt(5, 5, Direction.West, 6);
 
        LinkedList<Point> snake = (LinkedList<Point>) getField("snake");
        for (Point p : snake) bp.setTile(p, TileType.SnakeBody);
        bp.setTile(snake.peekFirst(), TileType.SnakeHead);
        bp.setTile(4, 5, TileType.SnakeBody);
 
        int sizeBefore = snake.size();
 
        Method updateSnake = getUpdateSnake();
        updateSnake.invoke(instance);
 
        LinkedList<Point> snakeAfter = (LinkedList<Point>) getField("snake");
        assertTrue(snakeAfter.size() <= sizeBefore);
    }
 
    @Test
    void testUpdateSnake_WestTailRemovedMovesAndPolls_Path1_2_5_9_11_13_14_15_16_18() throws Exception {
        Field boardField = SnakeGame.class.getDeclaredField("board");
        boardField.setAccessible(true);
        BoardPanel bp = (BoardPanel) boardField.get(instance);
        bp.clearBoard();
 
        setupSnakeAt(5, 5, Direction.West, 6);
 
        LinkedList<Point> snake = (LinkedList<Point>) getField("snake");
        for (Point p : snake) bp.setTile(p, TileType.SnakeBody);
        bp.setTile(snake.peekFirst(), TileType.SnakeHead);
 
        Method updateSnake = getUpdateSnake();
        TileType result = (TileType) updateSnake.invoke(instance);
 
        LinkedList<Point> snakeAfter = (LinkedList<Point>) getField("snake");
        assertEquals(new Point(4, 5), snakeAfter.peekFirst());
        assertNotEquals(TileType.SnakeBody, result);
    }
 
    @Test
    void testUpdateSnake_WestTailRemovedDirectionPolled_Path1_2_5_9_11_13_14_15_16_17_18() throws Exception {
        Field boardField = SnakeGame.class.getDeclaredField("board");
        boardField.setAccessible(true);
        BoardPanel bp = (BoardPanel) boardField.get(instance);
        bp.clearBoard();
 
        setupSnakeAt(5, 5, Direction.West, 6);
 
        LinkedList<Point> snake = (LinkedList<Point>) getField("snake");
        for (Point p : snake) bp.setTile(p, TileType.SnakeBody);
        bp.setTile(snake.peekFirst(), TileType.SnakeHead);
 
        LinkedList<Direction> dirs = (LinkedList<Direction>) getField("directions");
        dirs.add(Direction.North);
 
        Method updateSnake = getUpdateSnake();
        updateSnake.invoke(instance);
 
        LinkedList<Direction> dirsAfter = (LinkedList<Direction>) getField("directions");
        assertEquals(1, dirsAfter.size());
        assertEquals(Direction.North, dirsAfter.peekFirst());
    }
 
    @Test
    void testUpdateSnake_EastHitsWall_Path1_2_6_10_11_12() throws Exception {
        int rightCol = BoardPanel.COL_COUNT - 1;
        setupSnakeAt(rightCol, 5, Direction.East);
 
        Method updateSnake = getUpdateSnake();
        TileType result = (TileType) updateSnake.invoke(instance);
 
        assertEquals(TileType.SnakeBody, result);
    }
 
    @Test
    void testUpdateSnake_EastMovesFreeShortSnake_Path1_2_6_10_11_13_15_18() throws Exception {
        Field boardField = SnakeGame.class.getDeclaredField("board");
        boardField.setAccessible(true);
        BoardPanel bp = (BoardPanel) boardField.get(instance);
        bp.clearBoard();
 
        setupSnakeAt(5, 5, Direction.East, 1);
        bp.setTile(5, 5, TileType.SnakeHead);
 
        Method updateSnake = getUpdateSnake();
        TileType result = (TileType) updateSnake.invoke(instance);
 
        assertNotEquals(TileType.SnakeBody, result);
 
        LinkedList<Point> snakeAfter = (LinkedList<Point>) getField("snake");
        assertEquals(new Point(6, 5), snakeAfter.peekFirst());
    }
 
    @Test
    void testUpdateSnake_EastTailRemovedNoBodyCollision_Path1_2_6_10_13_14_15_18() throws Exception {
        Field boardField = SnakeGame.class.getDeclaredField("board");
        boardField.setAccessible(true);
        BoardPanel bp = (BoardPanel) boardField.get(instance);
        bp.clearBoard();
 
        setupSnakeAt(5, 5, Direction.East, 6);
 
        LinkedList<Point> snake = (LinkedList<Point>) getField("snake");
        for (Point p : snake) bp.setTile(p, TileType.SnakeBody);
        bp.setTile(snake.peekFirst(), TileType.SnakeHead);
 
        Method updateSnake = getUpdateSnake();
        TileType result = (TileType) updateSnake.invoke(instance);
 
        assertNotEquals(TileType.SnakeBody, result);
    }
 
    @Test
    void testUpdateSnake_EastTailRemovedThenMoves_Path1_2_6_10_13_14_15_16_18() throws Exception {
        Field boardField = SnakeGame.class.getDeclaredField("board");
        boardField.setAccessible(true);
        BoardPanel bp = (BoardPanel) boardField.get(instance);
        bp.clearBoard();
 
        setupSnakeAt(5, 5, Direction.East, 6);
 
        LinkedList<Point> snake = (LinkedList<Point>) getField("snake");
        for (Point p : snake) bp.setTile(p, TileType.SnakeBody);
        bp.setTile(snake.peekFirst(), TileType.SnakeHead);
 
        Method updateSnake = getUpdateSnake();
        TileType result = (TileType) updateSnake.invoke(instance);
 
        LinkedList<Point> snakeAfter = (LinkedList<Point>) getField("snake");
        assertEquals(new Point(6, 5), snakeAfter.peekFirst());
        assertNotEquals(TileType.SnakeBody, result);
    }
 
    @Test
    void testUpdateSnake_EastTailRemovedDirectionPolled_Path1_2_6_10_13_14_15_16_17_18() throws Exception {
        Field boardField = SnakeGame.class.getDeclaredField("board");
        boardField.setAccessible(true);
        BoardPanel bp = (BoardPanel) boardField.get(instance);
        bp.clearBoard();
 
        setupSnakeAt(5, 5, Direction.East, 6);
 
        LinkedList<Point> snake = (LinkedList<Point>) getField("snake");
        for (Point p : snake) bp.setTile(p, TileType.SnakeBody);
        bp.setTile(snake.peekFirst(), TileType.SnakeHead);
 
        LinkedList<Direction> dirs = (LinkedList<Direction>) getField("directions");
        dirs.add(Direction.North);
 
        Method updateSnake = getUpdateSnake();
        updateSnake.invoke(instance);
 
        LinkedList<Direction> dirsAfter = (LinkedList<Direction>) getField("directions");
        assertEquals(1, dirsAfter.size());
        assertEquals(Direction.North, dirsAfter.peekFirst());
    }
    /*SPAWN FRUIT FUNCTION TESTS*/
    private Method getSpawnFruit() throws Exception {
        Method m = SnakeGame.class.getDeclaredMethod("spawnFruit");
        m.setAccessible(true);
        return m;
    }

    private BoardPanel getBoardPanel() throws Exception {
        Field f = SnakeGame.class.getDeclaredField("board");
        f.setAccessible(true);
        return (BoardPanel) f.get(instance);
    }

    @Test
    void testSpawnFruit_ResetsNextFruitScore_Path1_2_8() throws Exception {
        setField("nextFruitScore", 0);

        BoardPanel bp = getBoardPanel();
        bp.clearBoard();

        LinkedList<Point> snake = new LinkedList<>();
        for (int x = 0; x < BoardPanel.COL_COUNT; x++) {
            for (int y = 0; y < BoardPanel.ROW_COUNT; y++) {
                if (!(x == 0 && y == 0)) {
                    bp.setTile(x, y, TileType.SnakeBody);
                    snake.add(new Point(x, y));
                }
            }
        }
        snake.addFirst(new Point(0, 0));
        bp.setTile(0, 0, TileType.SnakeHead);
        setField("snake", snake);

        Field rField = SnakeGame.class.getDeclaredField("random");
        rField.setAccessible(true);
        rField.set(instance, new java.util.Random() {
            @Override public int nextInt(int bound) { return 0; }
        });

        getSpawnFruit().invoke(instance);

        int score = (int) getField("nextFruitScore");
        assertEquals(100, score);
    }

    @Test
    void testSpawnFruit_XLoopExitsImmediately_Path1_2_3_4_2_8() throws Exception {
        BoardPanel bp = getBoardPanel();
        bp.clearBoard();

        LinkedList<Point> snake = new LinkedList<>();
        Point head = new Point(0, 0);
        snake.add(head);
        bp.setTile(head, TileType.SnakeHead);
        setField("snake", snake);

        Field rField = SnakeGame.class.getDeclaredField("random");
        rField.setAccessible(true);
        rField.set(instance, new java.util.Random() {
            @Override public int nextInt(int bound) { return 0; }
        });

        getSpawnFruit().invoke(instance);

        int score = (int) getField("nextFruitScore");
        assertEquals(100, score);

        boolean fruitFound = false;
        for (int x = 0; x < BoardPanel.COL_COUNT; x++) {
            for (int y = 0; y < BoardPanel.ROW_COUNT; y++) {
                if (bp.getTile(x, y) == TileType.Fruit) {
                    fruitFound = true;
                }
            }
        }
        assertTrue(fruitFound);
    }

    @Test
    void testSpawnFruit_YLoopIteratesWithoutMatch_Path1_2_3_4_5_4_2_8() throws Exception {
        BoardPanel bp = getBoardPanel();
        bp.clearBoard();

        LinkedList<Point> snake = new LinkedList<>();
        Point head = new Point(0, 0);
        snake.add(head);
        bp.setTile(head, TileType.SnakeHead);

        bp.setTile(0, 1, TileType.SnakeBody);
        snake.add(new Point(0, 1));
        setField("snake", snake);

        Field rField = SnakeGame.class.getDeclaredField("random");
        rField.setAccessible(true);
        rField.set(instance, new java.util.Random() {
            @Override public int nextInt(int bound) { return 1; }
        });

        getSpawnFruit().invoke(instance);

        boolean fruitFound = false;
        for (int x = 0; x < BoardPanel.COL_COUNT; x++) {
            for (int y = 0; y < BoardPanel.ROW_COUNT; y++) {
                if (bp.getTile(x, y) == TileType.Fruit) {
                    fruitFound = true;
                }
            }
        }
        assertTrue(fruitFound);
    }

    @Test
    void testSpawnFruit_FreeCellFoundButIndexNotMatched_Path1_2_3_4_5_6_4_2_8() throws Exception {
        BoardPanel bp = getBoardPanel();
        bp.clearBoard();

        LinkedList<Point> snake = new LinkedList<>();
        Point head = new Point(0, 0);
        snake.add(head);
        bp.setTile(head, TileType.SnakeHead);
        setField("snake", snake);

        Field rField = SnakeGame.class.getDeclaredField("random");
        rField.setAccessible(true);
        rField.set(instance, new java.util.Random() {
            @Override public int nextInt(int bound) { return bound - 1; }
        });

        getSpawnFruit().invoke(instance);

        boolean fruitFound = false;
        for (int x = 0; x < BoardPanel.COL_COUNT; x++) {
            for (int y = 0; y < BoardPanel.ROW_COUNT; y++) {
                if (bp.getTile(x, y) == TileType.Fruit) {
                    fruitFound = true;
                }
            }
        }
        assertTrue(fruitFound);
    }

    @Test
    void testSpawnFruit_FreeCellFoundAndPlaced_Path1_2_3_4_5_6_7_5_4_2_8() throws Exception {
        BoardPanel bp = getBoardPanel();
        bp.clearBoard();

        LinkedList<Point> snake = new LinkedList<>();
        Point head = new Point(5, 5);
        snake.add(head);
        bp.setTile(head, TileType.SnakeHead);
        setField("snake", snake);

        Field rField = SnakeGame.class.getDeclaredField("random");
        rField.setAccessible(true);
        rField.set(instance, new java.util.Random() {
            @Override public int nextInt(int bound) { return 0; }
        });

        getSpawnFruit().invoke(instance);

        boolean fruitFound = false;
        for (int x = 0; x < BoardPanel.COL_COUNT; x++) {
            for (int y = 0; y < BoardPanel.ROW_COUNT; y++) {
                if (bp.getTile(x, y) == TileType.Fruit) {
                    fruitFound = true;
                }
            }
        }
        assertTrue(fruitFound);
        assertEquals(100, (int) getField("nextFruitScore"));
    }
    /*Branch coverage for true false methods*/
    @Test
    void testResetGame_ResetsScoreAndFruitsEaten() throws Exception {
        setField("score", 999);
        setField("fruitsEaten", 5);

        Method resetGame = SnakeGame.class.getDeclaredMethod("resetGame");
        resetGame.setAccessible(true);
        resetGame.invoke(instance);

        assertEquals(0, (int) getField("score"));
        assertEquals(0, (int) getField("fruitsEaten"));
    }

    @Test
    void testResetGame_ResetsFlags() throws Exception {
        setField("isNewGame", true);
        setField("isGameOver", true);

        Method resetGame = SnakeGame.class.getDeclaredMethod("resetGame");
        resetGame.setAccessible(true);
        resetGame.invoke(instance);

        assertFalse((boolean) getField("isNewGame"));
        assertFalse((boolean) getField("isGameOver"));
    }

    @Test
    void testResetGame_SnakeContainsSingleHeadAtCenter() throws Exception {
        Method resetGame = SnakeGame.class.getDeclaredMethod("resetGame");
        resetGame.setAccessible(true);
        resetGame.invoke(instance);

        LinkedList<Point> snake = (LinkedList<Point>) getField("snake");
        Point expectedHead = new Point(BoardPanel.COL_COUNT / 2, BoardPanel.ROW_COUNT / 2);

        assertNotNull(snake);
        assertFalse(snake.isEmpty());
        assertEquals(expectedHead, snake.peekFirst());
    }

    @Test
    void testResetGame_BoardHeadTileSet() throws Exception {
        Method resetGame = SnakeGame.class.getDeclaredMethod("resetGame");
        resetGame.setAccessible(true);
        resetGame.invoke(instance);

        Field boardField = SnakeGame.class.getDeclaredField("board");
        boardField.setAccessible(true);
        BoardPanel bp = (BoardPanel) boardField.get(instance);

        int cx = BoardPanel.COL_COUNT / 2;
        int cy = BoardPanel.ROW_COUNT / 2;
        assertEquals(TileType.SnakeHead, bp.getTile(cx, cy));
    }

    @Test
    void testResetGame_DirectionsContainsNorth() throws Exception {
        Method resetGame = SnakeGame.class.getDeclaredMethod("resetGame");
        resetGame.setAccessible(true);
        resetGame.invoke(instance);

        LinkedList<Direction> dirs = (LinkedList<Direction>) getField("directions");

        assertNotNull(dirs);
        assertEquals(1, dirs.size());
        assertEquals(Direction.North, dirs.peekFirst());
    }

    @Test
    void testResetGame_FruitSpawnedOnBoard() throws Exception {
        Method resetGame = SnakeGame.class.getDeclaredMethod("resetGame");
        resetGame.setAccessible(true);
        resetGame.invoke(instance);

        Field boardField = SnakeGame.class.getDeclaredField("board");
        boardField.setAccessible(true);
        BoardPanel bp = (BoardPanel) boardField.get(instance);

        boolean fruitFound = false;
        for (int x = 0; x < BoardPanel.COL_COUNT; x++) {
            for (int y = 0; y < BoardPanel.ROW_COUNT; y++) {
                if (bp.getTile(x, y) == TileType.Fruit) {
                    fruitFound = true;
                }
            }
        }
        assertTrue(fruitFound);
    }

    @Test
    void testIsNewGame_ReturnsTrue() throws Exception {
        setField("isNewGame", true);
        assertTrue(instance.isNewGame());
    }

    @Test
    void testIsNewGame_ReturnsFalse() throws Exception {
        setField("isNewGame", false);
        assertFalse(instance.isNewGame());
    }

    @Test
    void testIsGameOver_ReturnsTrue() throws Exception {
        setField("isGameOver", true);
        assertTrue(instance.isGameOver());
    }

    @Test
    void testIsGameOver_ReturnsFalse() throws Exception {
        setField("isGameOver", false);
        assertFalse(instance.isGameOver());
    }

    @Test
    void testIsPaused_ReturnsTrue() throws Exception {
        setField("isPaused", true);
        assertTrue(instance.isPaused());
    }

    @Test
    void testIsPaused_ReturnsFalse() throws Exception {
        setField("isPaused", false);
        assertFalse(instance.isPaused());
    }

    @Test
    void testGetScore_ReturnsCorrectValue() throws Exception {
        setField("score", 250);
        assertEquals(250, instance.getScore());
    }

    @Test
    void testGetScore_ReturnsZero() throws Exception {
        setField("score", 0);
        assertEquals(0, instance.getScore());
    }

    @Test
    void testGetFruitsEaten_ReturnsCorrectValue() throws Exception {
        setField("fruitsEaten", 7);
        assertEquals(7, instance.getFruitsEaten());
    }

    @Test
    void testGetFruitsEaten_ReturnsZero() throws Exception {
        setField("fruitsEaten", 0);
        assertEquals(0, instance.getFruitsEaten());
    }

    @Test
    void testGetNextFruitScore_ReturnsCorrectValue() throws Exception {
        setField("nextFruitScore", 75);
        assertEquals(75, instance.getNextFruitScore());
    }

    @Test
    void testGetNextFruitScore_ReturnsZero() throws Exception {
        setField("nextFruitScore", 0);
        assertEquals(0, instance.getNextFruitScore());
    }

    @Test
    void testGetDirection_ReturnsNorth() throws Exception {
        LinkedList<Direction> dirs = (LinkedList<Direction>) getField("directions");
        dirs.clear();
        dirs.add(Direction.North);
        assertEquals(Direction.North, instance.getDirection());
    }

    @Test
    void testGetDirection_ReturnsSouth() throws Exception {
        LinkedList<Direction> dirs = (LinkedList<Direction>) getField("directions");
        dirs.clear();
        dirs.add(Direction.South);
        assertEquals(Direction.South, instance.getDirection());
    }

    @Test
    void testGetDirection_ReturnsWest() throws Exception {
        LinkedList<Direction> dirs = (LinkedList<Direction>) getField("directions");
        dirs.clear();
        dirs.add(Direction.West);
        assertEquals(Direction.West, instance.getDirection());
    }

    @Test
    void testGetDirection_ReturnsEast() throws Exception {
        LinkedList<Direction> dirs = (LinkedList<Direction>) getField("directions");
        dirs.clear();
        dirs.add(Direction.East);
        assertEquals(Direction.East, instance.getDirection());
    }

    @Test
    void testGetDirection_ReturnsNullWhenEmpty() throws Exception {
        LinkedList<Direction> dirs = (LinkedList<Direction>) getField("directions");
        dirs.clear();
        assertNull(instance.getDirection());
    }
}