package us.dtaylor.griddashboard.service;

import org.springframework.stereotype.Service;
import us.dtaylor.griddashboard.model.CongestionAlert;

import java.util.List;

@Service
public class CongestionService {

    public List<CongestionAlert> getCongestionAlerts() {
        simulateLatency(1000); // 1 second

        return List.of(
                new CongestionAlert(
                        "Interface-MN-WI", "Minnesota", "Wisconsin",
                        12.50, "MODERATE"
                ),
                new CongestionAlert(
                        "Interface-IL-IN", "Illinois", "Indiana",
                        28.75, "HIGH"
                ),
                new CongestionAlert(
                        "Interface-AR-LA", "Arkansas", "Louisiana",
                        5.20, "LOW"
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
