package org.example;


import java.util.ArrayList;
import java.util.List;
import java.util.Optional;


public class WeatherApplication {
    public static void main(String[] args) {
        System.out.println("=== City Weather Monitoring System ===");

        Repository<String, Location> locationRepo = new Repository<>();
        List<WeatherReading> readingsList = new ArrayList<>();
        OpenMeteoClient client = new OpenMeteoClient();
        WeatherAnalysisService service = new WeatherAnalysisService();

        String[][] targetCities = {
                {"Wroclaw", "PL"},
                {"Warsaw", "PL"},
                {"Berlin", "DE"}

        };

        for (String[] target : targetCities) {
            String name = target[0];
            String country = target[1];
            try {
                System.out.println("\nFetching data for: " + name + " (" + country + ")...");
                String geoUrl = client.buildGeocodingUrl(name, country);
                String geoJson = client.fetchJson(geoUrl);
                List<Location> parsedLocations = client.parseLocations(geoJson);
                Optional<Location> bestLocationOpt = client.selectBestMatch(parsedLocations, country);

                if (bestLocationOpt.isPresent()) {
                    Location loc = bestLocationOpt.get();
                    locationRepo.add(loc);
                    System.out.println("Saved Location: " + loc.getCityName() + " [" + loc.getId() + "] (" + loc.getLatitude() + ", " + loc.getLongitude() + ")");

                    String weatherUrl = client.buildWeatherUrl(loc.getLatitude(), loc.getLongitude());
                    String weatherJson = client.fetchJson(weatherUrl);
                    WeatherReading reading = client.parseCurrentWeather(loc.getId(), weatherJson);
                    readingsList.add(reading);

                    System.out.println("Successfully read current weather data values.");
                } else {
                    System.out.println("Could not resolve specific geolocation matching for " + name);
                }
            } catch (Exception e) {
                System.err.println("Error processing network parameters for " + name + ": " + e.getMessage());
            }
        }

        System.out.println("\n--- PRINTING WEATHER REPORT ---");
        for (WeatherReading r : readingsList) {
            Optional<Location> locOpt = locationRepo.findById(r.getId());
            String cityName = "";
            if(locOpt.isPresent()) {
                cityName = locOpt.get().getCityName();
            }
            System.out.println("Location: " + cityName+" | Temp: "+r.getTemperature()+"°C | Humidity: "+r.getHumidity()+"% | Wind: "+r.getWindSpeed()+" km/h");
        }

        System.out.println("\n--- ANALYTICAL METRICS INSIGHTS ---");
        service.findWarmestLocation(readingsList).ifPresent(locId ->
                System.out.println("Warmest Average City Location: " + locId)
        );
        service.findColdestReading(readingsList).ifPresent(r ->
                System.out.println("Absolute Coldest Recorded reading value: " + r.getTemperature() + "°C at " + r.getId())
        );

        System.out.println("Average Temperatures Matrix Map by Area: " + service.calculateAverageTemperatureByLocation(readingsList));

        double windThreshold = 5;
        System.out.println("Windy Areas (> " + windThreshold + " km/h): " +
                service.filterByMinimumWindSpeed(readingsList, windThreshold).stream().map(WeatherReading::getId).toList());
    }
}