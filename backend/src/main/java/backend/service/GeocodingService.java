package backend.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpHeaders;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.net.http.HttpClient;
import java.time.Duration;
import java.util.Map;
import java.util.Optional;

@Slf4j
@Service
public class GeocodingService {

    private final RestClient client;

    public GeocodingService(@Value("${app.geocoder.base-url}") String baseUrl,
                            @Value("${app.geocoder.user-agent}") String userAgent,
                            @Value("${app.geocoder.connect-timeout-ms}") long connectMs,
                            @Value("${app.geocoder.read-timeout-ms}") long readMs) {
        HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofMillis(connectMs)).build();
        JdkClientHttpRequestFactory factory = new JdkClientHttpRequestFactory(http);
        factory.setReadTimeout(Duration.ofMillis(readMs));
        this.client = RestClient.builder()
                .baseUrl(baseUrl)
                .requestFactory(factory)
                .defaultHeader(HttpHeaders.USER_AGENT, userAgent)
                .build();
    }

    /** Returns the street address for a coordinate, or empty if the service is down, slow or has no answer. */
    public Optional<String> reverse(double lat, double lng) {
        try {
            Map<String, Object> body = client.get()
                    .uri(b -> b.path("/reverse")
                            .queryParam("format", "jsonv2")
                            .queryParam("lat", lat)
                            .queryParam("lon", lng)
                            .queryParam("zoom", 18)
                            .build())
                    .retrieve()
                    .body(new ParameterizedTypeReference<Map<String, Object>>() {});
            Object name = body == null ? null : body.get("display_name");
            if (name instanceof String s && !s.isBlank()) {
                return Optional.of(s.length() > 300 ? s.substring(0, 300) : s);
            }
            log.info("Geocoder returned no address for {}, {}", lat, lng);
        } catch (Exception e) {
            log.warn("Geocoding service unavailable ({}); saving the spot without an address", e.getMessage());
        }
        return Optional.empty();
    }
}