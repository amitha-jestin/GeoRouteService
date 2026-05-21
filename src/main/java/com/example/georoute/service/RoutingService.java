package com.example.georoute.service;

import com.example.georoute.config.GeoRouteProperties;
import com.example.georoute.exception.AppException;
import com.example.georoute.exception.ErrorCode;
import com.example.georoute.model.Country;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

import java.util.*;

@Service
public class RoutingService {

    private static final Logger log = LoggerFactory.getLogger(RoutingService.class);

    private final RestTemplate restTemplate;
    private final ObjectMapper objectMapper;
    private final GeoRouteProperties properties;
    private volatile Map<String, List<String>> countryBorders = Map.of();


    public RoutingService(RestTemplate restTemplate, ObjectMapper objectMapper, GeoRouteProperties properties) {
        this.restTemplate = restTemplate;
        this.objectMapper = objectMapper;
        this.properties = properties;
    }

    @PostConstruct
    public void init() {
        loadCountryBorders();
    }

    public void loadCountryBorders() {
        ResponseEntity<String> response;
        try {
            response = restTemplate.getForEntity(properties.getDataUrl(), String.class);
        } catch (RestClientException exception) {
            throw new AppException(
                    ErrorCode.DATA_LOAD_FAILED,
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "Failed to fetch country data"
            );
        }

        String json = response.getBody();

        if (json == null || json.isBlank()) {
            throw new AppException(
                    ErrorCode.DATA_LOAD_FAILED,
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "Country data response is empty"
            );
        }

        List<Country> countries = parseCountries(json);
        if (countries.isEmpty()) {
            log.error("Failed to fetch or parse country data at startup");
            throw new AppException(
                    ErrorCode.DATA_LOAD_FAILED,
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "Country data response is empty"
            );
        }

        Map<String, List<String>> loadedCountryBorders = new HashMap<>();
        for (Country country : countries) {
            if (country.cca3() != null && !country.cca3().isBlank()) {
                List<String> borders = country.borders() == null ? Collections.emptyList() : country.borders();
                loadedCountryBorders.put(country.cca3().toUpperCase(), borders);
            }
        }

        countryBorders = Map.copyOf(loadedCountryBorders);
        log.info("Loaded {} countries into in-memory border map", countryBorders.size());
    }

    public List<String> findRoute(String origin, String destination) {
        String normalizedOrigin = origin.toUpperCase();
        String normalizedDestination = destination.toUpperCase();

        log.info("Route request received: origin={}, destination={}", normalizedOrigin, normalizedDestination);

        validateCountryCode(normalizedOrigin);
        validateCountryCode(normalizedDestination);

        if (Objects.equals(normalizedOrigin, normalizedDestination)) {
            log.info("Route found: {}", normalizedOrigin);
            return List.of(normalizedOrigin);
        }

        Queue<String> queue = new ArrayDeque<>();
        Set<String> visited = new HashSet<>();
        Map<String, String> previousCountry = new HashMap<>();

        queue.offer(normalizedOrigin);
        visited.add(normalizedOrigin);

        while (!queue.isEmpty()) {
            String currentCountry = queue.poll();

            List<String> neighbors = countryBorders.getOrDefault(currentCountry, Collections.emptyList());
            for (String neighbor : neighbors) {
                if (visited.contains(neighbor)) {
                    continue;
                }

                previousCountry.put(neighbor, currentCountry);

                if (neighbor.equals(normalizedDestination)) {
                    List<String> route = buildRoute(previousCountry, normalizedOrigin, normalizedDestination);
                    log.info("Route found: {}", route);
                    return route;
                }

                visited.add(neighbor);
                queue.offer(neighbor);
            }
        }

        log.warn("No land route found between {} and {}", normalizedOrigin, normalizedDestination);
        throw new AppException(
                ErrorCode.NO_ROUTE_FOUND,
                HttpStatus.BAD_REQUEST,
                "No land route found between " + origin + " and " + destination
        );
    }

    private void validateCountryCode(String countryCode) {
        if (!countryBorders.containsKey(countryCode)) {
            throw new AppException(
                    ErrorCode.UNKNOWN_COUNTRY,
                    HttpStatus.BAD_REQUEST,
                    "Unknown country code: " + countryCode
            );
        }
    }

    private List<String> buildRoute(Map<String, String> previousCountry, String origin, String destination) {
        LinkedList<String> route = new LinkedList<>();
        String currentCountry = destination;

        while (currentCountry != null) {
            route.addFirst(currentCountry);
            currentCountry = previousCountry.get(currentCountry);
        }

        if (!route.isEmpty() && route.getFirst().equals(origin)) {
            return route;
        }

        throw new AppException(
                ErrorCode.NO_ROUTE_FOUND,
                HttpStatus.BAD_REQUEST,
                "No land route found between " + origin + " and " + destination
        );
    }

    private List<Country> parseCountries(String json) {
        try {
            return objectMapper.readValue(json, new TypeReference<>() {});
        } catch (JsonProcessingException e) {
            throw new AppException(
                    ErrorCode.DATA_LOAD_FAILED,
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "Invalid country JSON"
            );
        }
    }
}
