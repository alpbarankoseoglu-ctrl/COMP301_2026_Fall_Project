package edu.ev.common;

import java.util.function.Supplier;
import org.springframework.web.client.*;
import org.springframework.http.HttpStatus;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.server.ResponseStatusException;

public final class Remote {
    private Remote() {}
    public static RestClient client(String origin, String secret) {
        var factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(1500);
        factory.setReadTimeout(2500);
        return RestClient.builder().baseUrl(origin).requestFactory(factory)
            .defaultHeader("X-Service-Key", secret).build();
    }

    // Only for safe reads or operations keyed by a unique reservation ID.
    public static <T> T repeatable(Supplier<T> operation) {
        for (int attempt = 0; attempt < 2; attempt++) {
            try {
                return operation.get();
            } catch (HttpClientErrorException e) {
                if (e.getStatusCode().value() == 404)
                    throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Point or reservation not found");
                if (e.getStatusCode().value() == 409)
                    throw new ResponseStatusException(HttpStatus.CONFLICT, "This item is no longer available");
                break;
            } catch (ResourceAccessException | HttpServerErrorException transientFailure) {
                if (attempt == 0) {
                    try { Thread.sleep(150); }
                    catch (InterruptedException e) { Thread.currentThread().interrupt(); break; }
                }
            }
        }
        throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "A required service is offline. Try again shortly.");
    }
}
