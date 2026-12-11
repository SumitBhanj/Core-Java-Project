import java.io.IOException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;

// STEPS 3-5: Project actions (add, search, favourites, report).
public class RecipeService {
    private final ArrayList<Recipe> recipes;                 // both child types
    private final HashSet<String> recipeNames = new HashSet<>(); // normalized names
    private final FileManager fileManager;
    private int nextId;

    public RecipeService(FileManager fileManager) throws IOException {
        this.fileManager = fileManager;
        this.recipes = new ArrayList<>(fileManager.loadRecipes());
        int maxId = 0;
        for (Recipe r : recipes) {                    // rebuild set + next ID
            recipeNames.add(FileManager.normalize(r.getName()));
            maxId = Math.max(maxId, r.getId());
        }
        nextId = maxId + 1;
    }

    // ---------- Module 1: records ----------
    public Recipe addRecipe(boolean vegetarian, String name,
                            String[] ingredients, String instructions) throws IOException {
        String msg = FileManager.textError("Name", name);
        if (msg != null) throw new IllegalArgumentException(msg);
        if (ingredients == null || ingredients.length != 3) {
            throw new IllegalArgumentException("Exactly three ingredients are required");
        }
        for (int i = 0; i < 3; i++) {
            msg = FileManager.textError("Ingredient " + (i + 1), ingredients[i]);
            if (msg != null) throw new IllegalArgumentException(msg);
        }
        msg = FileManager.textError("Instructions", instructions);
        if (msg != null) throw new IllegalArgumentException(msg);

        String key = FileManager.normalize(name);
        if (recipeNames.contains(key)) {
            throw new IllegalArgumentException("Recipe name already exists");
        }

        Recipe recipe = vegetarian
                ? new VegetarianRecipe(nextId, name.trim(), ingredients, instructions.trim(), false)
                : new NonVegetarianRecipe(nextId, name.trim(), ingredients, instructions.trim(), false);

        recipes.add(recipe);
        try {
            fileManager.saveRecipes(recipes);
        } catch (IOException e) {
            recipes.remove(recipe);                   // cancel the change in memory
            throw e;
        }
        recipeNames.add(key);                         // only after a successful save
        nextId++;
        return recipe;
    }

    public List<Recipe> getAll() {
        return new ArrayList<>(recipes);
    }

    // ---------- Module 2: search and view ----------
    public Recipe findById(int id) {
        for (Recipe r : recipes) {
            if (r.getId() == id) return r;
        }
        return null;
    }

    public List<Recipe> search(String fragment) {
        String needle = fragment.trim().toLowerCase(Locale.ROOT);
        List<Recipe> found = new ArrayList<>();
        for (Recipe r : recipes) {
            boolean match = r.getName().toLowerCase(Locale.ROOT).contains(needle);
            String[] ing = r.getIngredients();
            for (int i = 0; i < ing.length && !match; i++) {
                match = ing[i].toLowerCase(Locale.ROOT).contains(needle);
            }
            if (match) found.add(r);                  // each recipe added only once
        }
        return found;
    }

    // ---------- Module 3: favourites ----------
    public void markFavourite(int id, boolean value) throws IOException {
        Recipe r = findById(id);
        if (r == null) throw new IllegalArgumentException("Recipe ID not found");
        boolean old = r.isFavourite();
        r.setFavourite(value);
        try {
            fileManager.saveRecipes(recipes);
        } catch (IOException e) {
            r.setFavourite(old);                      // cancel the change in memory
            throw e;
        }
    }

    public List<Recipe> getFavourites() {
        List<Recipe> favourites = new ArrayList<>();
        for (Recipe r : recipes) {
            if (r.isFavourite()) favourites.add(r);
        }
        return favourites;
    }

    // ---------- Module 4: report ----------
    public List<String> buildReport() {
        int veg = 0, nonVeg = 0, fav = 0;
        for (Recipe r : recipes) {
            if (r.getTypeLabel().equals("Vegetarian")) veg++; else nonVeg++;
            if (r.isFavourite()) fav++;
        }
        List<String> lines = new ArrayList<>();
        lines.add("Total recipes: " + recipes.size());
        lines.add("Vegetarian recipes: " + veg);
        lines.add("Nonvegetarian recipes: " + nonVeg);
        lines.add("Favourite recipes: " + fav);
        return lines;
    }

    public void showReport() {
        System.out.println("COLLECTION REPORT");
        for (String line : buildReport()) {
            System.out.println(line);
        }
    }

    public void saveReport() throws IOException {
        fileManager.saveReport(buildReport());
    }
}
