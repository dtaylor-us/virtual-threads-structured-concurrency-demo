package us.dtaylor.griddashboard.model;

public record LmpPrice(
        String zone,
        double price,
        String unit,
        String timestamp
) {}
