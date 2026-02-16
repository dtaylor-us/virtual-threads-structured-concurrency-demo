package us.dtaylor.griddashboard.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import us.dtaylor.griddashboard.model.CongestionAlert;
import us.dtaylor.griddashboard.model.DashboardResponse;
import us.dtaylor.griddashboard.model.GenerationOutage;
import us.dtaylor.griddashboard.model.LmpPrice;
import us.dtaylor.griddashboard.model.LoadForecast;
import us.dtaylor.griddashboard.service.CongestionService;
import us.dtaylor.griddashboard.service.LmpPricingService;
import us.dtaylor.griddashboard.service.LoadForecastService;
import us.dtaylor.griddashboard.service.OutageService;

import java.util.List;
import java.util.concurrent.StructuredTaskScope;

@RestController
@RequestMapping("/dashboard")
public class DashboardController {

    private final LmpPricingService lmpPricingService;
    private final LoadForecastService loadForecastService;
    private final OutageService outageService;
    private final CongestionService congestionService;

    public DashboardController(
            LmpPricingService lmpPricingService,
            LoadForecastService loadForecastService,
            OutageService outageService,
            CongestionService congestionService) {
        this.lmpPricingService = lmpPricingService;
        this.loadForecastService = loadForecastService;
        this.outageService = outageService;
        this.congestionService = congestionService;
    }

    // =====================================================
    // APPROACH 1: Sequential (Old School)
    // Total time = SUM of all service times
    // Expected: ~4.5 seconds (1.2 + 1.5 + 0.8 + 1.0)
    // =====================================================
    @GetMapping("/sequential")
    public DashboardResponse getSequential() {
        long start = System.currentTimeMillis();

        List<LmpPrice> prices = lmpPricingService.getCurrentPrices();
        List<LoadForecast> forecasts = loadForecastService.getForecasts();
        List<GenerationOutage> outages = outageService.getCurrentOutages();
        List<CongestionAlert> alerts = congestionService.getCongestionAlerts();

        long elapsed = System.currentTimeMillis() - start;

        return new DashboardResponse(
                prices, forecasts, outages, alerts,
                elapsed, "SEQUENTIAL"
        );
    }

    // =====================================================
    // APPROACH 2: Virtual Threads (manual)
    // Total time = MAX of all service times
    // Expected: ~1.5 seconds
    // =====================================================
    @GetMapping("/virtual-threads")
    public DashboardResponse getVirtualThreads() throws InterruptedException {
        long start = System.currentTimeMillis();

        var pricesHolder = new ResultHolder<List<LmpPrice>>();
        var forecastsHolder = new ResultHolder<List<LoadForecast>>();
        var outagesHolder = new ResultHolder<List<GenerationOutage>>();
        var alertsHolder = new ResultHolder<List<CongestionAlert>>();

        Thread t1 = Thread.ofVirtual().name("lmp-pricing")
                .start(() -> pricesHolder.value = lmpPricingService.getCurrentPrices());

        Thread t2 = Thread.ofVirtual().name("load-forecast")
                .start(() -> forecastsHolder.value = loadForecastService.getForecasts());

        Thread t3 = Thread.ofVirtual().name("outages")
                .start(() -> outagesHolder.value = outageService.getCurrentOutages());

        Thread t4 = Thread.ofVirtual().name("congestion")
                .start(() -> alertsHolder.value = congestionService.getCongestionAlerts());

        t1.join();
        t2.join();
        t3.join();
        t4.join();

        long elapsed = System.currentTimeMillis() - start;

        return new DashboardResponse(
                pricesHolder.value, forecastsHolder.value,
                outagesHolder.value, alertsHolder.value,
                elapsed, "VIRTUAL_THREADS"
        );
    }

    // =====================================================
    // APPROACH 3: Structured Concurrency (JDK 25 Preview)
    // Total time = MAX of all service times
    // Expected: ~1.5 seconds
    // PLUS: automatic cancellation on failure, clean scoping
    // =====================================================
    @GetMapping("/structured")
    public DashboardResponse getStructured() throws Exception {
        long start = System.currentTimeMillis();

        // JDK 25 preview: open() == "awaitAllSuccessfulOrThrow" policy by default
        try (var scope = StructuredTaskScope.<Object>open()) { // <Object> lets subtasks return different types

            var pricesTask = scope.fork(lmpPricingService::getCurrentPrices);
            var forecastsTask = scope.fork(loadForecastService::getForecasts);
            var outagesTask = scope.fork(outageService::getCurrentOutages);
            var alertsTask = scope.fork(congestionService::getCongestionAlerts);

            // Wait for all to succeed, or fail-fast on the first failure (cancels others)
            scope.join(); // may throw StructuredTaskScope.FailedException (cause = subtask failure) :contentReference[oaicite:1]{index=1}

            var prices = pricesTask.get();
            var forecasts = forecastsTask.get();
            var outages = outagesTask.get();
            var alerts = alertsTask.get();

            long elapsed = System.currentTimeMillis() - start;

            return new DashboardResponse(
                    prices, forecasts, outages, alerts,
                    elapsed, "STRUCTURED_CONCURRENCY"
            );
        } catch (StructuredTaskScope.FailedException e) {
            // Optional: unwrap the real cause if you prefer propagating that
            throw (e.getCause() instanceof Exception ex) ? ex : e;
        }
    }

    private static class ResultHolder<T> {
        volatile T value;
    }
}

