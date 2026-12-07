package kz.learning.books.application.auth;

import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Вход: проверить подпись, найти или создать аккаунт, выдать JWT. */
public final class EdsLogin {
    public record Challenge(UUID id, String payloadBase64, Instant expiresAt) {}
    public static final class Rejected extends RuntimeException {}
    public static final class Busy extends RuntimeException {}
    public static final class VerificationUnavailable extends RuntimeException {}

    public static final int MAX_CMS_BASE64_LENGTH = 43_692;
    private static final int MAX_CMS_BYTES = 32_768;
    private static final int MAX_PENDING = 512;

    private final Map<UUID, Challenge> pending = new HashMap<>();
    private final SecureRandom random = new SecureRandom();
    private final EdsVerifier verifier;
    private final UserAccounts accounts;
    private final LoginTokens tokens;
    private final Clock clock;
    private final Duration challengeTtl;

    public EdsLogin(EdsVerifier verifier, UserAccounts accounts, LoginTokens tokens,
                    Clock clock, Duration challengeTtl) {
        if (challengeTtl.isZero() || challengeTtl.isNegative()) {
            throw new IllegalArgumentException("Challenge TTL must be positive");
        }
        this.verifier = verifier;
        this.accounts = accounts;
        this.tokens = tokens;
        this.clock = clock;
        this.challengeTtl = challengeTtl;
    }

    public synchronized Challenge issue() {
        pending.values().removeIf(this::expired);
        if (pending.size() >= MAX_PENDING) throw new Busy();

        UUID id = UUID.randomUUID();
        byte[] nonce = new byte[32];
        random.nextBytes(nonce);
        String payload = "spring-books:eds-login:v1\n" + id + "\n" + Base64.getEncoder().encodeToString(nonce);
        String payloadBase64 = Base64.getEncoder().encodeToString(payload.getBytes(StandardCharsets.UTF_8));

        var challenge = new Challenge(id, payloadBase64, clock.instant().plus(challengeTtl));
        pending.put(id, challenge);
        return challenge;
    }

    public LoginTokens.Token login(UUID id, String signatureBase64) {
        byte[] signature = decodeSignature(signatureBase64);
        Challenge challenge = takeChallenge(id);
        byte[] original = Base64.getDecoder().decode(challenge.payloadBase64());
        String iin = verifier.verifiedIin(original, signature);
        if (expired(challenge) || iin == null || !iin.matches("[0-9]{12}")) throw new Rejected();
        return tokens.issue(accounts.findOrCreate(iin));
    }

    private synchronized Challenge takeChallenge(UUID id) {
        // Удаляем до проверки ЭЦП: параллельный или повторный запрос уже не получит challenge.
        Challenge challenge = pending.remove(id);
        if (challenge == null || expired(challenge)) throw new Rejected();
        return challenge;
    }

    private boolean expired(Challenge challenge) {
        return !clock.instant().isBefore(challenge.expiresAt());
    }

    private byte[] decodeSignature(String base64) {
        if (base64 == null || base64.isBlank() || base64.length() > MAX_CMS_BASE64_LENGTH) throw new Rejected();
        try {
            byte[] signature = Base64.getDecoder().decode(base64);
            if (signature.length > MAX_CMS_BYTES) throw new Rejected();
            return signature;
        } catch (IllegalArgumentException e) {
            throw new Rejected();
        }
    }
}
