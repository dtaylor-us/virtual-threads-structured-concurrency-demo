package us.dtaylor.griddashboard.model;

public record LoadForecast(
        String region,
        double currentLoadGW,
        double forecastPeakGW,
        String peakTime
) {}
