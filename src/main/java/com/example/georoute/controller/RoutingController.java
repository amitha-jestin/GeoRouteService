package com.example.georoute.controller;

import com.example.georoute.model.RouteResponse;
import com.example.georoute.service.RoutingService;
import jakarta.validation.constraints.NotBlank;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Validated
@RequestMapping("/routing")
public class RoutingController {

    private final RoutingService routingService;

    public RoutingController(RoutingService routingService) {
        this.routingService = routingService;
    }

    @GetMapping("/{origin}/{destination}")
    public RouteResponse getRoute(@PathVariable @NotBlank String origin, @PathVariable @NotBlank String destination) {
        return new RouteResponse(routingService.findRoute(origin, destination));
    }
}
