package ecoquest.service;

// CO2 savings per kg of material recycled instead of sent to landfill.
// Each material has a different multiplier based on how much energy
// is saved when it is recycled vs made from raw materials.
// Source: standard life-cycle assessment (LCA) values.
public class RecyclingCarbonService {

    // Enum = a fixed list of recyclable materials, each with its multiplier.
    public enum RecyclingType {
        PLASTIC("Plastic", 1.5),  // 1.5 kg CO2 saved per kg recycled
        PAPER("Paper",     0.9),
        GLASS("Glass",     0.3),
        METAL("Metal",     2.5);  // highest savings — smelting from ore is very energy-intensive

        private final String displayName;
        private final double multiplier;  // kg CO2 saved per kg of this material

        RecyclingType(String displayName, double multiplier) {
            this.displayName = displayName;
            this.multiplier  = multiplier;
        }

        public String getDisplayName() { return displayName; }
        public double getMultiplier()  { return multiplier; }
    }

    // Formula: saved = multiplier × weight (kg)
    public static double calculateRecyclingSavings(RecyclingType type, double weightKg) {
        if (weightKg <= 0) return 0.0;
        return type.getMultiplier() * weightKg;
    }
}
