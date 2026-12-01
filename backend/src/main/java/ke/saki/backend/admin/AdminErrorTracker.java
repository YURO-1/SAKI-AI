package ke.saki.backend.admin;

import java.time.Instant;
import java.util.ArrayDeque;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;

import org.springframework.stereotype.Component;

@Component
public class AdminErrorTracker {
    private static final int MAX_RECENT_ERRORS = 25;

    private final AtomicLong totalErrors = new AtomicLong();
    private final ArrayDeque<ApiErrorEvent> recentErrors = new ArrayDeque<>();
    private final Instant trackingSince = Instant.now();

    public void record(String method, String path, int status) {
        ApiErrorEvent event = new ApiErrorEvent(Instant.now(), method, path, status);
        totalErrors.incrementAndGet();
        synchronized (recentErrors) {
            if (recentErrors.size() == MAX_RECENT_ERRORS) {
                recentErrors.removeFirst();
            }
            recentErrors.addLast(event);
        }
    }

    public long totalErrors() {
        return totalErrors.get();
    }

    public List<ApiErrorEvent> recentErrors() {
        synchronized (recentErrors) {
            return List.copyOf(recentErrors);
        }
    }

    public Instant trackingSince() {
        return trackingSince;
    }

    public record ApiErrorEvent(Instant occurredAt, String method, String path, int status) {
    }
}
