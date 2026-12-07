package kz.learning.books.application.auth;

/** Проверить подпись на исходных байтах и вернуть подтверждённый ИИН. */
@FunctionalInterface
public interface EdsVerifier {
    String verifiedIin(byte[] expectedContent, byte[] detachedCms);
}
