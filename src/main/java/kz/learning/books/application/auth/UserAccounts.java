package kz.learning.books.application.auth;

import kz.learning.books.domain.auth.UserAccount;

/** Найти аккаунт по подтверждённому ИИН или зарегистрировать его. */
@FunctionalInterface
public interface UserAccounts {
    UserAccount findOrCreate(String verifiedIin);
}
