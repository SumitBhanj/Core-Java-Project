import java.io.IOException;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Scanner;

// STEP 1: Console menus. One Scanner, nextLine() only.
public class Main {
    private static final Scanner scanner = new Scanner(System.in);

    public static void main(String[] args) {
        RecipeService service;
        try {
            service = new RecipeService(new FileManager());
        } catch (IOException e) {
            System.out.println("Cannot start: " + e.getMessage());
            System.out.println("Please correct the file in the data folder and run again.");
            return;
        }

        try {
            boolean running = true;
            while (running) {
                showMenu();
                String choice = scanner.nextLine().trim();
                switch (choice) {
                    case "1": addRecipe(service); break;
                    case "2": viewAll(service); break;
                    case "3": searchRecipes(service); break;
                    case "4": viewDetails(service); break;
                    case "5": toggleFavourite(service); break;
                    case "6": viewFavourites(service); break;
                    case "7": report(service); break;
                    case "0": running = false; System.out.println("Goodbye!"); break;
                    default: System.out.println("Invalid choice. Enter a number from 0 to 7.");
                }
            }
        } catch (NoSuchElementException e) {
            System.out.println("\nInput ended. Goodbye!");
        }
    }

    static void showMenu() {
        System.out.println();
        System.out.println("RECIPE BOOK MENU");
        System.out.println("1. Add recipe");
        System.out.println("2. View all recipes");
        System.out.println("3. Search by name or ingredient");
        System.out.println("4. View recipe details");
        System.out.println("5. Mark or unmark favourite");
        System.out.println("6. View favourites");
        System.out.println("7. View and save collection report");
        System.out.println("0. Exit");
        System.out.print("Choose: ");
    }

    // ---------- input helpers ----------
    private static String readRequired(String prompt) {
        while (true) {
            System.out.print(prompt);
            String value = scanner.nextLine().trim();
            String msg = FileManager.textError("This value", value);
            if (msg == null) return value;
            System.out.println(msg.replace("This value", "Input"));
        }
    }

    private static boolean readType() {
        while (true) {
            System.out.println("RECIPE TYPES");
            System.out.println("1. Vegetarian");
            System.out.println("2. Nonvegetarian");
            System.out.print("Choose type: ");
            String c = scanner.nextLine().trim();
            if (c.equals("1")) return true;
            if (c.equals("2")) return false;
            System.out.println("Invalid choice. Enter 1 or 2.");
        }
    }

    /** Returns an existing recipe ID, or 0 if the cook goes back. */
    private static int readRecipeId(RecipeService service) {
        while (true) {
            System.out.print("Enter recipe ID (0 to go back): ");
            String text = scanner.nextLine().trim();
            int id;
            try {
                id = Integer.parseInt(text);
            } catch (NumberFormatException e) {
                System.out.println("Please enter a number.");
                continue;
            }
            if (id == 0) return 0;
            if (service.findById(id) != null) return id;
            System.out.println("Recipe ID " + id + " not found.");
        }
    }

    private static void printRow(Recipe r) {
        System.out.println(r.getId() + " | " + r.getName() + " | " + r.getTypeLabel());
    }

    // ---------- menu actions ----------
    private static void addRecipe(RecipeService service) {
        boolean vegetarian = readType();
        String name = readRequired("Recipe name: ");
        String[] ingredients = new String[3];
        for (int i = 0; i < 3; i++) {
            ingredients[i] = readRequired("Ingredient " + (i + 1) + ": ");
        }
        String instructions = readRequired("Instructions: ");
        try {
            Recipe r = service.addRecipe(vegetarian, name, ingredients, instructions);
            System.out.println("Recipe " + r.getId() + " saved. Favourite: " + r.isFavourite());
        } catch (IllegalArgumentException e) {
            System.out.println(e.getMessage());
        } catch (IOException e) {
            System.out.println("Could not save: " + e.getMessage());
        }
    }

    private static void viewAll(RecipeService service) {
        List<Recipe> all = service.getAll();
        if (all.isEmpty()) {
            System.out.println("No records found");
            return;
        }
        for (Recipe r : all) printRow(r);
    }

    private static void searchRecipes(RecipeService service) {
        String fragment = readRequired("Search name or ingredient: ");
        List<Recipe> found = service.search(fragment);
        if (found.isEmpty()) {
            System.out.println("No records found");
            return;
        }
        for (Recipe r : found) printRow(r);
    }

    private static void viewDetails(RecipeService service) {
        if (service.getAll().isEmpty()) {
            System.out.println("No records found");
            return;
        }
        int id = readRecipeId(service);
        if (id == 0) return;
        Recipe r = service.findById(id);
        System.out.println("Name: " + r.getName());
        System.out.println("Type: " + r.getTypeLabel());   // polymorphism
        System.out.println("Ingredients:");
        String[] ing = r.getIngredients();
        for (int i = 0; i < ing.length; i++) {
            System.out.println((i + 1) + ". " + ing[i]);
        }
        System.out.println("Instructions: " + r.getInstructions());
        System.out.println("Favourite: " + r.isFavourite());
    }

    private static void toggleFavourite(RecipeService service) {
        if (service.getAll().isEmpty()) {
            System.out.println("No records found");
            return;
        }
        int id = readRecipeId(service);
        if (id == 0) return;
        boolean newValue = !service.findById(id).isFavourite();
        try {
            service.markFavourite(id, newValue);
            System.out.println(newValue
                    ? "Recipe " + id + " marked as favourite."
                    : "Recipe " + id + " removed from favourites.");
        } catch (IOException e) {
            System.out.println("Could not save: " + e.getMessage());
        }
    }

    private static void viewFavourites(RecipeService service) {
        List<Recipe> favourites = service.getFavourites();
        if (favourites.isEmpty()) {
            System.out.println("No favourite recipes");
            return;
        }
        System.out.println("Favourite recipes:");
        for (Recipe r : favourites) printRow(r);
    }

    private static void report(RecipeService service) {
        service.showReport();
        while (true) {
            System.out.print("Save report? (y/n): ");
            String answer = scanner.nextLine().trim().toLowerCase();
            if (answer.equals("n")) return;
            if (answer.equals("y")) {
                try {
                    service.saveReport();
                    System.out.println("Report saved to data/report.txt");
                } catch (IOException e) {
                    System.out.println("Could not save report: " + e.getMessage());
                }
                return;
            }
            System.out.println("Please enter y or n.");
        }
    }
}
