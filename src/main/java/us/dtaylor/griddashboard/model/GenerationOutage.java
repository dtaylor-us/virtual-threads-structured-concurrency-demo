package us.dtaylor.griddashboard.model;

public record GenerationOutage(
        String plantName,
        String fuelType,
        int capacityMW,
        String expectedReturn,
        String status
) {}
