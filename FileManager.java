import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

// STEP 5: All file reading and writing lives here.
public class FileManager {
    private static final Path DATA_DIR = Paths.get("data");
    private static final Path RECIPES_FILE = DATA_DIR.resolve("recipes.txt");
    private static final Path REPORT_FILE = DATA_DIR.resolve("report.txt");

    // ---------- shared rules ----------
    public static String normalize(String name) {
        return name.trim().toLowerCase(Locale.ROOT);
    }

    /** Returns an error message, or null when the text field is acceptable. */
    public static String textError(String label, String value) {
        if (value == null || value.trim().isEmpty()) {
            return label + " is required";
        }
        if (value.contains("|") || value.contains("\n") || value.contains("\r")) {
            return label + " cannot contain | or line breaks";
        }
        return null;
    }

    // ---------- loading ----------
    public List<Recipe> loadRecipes() throws IOException {
        Files.createDirectories(DATA_DIR);
        List<Recipe> loaded = new ArrayList<>();      // temporary list
        if (!Files.exists(RECIPES_FILE)) {
            return loaded;                            // first run: empty list
        }
        Set<Integer> ids = new HashSet<>();
        Set<String> names = new HashSet<>();

        try (BufferedReader reader =
                     Files.newBufferedReader(RECIPES_FILE, StandardCharsets.UTF_8)) {
            String line;
            int lineNo = 0;
            while ((line = reader.readLine()) != null) {
                lineNo++;
                loaded.add(parseLine(line, lineNo, ids, names));
            }
        }
        return loaded;   // returned only if every record was valid
    }

    private Recipe parseLine(String line, int lineNo, Set<Integer> ids, Set<String> names)
            throws IOException {
        String[] f = line.split("\\|", -1);   // -1 keeps an empty last field
        if (f.length != 8) {
            throw error(lineNo, "expected 8 fields but found " + f.length);
        }

        int id;
        try {
            id = Integer.parseInt(f[0].trim());
        } catch (NumberFormatException e) {
            throw error(lineNo, "ID is not a number");
        }
        if (id <= 0) throw error(lineNo, "ID must be positive");
        if (!ids.add(id)) throw error(lineNo, "duplicate ID " + id);

        String type = f[1];
        if (!type.equals("VEG") && !type.equals("NONVEG")) {
            throw error(lineNo, "type must be VEG or NONVEG");
        }

        String msg = textError("Name", f[2]);
        if (msg != null) throw error(lineNo, msg);
        for (int i = 0; i < 3; i++) {
            msg = textError("Ingredient " + (i + 1), f[3 + i]);
            if (msg != null) throw error(lineNo, msg);
        }
        msg = textError("Instructions", f[6]);
        if (msg != null) throw error(lineNo, msg);

        if (!f[7].equals("true") && !f[7].equals("false")) {
            throw error(lineNo, "favourite must be exactly true or false");
        }
        boolean favourite = Boolean.parseBoolean(f[7]);

        if (!names.add(normalize(f[2]))) {
            throw error(lineNo, "duplicate recipe name '" + f[2] + "'");
        }

        String[] ingredients = {f[3], f[4], f[5]};
        if (type.equals("VEG")) {
            return new VegetarianRecipe(id, f[2], ingredients, f[6], favourite);
        }
        return new NonVegetarianRecipe(id, f[2], ingredients, f[6], favourite);
    }

    private IOException error(int lineNo, String message) {
        return new IOException(RECIPES_FILE.getFileName() + " line " + lineNo + ": " + message);
    }

    // ---------- saving ----------
    public void saveRecipes(List<Recipe> recipes) throws IOException {
        List<String> lines = new ArrayList<>();
        for (Recipe r : recipes) {
            String[] ing = r.getIngredients();
            String type = (r instanceof VegetarianRecipe) ? "VEG" : "NONVEG";
            lines.add(r.getId() + "|" + type + "|" + r.getName() + "|"
                    + ing[0] + "|" + ing[1] + "|" + ing[2] + "|"
                    + r.getInstructions() + "|" + r.isFavourite());
        }
        writeSafely(RECIPES_FILE, lines);
    }

    public void saveReport(List<String> lines) throws IOException {
        writeSafely(REPORT_FILE, lines);
    }

    // write to a temp file first, then replace the original
    private void writeSafely(Path target, List<String> lines) throws IOException {
        Files.createDirectories(DATA_DIR);
        Path temp = DATA_DIR.resolve(target.getFileName() + ".tmp");
        try {
            try (BufferedWriter writer =
                         Files.newBufferedWriter(temp, StandardCharsets.UTF_8)) {
                for (String line : lines) {
                    writer.write(line);
                    writer.newLine();
                }
            }
            Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            try { Files.deleteIfExists(temp); } catch (IOException ignored) { }
            throw e;
        }
    }
}
