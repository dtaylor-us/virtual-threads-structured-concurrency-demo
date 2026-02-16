package us.dtaylor.griddashboard.model;

import java.util.List;

public record DashboardResponse(
        List<LmpPrice> prices,
        List<LoadForecast> forecasts,
        List<GenerationOutage> outages,
        List<CongestionAlert> congestionAlerts,
        long responseTimeMs,
        String strategy
) {}
