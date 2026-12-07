package kz.learning.books.application.auth;

import kz.learning.books.domain.auth.UserAccount;

/** Выдать JWT для уже подтверждённого аккаунта. */
@FunctionalInterface
public interface LoginTokens {
    Token issue(UserAccount user);
    record Token(String accessToken, String tokenType, long expiresIn) {}
}
