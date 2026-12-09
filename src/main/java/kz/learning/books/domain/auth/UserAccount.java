package kz.learning.books.domain.auth;

import java.util.UUID;

/** IIN is used by the persistence adapter, never returned to the client. */
public record UserAccount(UUID id) {}
