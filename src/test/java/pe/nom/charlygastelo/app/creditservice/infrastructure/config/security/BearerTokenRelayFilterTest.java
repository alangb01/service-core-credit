package pe.nom.charlygastelo.app.creditservice.infrastructure.config.security;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import java.net.URI;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextImpl;
import org.springframework.security.core.context.ReactiveSecurityContextHolder;
import org.springframework.web.reactive.function.client.ClientRequest;
import org.springframework.web.reactive.function.client.ClientResponse;
import reactor.core.publisher.Mono;

class BearerTokenRelayFilterTest {

    @Test
    void forwardsBearerTokenFromSecurityContext() {
        String token = "signed.jwt.token";
        var authentication = new UsernamePasswordAuthenticationToken(
                "user",
                token,
                List.of(new SimpleGrantedAuthority("ROLE_USER"))
        );
        var securityContext = new SecurityContextImpl(authentication);
        var request = ClientRequest.create(HttpMethod.GET, URI.create("http://accounts/api/accounts/1")).build();
        BearerTokenRelayFilter filter = new BearerTokenRelayFilter();

        filter.filter(request, forwardedRequest -> {
                    assertEquals("Bearer " + token,
                            forwardedRequest.headers().getFirst(HttpHeaders.AUTHORIZATION));
                    return Mono.just(ClientResponse.create(HttpStatus.OK).build());
                })
                .contextWrite(ReactiveSecurityContextHolder.withSecurityContext(Mono.just(securityContext)))
                .block();
    }

    @Test
    void leavesRequestUnchangedWhenNoAuthenticatedTokenIsAvailable() {
        var request = ClientRequest.create(HttpMethod.GET, URI.create("http://accounts/api/accounts/1")).build();
        AtomicBoolean authorizationHeaderPresent = new AtomicBoolean();
        BearerTokenRelayFilter filter = new BearerTokenRelayFilter();

        filter.filter(request, forwardedRequest -> {
                    authorizationHeaderPresent.set(forwardedRequest.headers().containsKey(HttpHeaders.AUTHORIZATION));
                    return Mono.just(ClientResponse.create(HttpStatus.OK).build());
                })
                .block();

        assertFalse(authorizationHeaderPresent.get());
    }
}
