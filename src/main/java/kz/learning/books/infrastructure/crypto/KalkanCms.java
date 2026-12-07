package kz.learning.books.infrastructure.crypto;

import kz.learning.books.application.auth.EdsLogin;

import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.Provider;
import java.security.Security;
import java.security.cert.CertSelector;
import java.security.cert.CertStore;
import java.security.cert.CertStoreException;
import java.security.cert.X509Certificate;
import java.util.Collection;

/** Работа с JAR из SDK. Reflection нужен только здесь: JAR не входит в репозиторий. */
final class KalkanCms {
    private final Provider provider;
    private final Constructor<?> processable;
    private final Constructor<?> cmsDetached;
    private final Constructor<?> cmsEncoded;
    private final Method getContent;
    private final Method getSignerInfos;
    private final Method getSigners;
    private final Method getCertificates;
    private final Method getSignerId;
    private final Method verify;

    KalkanCms(Path libDir) throws Exception {
        URL[] jars;
        try (var paths = Files.list(libDir)) {
            jars = paths.filter(Files::isRegularFile)
                    .filter(path -> path.getFileName().toString().endsWith(".jar"))
                    .map(path -> {
                        try { return path.toUri().toURL(); }
                        catch (Exception e) { throw new IllegalArgumentException("Invalid SDK path", e); }
                    }).toArray(URL[]::new);
        }
        if (jars.length == 0) throw new IllegalStateException("Copy official Kalkan Java JARs into lib/");
        var loader = new URLClassLoader(jars, getClass().getClassLoader());
        provider = (Provider) loader.loadClass("kz.gov.pki.kalkan.jce.provider.KalkanProvider")
                .getConstructor().newInstance();
        String prefix;
        try {
            loader.loadClass("kz.gov.pki.kalkan.jce.provider.cms.CMSSignedData");
            prefix = "kz.gov.pki.kalkan.jce.provider.cms.";
        } catch (ClassNotFoundException e) {
            prefix = "kz.gov.pki.kalkan.cms.";
        }
        Class<?> cms = loader.loadClass(prefix + "CMSSignedData");
        Class<?> signer = loader.loadClass(prefix + "SignerInformation");
        processable = loader.loadClass(prefix + "CMSProcessableByteArray").getConstructor(byte[].class);
        cmsDetached = cms.getConstructor(loader.loadClass(prefix + "CMSProcessable"), byte[].class);
        cmsEncoded = cms.getConstructor(byte[].class);
        getContent = cms.getMethod("getSignedContent");
        getSignerInfos = cms.getMethod("getSignerInfos");
        getSigners = getSignerInfos.getReturnType().getMethod("getSigners");
        getCertificates = cms.getMethod("getCertificatesAndCRLs", String.class, String.class);
        getSignerId = signer.getMethod("getSID");
        verify = signer.getMethod("verify", X509Certificate.class, String.class);
    }

    Provider provider() {
        return provider;
    }

    void registerProvider() {
        if (Security.addProvider(provider) == -1 && Security.getProvider(provider.getName()) != provider)
            throw new IllegalStateException("Another Kalkan provider is already registered");
    }

    X509Certificate verifiedSigner(byte[] expectedContent, byte[] detachedCms) {
        try {
            Object encodedOnly = cmsEncoded.newInstance(detachedCms);
            if (getContent.invoke(encodedOnly) != null) throw new EdsLogin.Rejected();

            Object boundCms = cmsDetached.newInstance(processable.newInstance(expectedContent), detachedCms);
            var signers = (Collection<?>) getSigners.invoke(getSignerInfos.invoke(boundCms));
            if (signers.size() != 1) throw new EdsLogin.Rejected();
            Object signer = signers.iterator().next();
            var store = (CertStore) getCertificates.invoke(boundCms, "Collection", provider.getName());
            var matched = store.getCertificates((CertSelector) getSignerId.invoke(signer));
            if (matched.size() != 1) throw new EdsLogin.Rejected();
            var leaf = (X509Certificate) matched.iterator().next();
            if (!Boolean.TRUE.equals(verify.invoke(signer, leaf, provider.getName())))
                throw new EdsLogin.Rejected();
            return leaf;
        } catch (EdsLogin.Rejected e) {
            throw e;
        } catch (InvocationTargetException e) {
            if (e.getCause() instanceof LinkageError || e.getCause() instanceof java.security.NoSuchAlgorithmException
                    || e.getCause() instanceof java.security.NoSuchProviderException)
                throw new EdsLogin.VerificationUnavailable();
            throw new EdsLogin.Rejected();
        } catch (ReflectiveOperationException | ClassCastException | LinkageError e) {
            throw new EdsLogin.VerificationUnavailable();
        } catch (CertStoreException e) {
            throw new EdsLogin.Rejected();
        }
    }
}
