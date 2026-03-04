package ecoquest.service;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

/**
 * CarbonInterfaceService — REST API integration with CarbonInterface.
 *
 * API: https://www.carboninterface.com/api/v1/estimates
 * Auth: Bearer token in Authorization header
 * Method: POST with JSON body
 * Response: JSON containing carbon_kg (actual CO2 for the vehicle trip)
 *
 * This service is used for TRANSPORT only (vehicle emissions vary by model/fuel).
 * Food and Recycling use local constants (ClimateApiService hybrid approach).
 *
 * Demonstrates:
 *  - HTTP POST with JSON body
 *  - Authorization header (Bearer token)
 *  - JSON request building with Gson
 *  - JSON response parsing with Gson
 *  - Async execution via JavaFX Task (see WorldController)
 */
public class CarbonInterfaceService {

    // ── CONFIGURATION ─────────────────────────────────────────────────────────
    // Get your free API key at https://www.carboninterface.com/users/sign_up
    // Free plan: 200 requests/month, no credit card needed.
    // Paste your key here:
    private static final String API_KEY = "yEr0FAVbrvldFiMK1rh1Aw";

    private static final String API_URL              = "https://www.carboninterface.com/api/v1/estimates";
    private static final String DEFAULT_VEHICLE_MODEL_ID = "7268a9b7-17e8-4c8d-acca-57059252afe9";

    private static final HttpClient HTTP_CLIENT = HttpClient.newBuilder()
        .connectTimeout(Duration.ofSeconds(8))
        .build();

    /**
     * Calls the CarbonInterface REST API to get real CO2 emissions for a car trip.
     *
     * Request body (JSON):
     * {
     *   "type": "vehicle",
     *   "distance_unit": "km",
     *   "distance_value": 10.0,
     *   "vehicle_model_id": "7268a9b7-..."
     * }
     *
     * Response body (JSON, trimmed):
     * {
     *   "data": {
     *     "attributes": {
     *       "carbon_kg": 2.14,
     *       "distance_value": 10.0
     *     }
     *   }
     * }
     *
     * @param distanceKm kilometres driven
     * @return CO2 emitted in kg, or -1 if the API call failed
     */
    public static double getCarEmissionsKg(double distanceKm) {
        try {
            // Build JSON request body using Gson
            JsonObject body = new JsonObject();
            body.addProperty("type", "vehicle");
            body.addProperty("distance_unit", "km");
            body.addProperty("distance_value", distanceKm);
            body.addProperty("vehicle_model_id", DEFAULT_VEHICLE_MODEL_ID);

            HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(API_URL))
                .POST(HttpRequest.BodyPublishers.ofString(body.toString()))
                .header("Authorization", "Bearer " + API_KEY)
                .header("Content-Type", "application/json")
                .header("Accept", "application/json")
                .timeout(Duration.ofSeconds(10))
                .build();

            HttpResponse<String> response =
                HTTP_CLIENT.send(request, HttpResponse.BodyHandlers.ofString());

            if (response.statusCode() != 201) {
                // Print full details so you can diagnose the problem:
                // 401 = API key invalid or expired → get a new key at carboninterface.com
                // 422 = vehicle_model_id not found → update DEFAULT_VEHICLE_MODEL_ID
                // 429 = rate limit hit (200/month on free plan)
                System.err.println("CarbonInterface API failed!");
                System.err.println("  HTTP Status : " + response.statusCode());
                System.err.println("  Response    : " + response.body());
                System.err.println("  Fix: If 401, get a new API key at https://www.carboninterface.com");
                return -1;
            }

            // Parse JSON response with Gson
            JsonObject root       = JsonParser.parseString(response.body()).getAsJsonObject();
            JsonObject data       = root.getAsJsonObject("data");
            JsonObject attributes = data.getAsJsonObject("attributes");
            return attributes.get("carbon_kg").getAsDouble();

        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return -1;
        } catch (Exception e) {
            System.err.println("CarbonInterface error: " + e.getMessage());
            return -1;
        }
    }

    /**
     * CO2 saved by choosing an eco transport mode instead of driving a car.
     *
     * Formula: saved = carEmissions(km) - ecoModeEmissions(km)
     *
     * Eco mode emission factors (kg CO2 per km):
     *   Bike / Walk : 0.0  (zero emissions)
     *   Bus         : 0.05 (shared, diesel)
     *   EV          : 0.05 (EU grid average)
     *
     * @param mode     "Bike", "Walk", "Bus", "EV" — anything else returns 0
     * @param km       distance in kilometres
     * @param carKg    actual car CO2 from API (use getCarEmissionsKg)
     * @return CO2 saved in kg (never negative)
     */
    public static double calcSavingsVsCar(String mode, double km, double carKg) {
        // How much CO2 does the chosen eco mode emit per km?
        double ecoEmission;
        String lowerMode = mode.toLowerCase();
        if (lowerMode.equals("bike") || lowerMode.equals("walk")) {
            ecoEmission = 0.0;           // zero emissions — human powered
        } else if (lowerMode.equals("bus") || lowerMode.equals("ev")) {
            ecoEmission = km * 0.05;     // much less than a car (shared or electric)
        } else {
            ecoEmission = carKg;         // unknown mode — assume same as car (0 savings)
        }
        // Savings = what the car would emit minus what you actually emitted
        return Math.max(0, carKg - ecoEmission);
    }
}




