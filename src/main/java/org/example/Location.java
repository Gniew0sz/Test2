package org.example;

public class Location implements Identifiable<String> {
    private String id;
    private String cityName;
    private String countryCode;
    private double latitude;
    private double longitude;
    private String timeZone;

    public Location(String ID, String cityName, String countryCode, double latitude, double longitude, String timeZone) {
        if(cityName == null || cityName.trim().isEmpty()) {
            throw new IllegalArgumentException("City name cannot be null or empty.");
        }
        if(countryCode == null || !countryCode.matches("(?i)[A-Z]{2}")) {
            throw new IllegalArgumentException("Country Code must be 2 letters");
        }
        if(latitude < -90 || latitude > 90) {
            throw new IllegalArgumentException("Latitude must be between -90 and 90");
        }
        if(longitude < -180 || longitude > 180) {
            throw new IllegalArgumentException("Longitude must be between -180 and 180");
        }


        this.id = cityName.toUpperCase()+"-"+countryCode.toUpperCase();
        this.cityName = cityName;
        this.countryCode = countryCode.toUpperCase();
        this.latitude = latitude;
        this.longitude = longitude;
        this.timeZone = timeZone;

    }
    public String getId() {
        return id;
    }
    public double getLatitude() {
        return latitude;
    }
    public double getLongitude() {
        return longitude;
    }
    public String getTimeZone() {
        return timeZone;
    }
    public String getCityName() {
        return cityName;
    }
    public String getCountryCode() {
        return countryCode;
    }

}
