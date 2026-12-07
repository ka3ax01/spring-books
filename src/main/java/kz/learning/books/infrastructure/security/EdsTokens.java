package kz.learning.books.infrastructure.security;

import kz.learning.books.application.auth.LoginTokens;
import kz.learning.books.domain.auth.UserAccount;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.*;

import java.time.Clock;
import java.time.Duration;
import java.util.List;

final class EdsTokens implements LoginTokens {
    private final Duration lifetime;
    private final JwtEncoder encoder;
    private final Clock clock;
    private final String issuer;

    EdsTokens(JwtEncoder encoder, Clock clock, String issuer, Duration lifetime) {
        if (lifetime.isZero() || lifetime.isNegative()) {
            throw new IllegalArgumentException("JWT TTL must be positive");
        }
        this.lifetime = lifetime;
        this.encoder = encoder;
        this.clock = clock;
        this.issuer = issuer;
    }

    @Override
    public Token issue(UserAccount user) {
        var now = clock.instant();
        var claims = JwtClaimsSet.builder().issuer(issuer).audience(List.of(issuer))
                .subject(user.id().toString()).issuedAt(now).expiresAt(now.plus(lifetime)).build();
        var jwt = encoder.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims));
        return new Token(jwt.getTokenValue(), "Bearer", lifetime.toSeconds());
    }

}
