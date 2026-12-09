package kz.learning.books.infrastructure.crypto;

import kz.learning.books.application.auth.EdsLogin;
import kz.learning.books.application.auth.EdsVerifier;

import javax.naming.directory.Attribute;
import javax.naming.ldap.LdapName;
import javax.security.auth.x500.X500Principal;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.GeneralSecurityException;
import java.security.Provider;
import java.security.cert.*;
import java.util.*;

public final class KalkanEdsVerifier implements EdsVerifier {
    private static final String PERSON_OID = "1.2.398.3.3.4.1.1";
    private static final Map<String, String> SUBJECT_NAMES = Map.of(
            "2.5.4.5", "SERIALNUMBER", "2.5.4.97", "ORGANIZATIONIDENTIFIER");
    private final Provider provider;
    private final CertificateFactory factory;
    private final Set<TrustAnchor> anchors;
    private final List<X509Certificate> intermediates;
    private final List<X509CRL> crls;
    private final KalkanCms cms;

    public KalkanEdsVerifier(Path root) throws Exception {
        cms = new KalkanCms(root.resolve("lib"));
        provider = cms.provider();
        factory = CertificateFactory.getInstance("X.509", provider);
        anchors = new HashSet<>();
        for (var cert : loadCertificates(root.resolve("roots"))) {
            if (cert.getBasicConstraints() < 0 || !cert.getSubjectX500Principal().equals(cert.getIssuerX500Principal()))
                throw new IllegalArgumentException("Only self-issued CA roots belong in roots/");
            cert.checkValidity();
            cms.registerProvider();
            cert.verify(cert.getPublicKey(), provider.getName());
            anchors.add(new TrustAnchor(cert, null));
        }
        if (anchors.isEmpty()) throw new IllegalStateException("No trusted roots in roots/");
        intermediates = loadCertificates(root.resolve("intermediates"));
        crls = loadCrls(root.resolve("crls"));
        if (crls.isEmpty()) throw new IllegalStateException("No official revocation lists in crls/");
    }

    @Override
    public String verifiedIin(byte[] expectedContent, byte[] signature) {
        try {
            X509Certificate leaf = cms.verifiedSigner(expectedContent, signature);
            checkPersonCertificate(leaf);
            validateChain(leaf);
            return extractIin(leaf);
        } catch (GeneralSecurityException | javax.naming.NamingException e) {
            throw new EdsLogin.Rejected();
        }
    }

    private static void checkPersonCertificate(X509Certificate leaf) throws CertificateException {
        leaf.checkValidity();
        var usage = leaf.getKeyUsage();
        var extendedUsage = leaf.getExtendedKeyUsage();
        if (leaf.getBasicConstraints() != -1 || usage == null || usage.length == 0 || !usage[0]
                || extendedUsage == null || !extendedUsage.contains(PERSON_OID)
                || extendedUsage.stream().anyMatch(oid -> oid.startsWith("1.2.398.3.3.4.1.2")))
            throw new EdsLogin.Rejected();
    }

    private void validateChain(X509Certificate leaf) throws GeneralSecurityException {
        var selector = new X509CertSelector();
        selector.setCertificate(leaf);
        var options = new PKIXBuilderParameters(anchors, selector);
        options.setRevocationEnabled(false); // Explicit checker below; no duplicate default checker.
        options.setSigProvider(provider.getName());
        var input = new ArrayList<>();
        input.add(leaf);
        input.addAll(intermediates);
        input.addAll(crls);
        options.addCertStore(CertStore.getInstance("Collection", new CollectionCertStoreParameters(input)));
        var builder = CertPathBuilder.getInstance("PKIX", "SUN");
        var revocation = (PKIXRevocationChecker) builder.getRevocationChecker();
        revocation.setOptions(EnumSet.of(PKIXRevocationChecker.Option.PREFER_CRLS,
                PKIXRevocationChecker.Option.NO_FALLBACK));
        options.addCertPathChecker(revocation);
        builder.build(options);
    }

    private static String extractIin(X509Certificate leaf) throws javax.naming.NamingException {
        String iin = null;
        var subject = new LdapName(leaf.getSubjectX500Principal().getName(X500Principal.RFC2253, SUBJECT_NAMES));
        for (var rdn : subject.getRdns()) {
            var attributes = rdn.toAttributes();
            if (attributes.get("ORGANIZATIONIDENTIFIER") != null) throw new EdsLogin.Rejected();
            Attribute serialNumber = attributes.get("SERIALNUMBER");
            if (serialNumber == null) continue;
            if (iin != null || serialNumber.size() != 1 || !(serialNumber.get() instanceof String serial)
                    || !serial.matches("IIN[0-9]{12}")) throw new EdsLogin.Rejected();
            iin = serial.substring(3);
        }
        if (iin == null) throw new EdsLogin.Rejected();
        return iin;
    }

    private List<X509Certificate> loadCertificates(Path dir) throws Exception {
        var certs = new ArrayList<X509Certificate>();
        for (Path path : inputFiles(dir, ".cer", ".crt", ".pem")) {
            try (InputStream in = Files.newInputStream(path)) {
                for (var cert : factory.generateCertificates(in)) certs.add((X509Certificate) cert);
            }
        }
        return List.copyOf(certs);
    }

    private List<X509CRL> loadCrls(Path dir) throws Exception {
        var lists = new ArrayList<X509CRL>();
        for (Path path : inputFiles(dir, ".crl", ".pem")) {
            try (InputStream in = Files.newInputStream(path)) {
                for (var crl : factory.generateCRLs(in)) lists.add((X509CRL) crl);
            }
        }
        return List.copyOf(lists);
    }

    private static List<Path> inputFiles(Path dir, String... suffixes) throws Exception {
        try (var entries = Files.list(dir)) {
            return entries.filter(Files::isRegularFile).filter(path ->
                    Arrays.stream(suffixes).anyMatch(path.toString().toLowerCase(Locale.ROOT)::endsWith)).toList();
        }
    }
}
