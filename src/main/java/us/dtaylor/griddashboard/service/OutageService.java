package us.dtaylor.griddashboard.service;

import org.springframework.stereotype.Service;
import us.dtaylor.griddashboard.model.GenerationOutage;

import java.util.List;

@Service
public class OutageService {

    public List<GenerationOutage> getCurrentOutages() {
        simulateLatency(800); // 0.8 seconds

        return List.of(
                new GenerationOutage(
                        "Prairie Wind Farm", "Wind", 200,
                        "2026-02-17T08:00:00Z", "PLANNED"
                ),
                new GenerationOutage(
                        "Riverside Coal Plant", "Coal", 550,
                        "2026-02-18T14:00:00Z", "FORCED"
                ),
                new GenerationOutage(
                        "Lakeside Nuclear Station Unit 2", "Nuclear", 1100,
                        "2026-02-20T00:00:00Z", "MAINTENANCE"
                )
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
