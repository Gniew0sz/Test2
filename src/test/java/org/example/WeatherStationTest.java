package org.example;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class WeatherStationTest {

    private OpenMeteoClient client;
    private WeatherAnalysisService analysisService;


    private static final String GEO_JSON_MOCK = """
    {
      "results": [
        {"name": "Wroclaw", "latitude": 51.1079, "longitude": 17.0385, "country_code": "PL", "timezone": "Europe/Warsaw"},
        {"name": "Berlin", "latitude": 52.5200, "longitude": 13.4050, "country_code": "GE", "timezone": "Europe/Berlin"}
      ]
    }
    """;


    private static final String WEATHER_JSON_MOCK = """
    {
      "current": {
        "time": "2026-06-24T12:00",
        "temperature_2m": 25.5,
        "relative_humidity_2m": 60,
        "wind_speed_10m": 12.5
      }
    }
    """;

    @BeforeEach
    void setUp() {
        client = new OpenMeteoClient();
        analysisService = new WeatherAnalysisService();
    }


    @Test
    void testBuildGeocodingUrlAndWeatherUrl() {

        String geoUrl = client.buildGeocodingUrl("New York", "US");
        assertTrue(geoUrl.contains("name=New+York") || geoUrl.contains("name=New%20York"));
        assertTrue(geoUrl.contains("country_code=US"));


        String weatherUrl = client.buildWeatherUrl(51.10, 17.03);
        assertTrue(weatherUrl.contains("latitude=51.1"));
        assertTrue(weatherUrl.contains("longitude=17.03"));
    }


    @Test
    void testParseLocationsAndWeatherWithRegex() {

        List<Location> locations = client.parseLocations(GEO_JSON_MOCK);
        assertEquals(2, locations.size());
        assertEquals("Wroclaw", locations.get(0).getCityName());
        assertEquals("PL", locations.get(0).getCountryCode());


        WeatherReading reading = client.parseCurrentWeather("WROCLAW-PL", WEATHER_JSON_MOCK);
        assertNotNull(reading);
        assertEquals(25.5, reading.getTemperature(), 0.001);
        assertEquals(60, reading.getHumidity());
        assertEquals(12.5, reading.getWindSpeed(), 0.001);
    }

    @Test
    void testCalculateAverageTemperature() {
        WeatherReading r1 = new WeatherReading("WRO-PL", LocalDateTime.now(), 20.0, 50, 10.0);
        WeatherReading r2 = new WeatherReading("BER-DE", LocalDateTime.now(), 10.0, 40, 15.0);
        WeatherReading r3 = new WeatherReading("PAR-FR", LocalDateTime.now(), 30.0, 60, 5.0);

        List<WeatherReading> readings = List.of(r1, r2, r3);

        double averageTemp = analysisService.calculateAverageTemperature(readings);
        assertEquals(20.0, averageTemp);
    }


    @Test
    void testFindWarmestLocation() {
        WeatherReading r1 = new WeatherReading("WRO-PL", LocalDateTime.now(), 22.0, 50, 10.0);
        WeatherReading r2 = new WeatherReading("WRO-PL", LocalDateTime.now(), 24.0, 52, 12.0);
        WeatherReading r3 = new WeatherReading("PAR-FR", LocalDateTime.now(), 28.0, 40, 5.0);

        List<WeatherReading> readings = List.of(r1, r2, r3);

        Optional<String> warmestLocation = analysisService.findWarmestLocation(readings);

        assertTrue(warmestLocation.isPresent());
        assertEquals("PAR-FR", warmestLocation.get());
    }


    @Test
    void testFilterByTemperatureRangeInvalidBounds() {
        WeatherReading r1 = new WeatherReading("WRO-PL", LocalDateTime.now(), 20.0, 50, 10.0);
        List<WeatherReading> readings = List.of(r1);


        assertThrows(IllegalArgumentException.class, () -> {
            analysisService.filterByTemperatureRange(readings, 30.0, 10.0);
        });
    }


    @Test
    void testParseCurrentWeatherMissingFieldsThrowsException() {

        String brokenWeatherJson = """
        {
          "current": {
            "time": "2026-06-24T12:00"
          }
        }
        """;

        assertThrows(IllegalArgumentException.class, () -> {
            client.parseCurrentWeather("WROCLAW-PL", brokenWeatherJson);
        });
    }
}