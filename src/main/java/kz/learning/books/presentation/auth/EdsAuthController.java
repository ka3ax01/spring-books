package kz.learning.books.presentation.auth;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import kz.learning.books.application.auth.EdsLogin;
import kz.learning.books.application.auth.LoginTokens;
import org.springframework.context.annotation.Profile;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/auth/eds")
@Profile("eds")
public class EdsAuthController {
    private final EdsLogin login;
    public EdsAuthController(EdsLogin login) {
        this.login = login;
    }

    // JSON-only requests are not a cross-origin browser "simple request".
    @PostMapping(value = "/challenge", consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<EdsLogin.Challenge> challenge(@RequestBody EmptyRequest ignored) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(login.issue());
    }

    @PostMapping(value = "/verify", consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<LoginTokens.Token> verify(@Valid @RequestBody VerifyRequest request) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .body(login.login(request.challengeId(), request.cmsBase64()));
    }

    @ExceptionHandler(EdsLogin.Rejected.class)
    public ProblemDetail rejected() {
        return ProblemDetail.forStatusAndDetail(HttpStatus.UNAUTHORIZED, "Не удалось подтвердить вход по ЭЦП");
    }

    @ExceptionHandler(EdsLogin.Busy.class)
    public ProblemDetail busy() {
        return ProblemDetail.forStatusAndDetail(HttpStatus.TOO_MANY_REQUESTS, "Попробуйте войти позже");
    }

    @ExceptionHandler(EdsLogin.VerificationUnavailable.class)
    public ProblemDetail unavailable() {
        return ProblemDetail.forStatusAndDetail(HttpStatus.SERVICE_UNAVAILABLE, "Проверка ЭЦП недоступна");
    }

    public record EmptyRequest() {}
    public record VerifyRequest(@NotNull UUID challengeId, @NotBlank @Size(max = EdsLogin.MAX_CMS_BASE64_LENGTH) String cmsBase64) {}
}
