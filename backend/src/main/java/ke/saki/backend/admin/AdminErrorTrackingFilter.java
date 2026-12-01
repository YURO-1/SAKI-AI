package ke.saki.backend.admin;

import java.io.IOException;
import java.util.regex.Pattern;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

@Component
public class AdminErrorTrackingFilter extends OncePerRequestFilter {
    private static final Pattern UUID_PATH_SEGMENT =
            Pattern.compile("/[0-9a-fA-F-]{36}(?=/|$)");

    private final AdminErrorTracker errorTracker;

    public AdminErrorTrackingFilter(AdminErrorTracker errorTracker) {
        this.errorTracker = errorTracker;
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain) throws ServletException, IOException {
        try {
            filterChain.doFilter(request, response);
        } finally {
            if (response.getStatus() >= 400) {
                String path = UUID_PATH_SEGMENT.matcher(request.getRequestURI()).replaceAll("/:id");
                errorTracker.record(request.getMethod(), path, response.getStatus());
            }
        }
    }
}
