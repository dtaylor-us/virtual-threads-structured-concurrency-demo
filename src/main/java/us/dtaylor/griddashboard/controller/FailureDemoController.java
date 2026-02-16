package us.dtaylor.griddashboard.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import us.dtaylor.griddashboard.service.CongestionService;
import us.dtaylor.griddashboard.service.LmpPricingService;
import us.dtaylor.griddashboard.service.OutageService;

import java.util.concurrent.StructuredTaskScope;

@RestController
@RequestMapping("/dashboard/failure-demo")
public class FailureDemoController {

    private final LmpPricingService lmpPricingService;
    private final OutageService outageService;
    private final CongestionService congestionService;

    public FailureDemoController(
            LmpPricingService lmpPricingService,
            OutageService outageService,
            CongestionService congestionService) {
        this.lmpPricingService = lmpPricingService;
        this.outageService = outageService;
        this.congestionService = congestionService;
    }

    // =====================================================
    // Structured: fails FAST (~300ms)
    // All sibling tasks cancelled automatically
    // =====================================================
    @GetMapping("/structured")
    public String getStructuredWithFailure() {
        long start = System.currentTimeMillis();

        try (var scope = StructuredTaskScope.<Object>open()) {

            // This task FAILS after 300ms
            var forecastsFuture = scope.fork(() -> {
                Thread.sleep(300);
                throw new RuntimeException(
                        "LOAD FORECAST SERVICE DOWN - database connection refused"
                );
            });

            // These are running (1.2s, 0.8s, 1.0s) but get CANCELLED
            var pricesFuture = scope.fork(lmpPricingService::getCurrentPrices);
            var outagesFuture = scope.fork(outageService::getCurrentOutages);
            var alertsFuture = scope.fork(congestionService::getCongestionAlerts);

            scope.join();

            return "This won't be reached";

        } catch (Exception e) {
            long elapsed = System.currentTimeMillis() - start;
            return """
                    ========================================
                    STRUCTURED CONCURRENCY FAILURE DEMO
                    ========================================
                    ERROR: %s
                    TIME:  %d ms
                    
                    KEY POINT: The forecast service failed at
                    300ms. Structured concurrency IMMEDIATELY
                    cancelled the other 3 services that would
                    have run for another ~1.2 seconds doing
                    completely wasted work.
                    ========================================
                    """.formatted(e.getCause().getMessage(), elapsed);
        }
    }

    // =====================================================
    // Sequential: wastes work BEFORE discovering failure
    // =====================================================
    @GetMapping("/sequential")
    public String getSequentialWithFailure() {
        long start = System.currentTimeMillis();

        try {
            // Completes fully — 1.2 seconds of WASTED work
            lmpPricingService.getCurrentPrices();

            // NOW we discover the failure (300ms into this call)
            Thread.sleep(300);
            throw new RuntimeException(
                    "LOAD FORECAST SERVICE DOWN - database connection refused"
            );

        } catch (RuntimeException e) {
            long elapsed = System.currentTimeMillis() - start;
            return """
                    ========================================
                    SEQUENTIAL FAILURE DEMO
                    ========================================
                    ERROR: %s
                    TIME:  %d ms
                    
                    KEY POINT: We wasted 1.2 seconds fully
                    completing the pricing service call before
                    even attempting the forecast service and
                    discovering it was down.
                    
                    The outage and congestion services never
                    even ran, but the damage (wasted time)
                    was already done.
                    ========================================
                    """.formatted(e.getMessage(), elapsed);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return "Interrupted";
        }
    }
}
