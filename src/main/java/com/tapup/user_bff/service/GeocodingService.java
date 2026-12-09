package com.tapup.user_bff.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.util.UriComponentsBuilder;

import java.util.List;
import java.util.Map;

@Service
@Slf4j
public class GeocodingService {

    private final RestTemplate restTemplate;

    @Value("${google.maps.api.key}")
    private String apiKey;

    @Value("${google.maps.geocoding.url}")
    private String geocodingUrl;

    public GeocodingService(RestTemplate restTemplate) {
        this.restTemplate = restTemplate;
    }

    /**
     * Fetches latitude and longitude for a given address using Google Maps Geocoding API
     * @param address The address to geocode
     * @return GeocodingResult containing lat/lng and status information
     */
    public GeocodingResult getCoordinates(String address) {
        try {
            String url = UriComponentsBuilder.fromHttpUrl(geocodingUrl)
                    .queryParam("address", address)
                    .queryParam("key", apiKey)
                    .build()
                    .toUriString();

            log.debug("Calling Google Geocoding API for address: {}", address);

            ResponseEntity<Map> responseEntity;
            try {
                responseEntity = restTemplate.exchange(url, HttpMethod.GET, null, Map.class);
            } catch (HttpClientErrorException | HttpServerErrorException e) {
                String reason = "HTTP error: " + e.getStatusCode() + " - " + e.getStatusText();
                log.warn("Geocoding API HTTP error for address '{}': {}", address, reason);
                return GeocodingResult.failure(reason);
            }

            @SuppressWarnings("unchecked")
            Map<String, Object> response = responseEntity.getBody();

            if (response == null) {
                String reason = "API returned null response";
                log.warn("Geocoding API returned null response for address: {}", address);
                return GeocodingResult.failure(reason);
            }

            String status = (String) response.get("status");
            if (!"OK".equals(status)) {
                String reason = getFailureReasonFromStatus(status);
                log.warn("Geocoding API returned status {} for address: {} - Reason: {}", status, address, reason);
                return GeocodingResult.failure(reason);
            }

            @SuppressWarnings("unchecked")
            List<Map<String, Object>> results = (List<Map<String, Object>>) response.get("results");
            if (results == null || results.isEmpty()) {
                String reason = "No results found for the given address";
                log.warn("Geocoding API returned no results for address: {}", address);
                return GeocodingResult.failure(reason);
            }

            @SuppressWarnings("unchecked")
            Map<String, Object> geometry = (Map<String, Object>) results.get(0).get("geometry");
            @SuppressWarnings("unchecked")
            Map<String, Object> location = (Map<String, Object>) geometry.get("location");

            Double lat = ((Number) location.get("lat")).doubleValue();
            Double lng = ((Number) location.get("lng")).doubleValue();

            log.info("Geocoding successful for address: {} -> lat: {}, lng: {}", address, lat, lng);
            return GeocodingResult.success(String.valueOf(lat), String.valueOf(lng));

        } catch (Exception e) {
            String reason = "Exception: " + e.getMessage();
            log.warn("Error geocoding address '{}': {}", address, e.getMessage());
            return GeocodingResult.failure(reason);
        }
    }

    /**
     * Maps Google Geocoding API status codes to human-readable failure reasons
     */
    private String getFailureReasonFromStatus(String status) {
        if (status == null) {
            return "Unknown status";
        }
        switch (status) {
            case "ZERO_RESULTS":
                return "Address not found - no matching location exists";
            case "OVER_DAILY_LIMIT":
                return "API daily quota exceeded or billing issue";
            case "OVER_QUERY_LIMIT":
                return "Too many requests - rate limit exceeded";
            case "REQUEST_DENIED":
                return "API request denied - check API key permissions";
            case "INVALID_REQUEST":
                return "Invalid request - address may be malformed or missing";
            case "UNKNOWN_ERROR":
                return "Server error - temporary issue, retry later";
            default:
                return "Unexpected status: " + status;
        }
    }

    /**
     * Result class to hold geocoding coordinates and status
     */
    public static class GeocodingResult {
        private final String latitude;
        private final String longitude;
        private final boolean success;
        private final String failureReason;

        private GeocodingResult(String latitude, String longitude, boolean success, String failureReason) {
            this.latitude = latitude;
            this.longitude = longitude;
            this.success = success;
            this.failureReason = failureReason;
        }

        public static GeocodingResult success(String latitude, String longitude) {
            return new GeocodingResult(latitude, longitude, true, null);
        }

        public static GeocodingResult failure(String reason) {
            return new GeocodingResult(null, null, false, reason);
        }

        public String getLatitude() {
            return latitude;
        }

        public String getLongitude() {
            return longitude;
        }

        public boolean isSuccess() {
            return success;
        }

        public String getFailureReason() {
            return failureReason;
        }
    }
}