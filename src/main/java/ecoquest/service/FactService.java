package ecoquest.service;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/**
 * FactService - Provides random eco-friendly facts
 * Used for the "Did You Know?" feature
 */
public class FactService {

    private static final List<String> FACTS = Collections.unmodifiableList(Arrays.asList(
        "🚲 Biking 10 km instead of driving saves ~1.9 kg of CO₂.",
        "🥗 Choosing a vegetarian meal over beef saves ~1.35 kg of CO₂.",
        "♻️ Recycling 1 kg of plastic saves ~1.5 kg of CO₂.",
        "🌳 One tree absorbs about 21 kg of CO₂ per year.",
        "🚌 Taking the bus instead of driving saves ~1.4 kg of CO₂ per 10 km.",
        "🍗 Choosing chicken over beef for one meal saves ~1.1 kg of CO₂.",
        "📦 Recycling 1 kg of paper saves ~0.9 kg of CO₂.",
        "🚶 Walking instead of driving saves 0.19 kg of CO₂ per km.",
        "♻️ Recycling 1 kg of metal saves ~2.5 kg of CO₂.",
        "🔋 An electric vehicle emits ~75% less CO₂ per km than a petrol car."
    ));

    private final Random random = new Random();

    /**
     * Refreshes the current fact with a new random one
     */
    public String refreshFact() {
        return FACTS.get(random.nextInt(FACTS.size()));
    }
}



