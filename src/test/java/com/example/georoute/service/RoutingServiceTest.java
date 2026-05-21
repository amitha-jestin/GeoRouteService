package com.example.georoute.service;

import com.example.georoute.config.GeoRouteProperties;
import com.example.georoute.exception.AppException;
import com.example.georoute.exception.ErrorCode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class RoutingServiceTest {

    private static final String DATA_URL = "https://raw.githubusercontent.com/mledoze/countries/master/countries.json";

    private RestTemplate restTemplate;
    private RoutingService routingService;

    @BeforeEach
    void setUp() {
        restTemplate = mock(RestTemplate.class);
        GeoRouteProperties properties = new GeoRouteProperties();
        properties.setDataUrl(DATA_URL);
        routingService = new RoutingService(restTemplate, new ObjectMapper(), properties);
    }

    @Test
    void initWhenValidResponseLoadsCountryBorders() {
        countryData("""
                [
                  {"cca3":"CZE","borders":["AUT","POL"]},
                  {"cca3":"AUT","borders":["CZE","ITA"]},
                  {"cca3":"ITA","borders":["AUT"]},
                  {"cca3":"POL","borders":["CZE"]}
                ]
                """);

        routingService.init();

        assertEquals(List.of("CZE", "AUT", "ITA"), routingService.findRoute("cze", "ita"));
    }

    @Test
    void initWhenRemoteFetchFailsThrowsServiceUnavailable() {
        when(restTemplate.getForEntity(DATA_URL, String.class))
                .thenThrow(new RestClientException("timeout"));

        AppException exception = assertThrows(AppException.class, routingService::init);

        assertEquals(ErrorCode.DATA_LOAD_FAILED, exception.getErrorCode());
        assertEquals(HttpStatus.SERVICE_UNAVAILABLE, exception.getHttpStatus());
        assertEquals("Failed to fetch country data", exception.getMessage());
    }

    @Test
    void findRouteWhenMultiplePathsExistReturnsShortestRoute() {
        countryData("""
                [
                  {"cca3":"CZE","borders":["AUT","DEU"]},
                  {"cca3":"AUT","borders":["ITA"]},
                  {"cca3":"DEU","borders":["FRA"]},
                  {"cca3":"FRA","borders":["ITA"]},
                  {"cca3":"ITA","borders":[]}
                ]
                """);
        routingService.loadCountryBorders();

        assertEquals(List.of("CZE", "AUT", "ITA"), routingService.findRoute("cze", "ita"));
    }

    @Test
    void findRouteWhenOriginEqualsDestinationReturnsSingleCountry() {
        countryData("""
                [
                  {"cca3":"CZE","borders":["AUT"]},
                  {"cca3":"AUT","borders":["CZE","ITA"]},
                  {"cca3":"ITA","borders":["AUT"]}
                ]
                """);
        routingService.loadCountryBorders();

        assertEquals(List.of("CZE"), routingService.findRoute("cze", "cze"));
    }

    @Test
    void findRouteWhenNoRouteExistsThrowsBadRequest() {
        countryData("""
                [
                  {"cca3":"ISL","borders":[]},
                  {"cca3":"JPN","borders":[]}
                ]
                """);
        routingService.loadCountryBorders();

        AppException exception = assertThrows(AppException.class, () -> routingService.findRoute("isl", "jpn"));

        assertEquals(ErrorCode.NO_ROUTE_FOUND, exception.getErrorCode());
        assertEquals(HttpStatus.BAD_REQUEST, exception.getHttpStatus());
    }

    @Test
    void findRouteWhenCountryCodeUnknownThrowsBadRequest() {
        countryData("""
                [
                  {"cca3":"CZE","borders":["AUT"]},
                  {"cca3":"AUT","borders":["CZE"]}
                ]
                """);
        routingService.loadCountryBorders();

        AppException exception = assertThrows(AppException.class, () -> routingService.findRoute("xyz", "aut"));

        assertEquals(ErrorCode.UNKNOWN_COUNTRY, exception.getErrorCode());
        assertEquals(HttpStatus.BAD_REQUEST, exception.getHttpStatus());
    }

    @Test
    void findRouteNormalizesLowercaseAndMixedCaseCountryCodes() {
        countryData("""
                [
                  {"cca3":"CZE","borders":["AUT"]},
                  {"cca3":"AUT","borders":["CZE","ITA"]},
                  {"cca3":"ITA","borders":["AUT"]}
                ]
                """);
        routingService.loadCountryBorders();

        assertEquals(List.of("CZE", "AUT", "ITA"), routingService.findRoute("cZe", "iTa"));
    }

    @Test
    void loadCountryBordersWhenJsonInvalidThrowsServiceUnavailable() {
        countryData("not-json");

        AppException exception = assertThrows(AppException.class, routingService::loadCountryBorders);

        assertEquals(ErrorCode.DATA_LOAD_FAILED, exception.getErrorCode());
        assertEquals(HttpStatus.SERVICE_UNAVAILABLE, exception.getHttpStatus());
        assertEquals("Invalid country JSON", exception.getMessage());
    }

    private void countryData(String json) {
        when(restTemplate.getForEntity(DATA_URL, String.class))
                .thenReturn(ResponseEntity.ok(json));
    }
}
