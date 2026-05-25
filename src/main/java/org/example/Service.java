package org.example;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

public class Service {

    public static String getOffers() {
        try {
            // URL parameters
            String startDate = URLEncoder.encode("10-07-2025 14:41:43", StandardCharsets.UTF_8);
            String endDate = URLEncoder.encode("10-07-2025 15:11:43", StandardCharsets.UTF_8);

            // API endpoint
            String apiUrl = "https://api-sap-uat.ishopchangi.com/cagcommercewebservices/v2/cag/trex/getOffers"
                    + "?startDate=" + startDate
                    + "&endDate=" + endDate
                    + "&page=0"
                    + "&pageSize=1000";

            // Create URL and connection
            URL url = new URL(apiUrl);
            HttpURLConnection conn = (HttpURLConnection) url.openConnection();

            // Set method and headers
            conn.setRequestMethod("GET");
            conn.setRequestProperty("Accept", "*/*");
            conn.setRequestProperty("Content-Type", "application/json");
            conn.setRequestProperty("Authorization", "Bearer ikKl7JHaHWjbaipVXokZaDjIM1Q"); // Replace with your token

            // Read response
            int responseCode = conn.getResponseCode();
            if (responseCode != HttpURLConnection.HTTP_OK) {
                throw new RuntimeException("Failed : HTTP error code : " + responseCode);
            }

            BufferedReader br = new BufferedReader(new InputStreamReader((conn.getInputStream())));
            StringBuilder output = new StringBuilder();
            String line;
            while ((line = br.readLine()) != null) {
                output.append(line);
            }

            conn.disconnect();
            return output.toString();

        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }
}
