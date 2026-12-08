package edu.se481;

import static org.junit.jupiter.api.Assertions.*;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Unit tests for the Gson-backed high-score file. These need no display,
 * so they run anywhere (including "mvn -Pheadless test").
 */
class HighScoreStoreTest {

	@TempDir
	Path dir;

	@Test
	void startsAtZeroWhenNoFileExists() {
		HighScoreStore store = new HighScoreStore(dir);
		assertEquals(0, store.getHighScore());
		assertEquals(0, store.getHighScoreFruits());
		assertFalse(Files.exists(store.getFile()));
	}

	@Test
	void savesNewHighScoreAsJson() throws Exception {
		HighScoreStore store = new HighScoreStore(dir);
		assertTrue(store.submit(420, 7));

		String json = Files.readString(store.getFile(), StandardCharsets.UTF_8);
		assertTrue(json.contains("\"highScore\": 420"), json);
		assertTrue(json.contains("\"fruitsEaten\": 7"), json);
	}

	@Test
	void highScoreSurvivesRestart() {
		new HighScoreStore(dir).submit(300, 4);

		HighScoreStore reloaded = new HighScoreStore(dir);
		assertEquals(300, reloaded.getHighScore());
		assertEquals(4, reloaded.getHighScoreFruits());
	}

	@Test
	void lowerOrEqualScoreDoesNotReplaceHighScore() {
		HighScoreStore store = new HighScoreStore(dir);
		store.submit(500, 6);

		assertFalse(store.submit(499, 9));
		assertFalse(store.submit(500, 9));
		assertEquals(500, new HighScoreStore(dir).getHighScore());
	}

	@Test
	void corruptFileFallsBackToZero() throws Exception {
		Files.writeString(dir.resolve(HighScoreStore.FILE_NAME), "{ not valid json");
		HighScoreStore store = new HighScoreStore(dir);
		assertEquals(0, store.getHighScore());
		assertTrue(store.submit(10, 1), "a corrupt file should be overwritten by the next high score");
	}

	@Test
	void createsMissingDataFolderOnSave() {
		Path nested = dir.resolve("a").resolve("b");
		HighScoreStore store = new HighScoreStore(nested);
		store.submit(50, 1);
		assertTrue(Files.exists(nested.resolve(HighScoreStore.FILE_NAME)));
	}
}
