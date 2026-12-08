package edu.se481;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;

/**
 * Saves the best score between runs as a small JSON file, using the
 * external Gson library (managed by Maven) to read and write it.
 *
 * <p>The file lives in the folder named by the {@code SNAKE_DATA_DIR}
 * environment variable, or {@code ~/.snake-remake} when it is not set.
 * In Docker, {@code SNAKE_DATA_DIR=/data} lets a volume keep the high
 * score after the container is removed.</p>
 */
public class HighScoreStore {

	/** File name used inside the data folder. */
	public static final String FILE_NAME = "highscore.json";

	/** Shape of the JSON file: {"highScore": 420, "fruitsEaten": 7}. */
	static final class Record {
		int highScore;
		int fruitsEaten;
	}

	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

	private final Path file;
	private Record record;

	/** Uses the default location (SNAKE_DATA_DIR or ~/.snake-remake). */
	public HighScoreStore() {
		this(defaultDirectory());
	}

	/** Uses the given folder; it is created on the first save. */
	public HighScoreStore(Path directory) {
		this.file = directory.resolve(FILE_NAME);
		this.record = load();
	}

	static Path defaultDirectory() {
		String env = System.getenv("SNAKE_DATA_DIR");
		if (env != null && !env.isBlank()) {
			return Paths.get(env);
		}
		return Paths.get(System.getProperty("user.home"), ".snake-remake");
	}

	private Record load() {
		if (!Files.exists(file)) {
			return new Record();
		}
		try (Reader in = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
			Record r = GSON.fromJson(in, Record.class);
			return r == null ? new Record() : r;
		} catch (IOException | JsonParseException e) {
			// A missing or corrupt file should never stop the game from starting.
			System.err.println("Could not read high score file " + file + ": " + e.getMessage());
			return new Record();
		}
	}

	/** The best score saved so far (0 if none). */
	public int getHighScore() {
		return record.highScore;
	}

	/** Fruits eaten in the game that set the high score. */
	public int getHighScoreFruits() {
		return record.fruitsEaten;
	}

	/**
	 * Records a finished game. Saves it only if it beats the current high score.
	 *
	 * @return true if this game set a new high score
	 */
	public boolean submit(int score, int fruitsEaten) {
		if (score <= record.highScore) {
			return false;
		}
		record.highScore = score;
		record.fruitsEaten = fruitsEaten;
		save();
		return true;
	}

	private void save() {
		try {
			Files.createDirectories(file.getParent());
			try (Writer out = Files.newBufferedWriter(file, StandardCharsets.UTF_8)) {
				GSON.toJson(record, out);
			}
		} catch (IOException e) {
			System.err.println("Could not save high score to " + file + ": " + e.getMessage());
		}
	}

	/** Location of the JSON file (useful for logging and tests). */
	public Path getFile() {
		return file;
	}
}
