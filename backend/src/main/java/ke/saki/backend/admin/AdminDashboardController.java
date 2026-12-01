package ke.saki.backend.admin;

import java.time.Instant;
import java.util.List;

import ke.saki.backend.user.UserAccountRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import tools.jackson.databind.JsonNode;

@RestController
@RequestMapping("/api/admin/overview")
public class AdminDashboardController {
    private final UserAccountRepository users;
    private final AdminErrorTracker errorTracker;
    private final RestClient mlClient;
    private final String researchApiKey;

    public AdminDashboardController(
            UserAccountRepository users,
            AdminErrorTracker errorTracker,
            RestClient.Builder restClientBuilder,
            @Value("${saki.ml-service.base-url}") String mlServiceUrl,
            @Value("${saki.research.tavily.api-key:}") String researchApiKey) {
        this.users = users;
        this.errorTracker = errorTracker;
        this.mlClient = restClientBuilder.baseUrl(mlServiceUrl).build();
        this.researchApiKey = researchApiKey;
    }

    @GetMapping
    public AdminOverview overview() {
        return new AdminOverview(
                users.count(),
                isMlServiceHealthy(),
                !researchApiKey.isBlank(),
                errorTracker.totalErrors(),
                errorTracker.recentErrors(),
                errorTracker.trackingSince());
    }

    private boolean isMlServiceHealthy() {
        try {
            JsonNode health = mlClient.get()
                    .uri("/health")
                    .retrieve()
                    .body(JsonNode.class);
            return health != null
                    && "ok".equals(health.path("status").asString(""))
                    && health.path("model_loaded").asBoolean(false);
        } catch (RestClientException exception) {
            return false;
        }
    }

    public record AdminOverview(
            long registeredUsers,
            boolean mlServiceHealthy,
            boolean onlineResearchConfigured,
            long totalApiErrors,
            List<AdminErrorTracker.ApiErrorEvent> recentApiErrors,
            Instant errorTrackingSince) {
    }
}
