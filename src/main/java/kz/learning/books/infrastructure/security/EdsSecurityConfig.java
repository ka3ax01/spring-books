package kz.learning.books.infrastructure.security;

import com.nimbusds.jose.jwk.source.ImmutableSecret;
import kz.learning.books.application.auth.EdsLogin;
import kz.learning.books.application.auth.EdsVerifier;
import kz.learning.books.application.auth.LoginTokens;
import kz.learning.books.infrastructure.crypto.KalkanEdsVerifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.security.web.SecurityFilterChain;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Duration;
import java.util.Base64;

@Configuration(proxyBeanMethods = false)
public class EdsSecurityConfig {
    @Bean
    @Profile("!eds")
    SecurityFilterChain originalLearningMode(HttpSecurity http) throws Exception {
        return http.csrf(AbstractHttpConfigurer::disable)
                .authorizeHttpRequests(auth -> auth.anyRequest().permitAll()).build();
    }

    @Configuration(proxyBeanMethods = false)
    @Profile("eds")
    static class Enabled {
        @Bean
        SecurityFilterChain edsMode(HttpSecurity http) throws Exception {
            return http.csrf(AbstractHttpConfigurer::disable)
                    .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                    .authorizeHttpRequests(auth -> auth
                            .requestMatchers("/api/auth/eds/challenge", "/api/auth/eds/verify",
                                    "/eds-login.html", "/eds-login.js", "/v3/api-docs/**",
                                    "/swagger-ui.html", "/swagger-ui/**", "/error").permitAll()
                            .requestMatchers("/api/books", "/api/books/**").authenticated()
                            .anyRequest().denyAll())
                    .oauth2ResourceServer(server -> server.jwt(Customizer.withDefaults()))
                    .build();
        }

        @Bean
        EdsVerifier edsVerifier(@Value("${eds.sdk-dir}") String sdkDir) throws Exception {
            return new KalkanEdsVerifier(Path.of(sdkDir));
        }

        @Bean
        EdsLogin edsLogin(EdsVerifier verifier, JdbcTemplate jdbc, LoginTokens tokens,
                          @Value("${eds.challenge-ttl-seconds}") long ttl) {
            return new EdsLogin(verifier, new PostgresUserAccounts(jdbc), tokens, Clock.systemUTC(), Duration.ofSeconds(ttl));
        }

        @Bean
        SecretKey jwtKey(@Value("${eds.jwt-secret}") String encoded) {
            byte[] bytes = Base64.getDecoder().decode(encoded);
            if (bytes.length != 32) throw new IllegalArgumentException("EDS_JWT_SECRET_B64 must encode 32 random bytes");
            return new SecretKeySpec(bytes, "HmacSHA256");
        }

        @Bean
        JwtEncoder jwtEncoder(SecretKey key) {
            return new NimbusJwtEncoder(new ImmutableSecret<>(key));
        }

        @Bean
        JwtDecoder jwtDecoder(SecretKey key, @Value("${eds.jwt-issuer}") String issuer) {
            var decoder = NimbusJwtDecoder.withSecretKey(key).macAlgorithm(MacAlgorithm.HS256).build();
            decoder.setJwtValidator(new DelegatingOAuth2TokenValidator<>(
                    JwtValidators.createDefaultWithIssuer(issuer),
                    jwt -> jwt.getAudience() != null && jwt.getAudience().contains(issuer) && jwt.getExpiresAt() != null
                            ? OAuth2TokenValidatorResult.success()
                            : OAuth2TokenValidatorResult.failure(new OAuth2Error("invalid_token"))));
            return decoder;
        }

        @Bean
        LoginTokens edsTokens(JwtEncoder encoder, @Value("${eds.jwt-issuer}") String issuer,
                              @Value("${eds.jwt-ttl-seconds}") long ttl) {
            return new EdsTokens(encoder, Clock.systemUTC(), issuer, Duration.ofSeconds(ttl));
        }
    }
}
