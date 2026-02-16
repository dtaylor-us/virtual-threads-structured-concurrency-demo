package us.dtaylor.griddashboard.service;

import org.springframework.stereotype.Service;
import us.dtaylor.griddashboard.model.LmpPrice;

import java.time.Instant;
import java.util.List;

@Service
public class LmpPricingService {

    public List<LmpPrice> getCurrentPrices() {
        simulateLatency(1200); // 1.2 seconds — simulates DB + calculation

        String now = Instant.now().toString();
        return List.of(
                new LmpPrice("Zone 1", 28.45, "$/MWh", now),
                new LmpPrice("Zone 2", 31.20, "$/MWh", now),
                new LmpPrice("Zone 3", 29.80, "$/MWh", now),
                new LmpPrice("Zone 4", 33.15, "$/MWh", now),
                new LmpPrice("Zone 5", 26.90, "$/MWh", now),
                new LmpPrice("Zone 6", 30.55, "$/MWh", now)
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
