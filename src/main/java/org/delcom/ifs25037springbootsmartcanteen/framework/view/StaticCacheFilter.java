package org.delcom.ifs25037springbootsmartcanteen.framework.view;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpServletResponseWrapper;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/** Cache jangka panjang untuk aset statis yang URL-nya berubah setiap build. */
@Component
public class StaticCacheFilter extends OncePerRequestFilter {
    private static final String CACHE_CONTROL = "Cache-Control";

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String query = request.getQueryString();
        boolean versioned = request.getRequestURI().contains("/VAADIN/build/")
                || (query != null && (query.startsWith("v=") || query.startsWith("v-c=")));
        boolean asset = request.getRequestURI().endsWith(".js") || request.getRequestURI().endsWith(".css");
        if (!versioned || !asset) {
            chain.doFilter(request, response);
            return;
        }
        response.setHeader(CACHE_CONTROL, "public, max-age=31536000, immutable");
        chain.doFilter(request, new HttpServletResponseWrapper(response) {
            // Cegah server file statis menimpa header cache di atas
            @Override
            public void setHeader(String name, String value) {
                if (!CACHE_CONTROL.equalsIgnoreCase(name)) {
                    super.setHeader(name, value);
                }
            }

            @Override
            public void addHeader(String name, String value) {
                if (!CACHE_CONTROL.equalsIgnoreCase(name)) {
                    super.addHeader(name, value);
                }
            }
        });
    }
}
