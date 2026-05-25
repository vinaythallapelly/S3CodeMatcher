package org.automation.scenario;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import java.io.FileWriter;
import java.util.*;

import static org.automation.scenario.ScenarioConfig.*;

public class ScenarioGenerator {

    public static void main(String[] args) throws Exception {

        List<Map<String, Object>> scenarios = new ArrayList<>();

        boolean[] bools = { false, true };

        for (boolean hasOrigin : bools)
            for (boolean hasDiscount : bools)
                for (int discountStock : STOCK_VALUES)
                    for (boolean custDisc : bools)
                        for (boolean staffDisc : bools)
                            for (int staffStock : STOCK_VALUES) {

                                if (!ScenarioRules.isValid(
                                        hasOrigin, hasDiscount, discountStock,
                                        custDisc, staffDisc, staffStock
                                )) continue;

                                // GST variants (4 per base scenario)
                                boolean[][] gstVariants = {
                                        {false, false},
                                        {true,  true},
                                        {true,  false},
                                        {false, true}
                                };

                                for (boolean[] gst : gstVariants) {

                                    Map<String, Object> scenario = new LinkedHashMap<>();

                                    String id = ScenarioIdBuilder.build(
                                            hasOrigin, hasDiscount, discountStock,
                                            custDisc, staffDisc, staffStock,
                                            gst[0], gst[1]
                                    );

                                    scenario.put("scenarioId", id);
                                    scenario.put("offer",
                                            ScenarioFactory.buildOffer(hasOrigin, gst[0], gst[1]));

                                    scenario.put("channels",
                                            ScenarioFactory.buildChannels(hasDiscount, discountStock, false));

                                    scenario.put("discounts",
                                            ScenarioFactory.buildDiscounts(custDisc, staffDisc, staffStock));

                                    scenario.put("upcomingPrices", Collections.emptyList());

                                    scenarios.add(scenario);
                                }
                            }

        writeJson(scenarios);
        System.out.println("✅ Total scenarios generated: " + scenarios.size());
    }

    private static void writeJson(List<Map<String, Object>> scenarios) throws Exception {
        Map<String, Object> root = new LinkedHashMap<>();
        root.put("scenarios", scenarios);

        Gson gson = new GsonBuilder().setPrettyPrinting().create();
        try (FileWriter fw = new FileWriter("src/main/resources/price-scenarios-auto.json")) {
            gson.toJson(root, fw);
        }
    }
}
