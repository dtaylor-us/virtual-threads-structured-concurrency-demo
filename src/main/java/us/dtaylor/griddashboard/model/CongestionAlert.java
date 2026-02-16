package us.dtaylor.griddashboard.model;

public record CongestionAlert(
        String constraint,
        String fromZone,
        String toZone,
        double shadowPrice,
        String severity
) {}
