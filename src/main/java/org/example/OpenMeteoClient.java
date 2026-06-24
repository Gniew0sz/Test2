package org.example;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Client class responsible for communicating with the external Open-Meteo REST APIs.
 * It handles URL construction, executing synchronous HTTPS GET requests, and parsing
 * JSON responses using regular expressions ({@link Pattern} and {@link Matcher}).
 */
public class OpenMeteoClient {
    /**
     * The HTTP client instance used to send requests.
     */
    private final HttpClient httpClient;

    /**
     * Constructs a new {@code OpenMeteoClient} with a default standard {@link HttpClient} instance.
     */
    public OpenMeteoClient() {
        this.httpClient = HttpClient.newHttpClient();
    }

    /**
     * Builds a URL string for the Geocoding API to search for coordinates by a city name
     * Spaces and non-ASCII characters in the city name are automatically encoded using UTF-8
     *
     * @param cityName    the name of the city to search for, must not be {@code null} or blank
     * @param countryCode the two-letter country code used to restrict or filter results;
     * must contain exactly two letters
     * @return a fully formed HTTPS URL string for the Geocoding service
     * @throws IllegalArgumentException if the city name is {@code null} or blank, or if the country code
     * is {@code null} or does not consist of exactly two letters
     */
    public String buildGeocodingUrl(String cityName, String countryCode) {
        if (cityName == null || cityName.isBlank()) {
            throw new IllegalArgumentException("City name cannot be blank.");
        }
        String encodedCity = URLEncoder.encode(cityName, StandardCharsets.UTF_8);
        String url = "https://geocoding-api.open-meteo.com/v1/search?name=" + encodedCity + "&count=5&language=en&format=json";
        if (countryCode == null || !countryCode.matches("(?i)[A-Z]{2}")) {
            throw new IllegalArgumentException("Country code must be 2 letters long.");
        }
        url += "&country_code=" + countryCode.toUpperCase();
        return url;
    }

    /**
     * Builds a URL string for the Weather Forecast API based on geographical coordinates.
     * The URL requests current temperature (2m), relative humidity (2m), and wind speed (10m).
     *
     * @param latitude  the geographical latitude, must be within the inclusive interval {@code [-90.0, 90.0]}
     * @param longitude the geographical longitude, must be within the inclusive interval {@code [-180.0, 180.0]}
     * @return a fully formed HTTPS URL string for the Forecast service
     * @throws IllegalArgumentException if either coordinate falls outside its valid legal bounds
     */
    public String buildWeatherUrl(double latitude, double longitude) {
        if (latitude < -90.0 || latitude > 90.0 || longitude < -180.0 || longitude > 180.0) {
            throw new IllegalArgumentException("Invalid coordinate bounds.");
        }
        return "https://api.open-meteo.com/v1/forecast?latitude=" + latitude + "&longitude=" + longitude + "&current=temperature_2m,relative_humidity_2m,wind_speed_10m&timezone=auto";
    }

    /**
     * Performs a synchronous HTTPS GET request to the provided URL string and fetches the response body.
     *
     * @param url the full URL to send the HTTP GET request to
     * @return the plain text response body as a {@link String}
     * @throws Exception if an I/O error occurs, the operation is interrupted, or if the server
     * returns an HTTP status code other than {@code 200 OK}
     */
    public String fetchJson(String url) throws Exception {
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .GET()
                .build();
        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() != 200) {
            throw new RuntimeException("HTTP Request failed with status code: " + response.statusCode());
        }
        return response.body();
    }

    /**
     * Parses a geocoding JSON payload response text and extracts all contained valid location objects.
     * It uses regex pattern matching to loop over and pull out multiple matching objects, not just the first one.
     *
     * @param json the raw geocoding JSON payload string to parse
     * @return a {@link List} containing all successfully extracted {@link Location} objects;
     * returns an empty list if no results match or if the text is empty
     */
    public List<Location> parseLocations(String json) {
        List<Location> locations = new ArrayList<>();
        Pattern objectPattern = Pattern.compile("\\{[^{}]*\"name\"\\s*:[^{}]*\\}");
        Matcher objectMatcher = objectPattern.matcher(json);

        while (objectMatcher.find()) {
            String block = objectMatcher.group();
            String name = extractField(block, "name");
            String latStr = extractField(block, "latitude");
            String lonStr = extractField(block, "longitude");
            String country = extractField(block, "country_code");
            String tz = extractField(block, "timezone");

            if (name != null && latStr != null && lonStr != null && country != null && tz != null) {
                locations.add(new Location(
                        null,
                        name,
                        country,
                        Double.parseDouble(latStr),
                        Double.parseDouble(lonStr),
                        tz
                ));
            }
        }
        return locations;
    }

    /**
     * Parses a weather forecast JSON response payload text to map out a single current weather reading.
     * It isolates the {@code "current"} block data to look up observation time, temperature, relative humidity,
     * and wind speed fields
     *
     * @param locationId the normalized identifier string of the related location model
     * @param json       the raw forecast JSON string payload to parse
     * @return a populated {@link WeatherReading} instance representing the parsed data values
     * @throws IllegalArgumentException if the {@code "current"} data block is missing completely, or if
     * any required parameters or fields are missing or malformed
     */
    public WeatherReading parseCurrentWeather(String locationId, String json) {
        Pattern currentBlockPattern = Pattern.compile("\"current\"\\s*:\\s*\\{([^}]*)\\}");
        Matcher currentMatcher = currentBlockPattern.matcher(json);
        if (!currentMatcher.find()) {
            throw new IllegalArgumentException("Missing 'current' weather block data in JSON.");
        }
        String currentBlock = currentMatcher.group(1);

        String timeStr = extractField(currentBlock, "time");
        String tempStr = extractField(currentBlock, "temperature_2m");
        String humStr = extractField(currentBlock, "relative_humidity_2m");
        String windStr = extractField(currentBlock, "wind_speed_10m");

        if (timeStr == null || tempStr == null || humStr == null || windStr == null) {
            throw new IllegalArgumentException("Missing required parameter metrics within weather payload JSON.");
        }

        LocalDateTime time = LocalDateTime.parse(timeStr, DateTimeFormatter.ISO_LOCAL_DATE_TIME);
        return new WeatherReading(
                locationId,
                time,
                Double.parseDouble(tempStr),
                Integer.parseInt(humStr),
                Double.parseDouble(windStr)
        );
    }

    /**
     * Filters a list of resolved geolocations to select the first one that matches the requested
     * country code. If no country code is supplied, it defaults to returning the first element.
     *
     * @param locations   a {@link List} of available parsed {@link Location} results
     * @param countryCode the two-letter country code filter sequence, can be {@code null} or blank
     * @return an {@link Optional} containing the best matching location object element;
     * or an empty optional wrapper if the input list is {@code null}, empty, or contains
     * no entries matching the specified country code
     */
    public Optional<Location> selectBestMatch(List<Location> locations, String countryCode) {
        if (locations == null || locations.isEmpty()) {
            return Optional.empty();
        }
        if (countryCode == null || countryCode.isBlank()) {
            return Optional.of(locations.getFirst());
        }
        return locations.stream()
                .filter(l -> l.getCountryCode().equalsIgnoreCase(countryCode))
                .findFirst();
    }

    /**
     * Extracts the raw string value of a specific field from a single snippet block of JSON string data.
     * Uses regular expression matching capable of reading both unquoted primitive numbers or quoted text blocks.
     *
     * @param json      the small segment context block or string payload to inspect
     * @param fieldName the dictionary key identifier label name to isolate values for
     * @return the trimmed text values matching the key field token name, or {@code null} if no matches are found
     */
    private String extractField(String json, String fieldName) {
        Pattern pattern = Pattern.compile("\"" + fieldName + "\"\\s*:\\s*\"?([^,\"}]+)\"?");
        Matcher matcher = pattern.matcher(json);
        if (matcher.find()) {
            return matcher.group(1).trim();
        }
        return null;
    }
}