package kz.learning.books.application.auth;

import kz.learning.books.domain.auth.UserAccount;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.UUID;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

class EdsLoginTest {
    private static final UserAccount USER = new UserAccount(UUID.randomUUID());
    private static final LoginTokens.Token TOKEN = new LoginTokens.Token("test-jwt", "Bearer", 900);
    private static final Duration TTL = Duration.ofSeconds(120);

    private static LoginTokens.Token issueToken(UserAccount user) {
        assertEquals(USER, user);
        return TOKEN;
    }

    @Test
    void verifiesExactlyTheIssuedBytesAndConsumesChallenge() {
        var checks = new AtomicInteger();
        var login = new EdsLogin((payload, cms) -> {
            assertTrue(new String(payload, StandardCharsets.UTF_8).startsWith("spring-books:eds-login:v1\n"));
            assertArrayEquals(new byte[]{42}, cms);
            checks.incrementAndGet();
            return "123456789012";
        }, iin -> USER, EdsLoginTest::issueToken, Clock.systemUTC(), TTL);

        var challenge = login.issue();
        assertNotEquals(challenge.payloadBase64(), login.issue().payloadBase64());
        assertEquals(TOKEN, login.login(challenge.id(), "Kg=="));
        assertThrows(EdsLogin.Rejected.class, () -> login.login(challenge.id(), "Kg=="));
        assertEquals(1, checks.get());
    }

    @Test
    void rejectsMalformedExpiredAndInvalidProof() {
        var clock = new MutableClock();
        var login = new EdsLogin((data, cms) -> { throw new EdsLogin.Rejected(); },
                iin -> fail("must not register"), user -> fail("must not issue"), clock, TTL);
        var challenge = login.issue();
        assertThrows(EdsLogin.Rejected.class, () -> login.login(challenge.id(), "@"));
        assertThrows(EdsLogin.Rejected.class, () -> login.login(challenge.id(), "Kg=="));
        var expired = login.issue();
        clock.now = clock.now.plusSeconds(120);
        assertThrows(EdsLogin.Rejected.class, () -> login.login(expired.id(), "Kg=="));
    }

    @Test
    void onlyOneParallelVerificationCanClaimTheChallenge() throws Exception {
        var entered = new CountDownLatch(1);
        var release = new CountDownLatch(1);
        var login = new EdsLogin((data, cms) -> {
            entered.countDown();
            try {
                if (!release.await(5, TimeUnit.SECONDS)) throw new AssertionError("Verifier was not released");
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new AssertionError(e);
            }
            return "123456789012";
        }, iin -> USER, EdsLoginTest::issueToken, Clock.systemUTC(), TTL);
        var challenge = login.issue();
        try (var tasks = Executors.newFixedThreadPool(2)) {
            var first = tasks.submit(() -> login.login(challenge.id(), "Kg=="));
            try {
                assertTrue(entered.await(5, TimeUnit.SECONDS));
                assertThrows(EdsLogin.Rejected.class, () -> login.login(challenge.id(), "Kg=="));
            } finally {
                release.countDown();
            }
            assertEquals(TOKEN, first.get(5, TimeUnit.SECONDS));
        }
    }

    private static final class MutableClock extends Clock {
        Instant now = Instant.parse("2026-01-01T00:00:00Z");
        @Override public ZoneId getZone() { return ZoneOffset.UTC; }
        @Override public Clock withZone(ZoneId zone) { throw new UnsupportedOperationException(); }
        @Override public Instant instant() { return now; }
    }
}
