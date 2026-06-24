package org.example;



import java.util.*;
import java.util.stream.Collectors;


public class WeatherAnalysisService {

    public Map<String, List<WeatherReading>> groupByLocation(List<WeatherReading> readings) {
        if (readings == null) return Collections.emptyMap();
        return readings.stream().collect(Collectors.groupingBy(WeatherReading::getId));
    }

    public double calculateAverageTemperature(List<WeatherReading> readings) {
        if (readings == null || readings.isEmpty()) {
            throw new IllegalArgumentException("Cannot calculate average temperature of an empty or null collection.");
        }
        return readings.stream()
                .mapToDouble(WeatherReading::getTemperature)
                .average()
                .orElse(0.0);
    }

    public Map<String, Double> calculateAverageTemperatureByLocation(List<WeatherReading> readings) {
        if (readings == null || readings.isEmpty()) return Collections.emptyMap();
        return readings.stream().collect(Collectors.groupingBy(
                WeatherReading::getId,
                Collectors.averagingDouble(WeatherReading::getTemperature)
        ));
    }

    public Optional<WeatherReading> findWarmestReading(List<WeatherReading> readings) {
        if (readings == null || readings.isEmpty()) return Optional.empty();
        return readings.stream().max(Comparator.comparingDouble(WeatherReading::getTemperature));
    }

    public Optional<WeatherReading> findColdestReading(List<WeatherReading> readings) {
        if (readings == null || readings.isEmpty()) return Optional.empty();
        return readings.stream().min(Comparator.comparingDouble(WeatherReading::getTemperature));
    }

    public List<WeatherReading> filterByTemperatureRange(List<WeatherReading> readings, double minimum, double maximum) {
        if (minimum > maximum) {
            throw new IllegalArgumentException("Minimum temperature cannot be strictly greater than maximum range values.");
        }
        if (readings == null) return Collections.emptyList();
        return readings.stream()
                .filter(r -> r.getTemperature() >= minimum && r.getTemperature() <= maximum)
                .collect(Collectors.toList());
    }

    public List<WeatherReading> filterByMinimumWindSpeed(List<WeatherReading> readings, double minimumWindSpeed) {
        if (readings == null) return Collections.emptyList();

        return readings.stream()
                .filter(r -> r.getWindSpeed() > minimumWindSpeed)
                .collect(Collectors.toList());
    }

    public List<WeatherReading> sortByTemperatureDescending(List<WeatherReading> readings) {
        if (readings == null) return Collections.emptyList();
        return readings.stream()
                .sorted(Comparator.comparingDouble(WeatherReading::getTemperature).reversed())
                .collect(Collectors.toList());
    }

    public Optional<String> findWarmestLocation(List<WeatherReading> readings) {
        Map<String, Double> averages = calculateAverageTemperatureByLocation(readings);
        return averages.entrySet().stream()
                .max(Map.Entry.comparingByValue())
                .map(Map.Entry::getKey);
    }
}