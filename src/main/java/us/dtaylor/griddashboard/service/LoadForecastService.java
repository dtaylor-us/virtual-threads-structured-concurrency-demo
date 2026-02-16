package us.dtaylor.griddashboard.service;

import org.springframework.stereotype.Service;
import us.dtaylor.griddashboard.model.LoadForecast;

import java.util.List;

@Service
public class LoadForecastService {

    public List<LoadForecast> getForecasts() {
        simulateLatency(1500); // 1.5 seconds — simulates ML model inference

        return List.of(
                new LoadForecast("North Region", 42.3, 58.7, "16:00 ET"),
                new LoadForecast("Central Region", 61.8, 79.2, "15:00 ET"),
                new LoadForecast("South Region", 55.1, 72.4, "16:30 ET")
        );
    }

    private void simulateLatency(long ms) {
        try {
            Thread.sleep(ms);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
