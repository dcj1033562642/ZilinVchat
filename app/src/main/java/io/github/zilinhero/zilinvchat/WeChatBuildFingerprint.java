package io.github.zilinhero.zilinvchat;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Enumeration;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/** Fast compatibility fingerprint of ZIP metadata, not a cryptographic APK signature check. */
final class WeChatBuildFingerprint {
    private WeChatBuildFingerprint() {}
    static String of(String basePath, String[] splitPaths) throws IOException {
        if (basePath == null) throw new IOException("missing_base");
        List<String> records = new ArrayList<>();
        boolean manifest = false, resources = false, dex = false;
        try (ZipFile zip = new ZipFile(basePath)) {
            Enumeration<? extends ZipEntry> entries = zip.entries();
            while (entries.hasMoreElements()) {
                ZipEntry e = entries.nextElement();
                String n = e.getName();
                boolean d = n.matches("classes(?:[0-9]+)?\\.dex");
                if (!d && !n.equals("AndroidManifest.xml") && !n.equals("resources.arsc")) continue;
                manifest |= n.equals("AndroidManifest.xml"); resources |= n.equals("resources.arsc"); dex |= d;
                if (e.getSize() < 0 || e.getCrc() < 0) throw new IOException("missing_zip_metadata");
                records.add(n + ":" + e.getSize() + ":" + e.getCrc() + "\n");
            }
        }
        if (!manifest || !resources || !dex) throw new IOException("incomplete_base");
        // The supplied builds have no DEX-bearing splits. Do not approve unseen split code.
        if (splitPaths != null) for (String path : splitPaths) {
            try (ZipFile zip = new ZipFile(path)) {
                Enumeration<? extends ZipEntry> entries = zip.entries();
                while (entries.hasMoreElements()) if (entries.nextElement().getName().matches("classes(?:[0-9]+)?\\.dex"))
                    throw new IOException("unmapped_split_dex");
            }
        }
        Collections.sort(records);
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            for (String record : records) digest.update(record.getBytes(StandardCharsets.UTF_8));
            StringBuilder hex = new StringBuilder(64);
            for (byte b : digest.digest()) hex.append(Character.forDigit((b >>> 4) & 15, 16)).append(Character.forDigit(b & 15, 16));
            return hex.toString();
        } catch (NoSuchAlgorithmException e) { throw new IOException("digest_unavailable", e); }
    }
}
