// STEP 2: Abstract parent class (abstraction, encapsulation, composition)
public abstract class Recipe {
    private final int id;                 // set once, never changed
    private final String name;
    private final String instructions;
    private final String[] ingredients;   // composition: exactly 3 descriptions
    private boolean favourite;

    protected Recipe(int id, String name, String[] ingredients,
                     String instructions, boolean favourite) {
        if (ingredients == null || ingredients.length != 3) {
            throw new IllegalArgumentException("A recipe needs exactly three ingredients");
        }
        this.id = id;
        this.name = name;
        this.ingredients = ingredients.clone();   // copy so outside code cannot change it
        this.instructions = instructions;
        this.favourite = favourite;
    }

    public int getId() { return id; }
    public String getName() { return name; }
    public String getInstructions() { return instructions; }
    public String[] getIngredients() { return ingredients.clone(); }
    public boolean isFavourite() { return favourite; }
    public void setFavourite(boolean favourite) { this.favourite = favourite; }

    // Each child class supplies its own label (polymorphism)
    public abstract String getTypeLabel();
}
