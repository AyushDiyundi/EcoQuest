package ecoquest.service;

// CO2 emission factors for food choices.
// Beef is the "baseline" (what the average person eats). When the player
// chooses something lower, we credit them the difference as CO2 saved.
// Values are in kg CO2 per typical 250g meal (standard LCA research data).
// Local constants are used here instead of an API because food factors are
// globally stable and don't need live internet data.
public class FoodCarbonService {

    public static final double BEEF_MEAL    = 1.50;  // kg CO2 — baseline (worst)
    public static final double CHICKEN_MEAL = 0.40;
    public static final double FISH_MEAL    = 0.30;
    public static final double VEGGIE_MEAL  = 0.15;  // kg CO2 — best option

    // Enum = a fixed list of named constants. Each entry stores its display name
    // and its CO2 value so the two always stay together.
    public enum FoodType {
        BEEF("Beef", BEEF_MEAL),
        CHICKEN("Chicken", CHICKEN_MEAL),
        FISH("Fish", FISH_MEAL),
        VEGGIE("Vegetarian", VEGGIE_MEAL);

        private final String displayName;
        private final double co2PerMeal;

        FoodType(String displayName, double co2PerMeal) {
            this.displayName = displayName;
            this.co2PerMeal  = co2PerMeal;
        }

        public String getDisplayName() { return displayName; }
        public double getCo2PerMeal()  { return co2PerMeal; }
    }

    // Formula: saved = (beef - chosen meal) * number of meals
    // Returns 0 if the result would be negative (e.g. if someone logs "Beef").
    public static double calculateFoodSavingsWithBeefBaseline(FoodType foodType, int mealsCount) {
        if (mealsCount <= 0) return 0.0;
        double saved = (BEEF_MEAL - foodType.getCo2PerMeal()) * mealsCount;
        return saved < 0 ? 0.0 : saved;
    }
}
