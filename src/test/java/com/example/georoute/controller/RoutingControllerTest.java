package com.example.georoute.controller;

import com.example.georoute.exception.AppException;
import com.example.georoute.exception.ErrorCode;
import com.example.georoute.exception.GlobalExceptionHandler;
import com.example.georoute.service.RoutingService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.List;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class RoutingControllerTest {

    @Mock
    private RoutingService routingService;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders
                .standaloneSetup(new RoutingController(routingService))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    void getRouteWhenRouteExistsReturns200AndRoute() throws Exception {
        when(routingService.findRoute("cze", "ita")).thenReturn(List.of("CZE", "AUT", "ITA"));

        mockMvc.perform(get("/routing/cze/ita"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.route[0]").value("CZE"))
                .andExpect(jsonPath("$.route[1]").value("AUT"))
                .andExpect(jsonPath("$.route[2]").value("ITA"));
    }

    @Test
    void getRouteWhenNoLandRouteReturns400() throws Exception {
        when(routingService.findRoute("isl", "jpn"))
                .thenThrow(new AppException(
                        ErrorCode.NO_ROUTE_FOUND,
                        HttpStatus.BAD_REQUEST,
                        "No land route found between ISL and JPN"
                ));

        mockMvc.perform(get("/routing/isl/jpn"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode").value("NO_ROUTE_FOUND"))
                .andExpect(jsonPath("$.message").value("No land route found between ISL and JPN"));
    }

    @Test
    void getRouteWhenUnknownCountryCodeReturns400() throws Exception {
        when(routingService.findRoute(anyString(), anyString()))
                .thenThrow(new AppException(
                        ErrorCode.UNKNOWN_COUNTRY,
                        HttpStatus.BAD_REQUEST,
                        "Unknown country code: XYZ"
                ));

        mockMvc.perform(get("/routing/xyz/ita"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorCode").value("UNKNOWN_COUNTRY"))
                .andExpect(jsonPath("$.message").value("Unknown country code: XYZ"));
    }
}
