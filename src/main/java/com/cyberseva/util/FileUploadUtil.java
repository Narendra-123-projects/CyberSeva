package com.cyberseva.util;

import com.cyberseva.exception.SecurityViolationException;
import com.cyberseva.exception.ValidationException;
import com.cyberseva.security.OutputEncoder;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.security.DigestInputStream;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDate;
import java.util.HexFormat;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Secure file validation, storage, and path-traversal-proof resolution utility.
 * Key AppSec controls:
 *  - Extension allowlist (PDF, JPG, PNG only)
 *  - Magic-byte signature inspection (verifies real file content, not just extension)
 *  - Double-extension / null-byte rejection
 *  - Random UUID storage filenames outside the public web root
 *  - Path normalization + real-path canonical containment check (blocks ../ and symlinks)
 *  - SHA-256 checksum for integrity verification
 */
public final class FileUploadUtil {
    private static final Map<String, String> EXT_TO_MIME = Map.of(
            "pdf", "application/pdf",
            "jpg", "image/jpeg",
            "jpeg", "image/jpeg",
            "png", "image/png"
    );

    private static final Set<String> DANGEROUS_EXTENSIONS = Set.of(
            "jsp", "jspx", "php", "exe", "bat", "cmd", "sh", "ps1", "js", "html", "htm", "svg", "xml", "jar", "war", "class", "py"
    );

    private FileUploadUtil() {
    }

    public record StoredFile(
            String storedFilename,
            String sanitizedOriginalName,
            String contentType,
            long fileSizeBytes,
            String sha256Checksum,
            String relativeStoragePath
    ) {
    }

    /**
     * Validates, hashes, and securely writes an uploaded stream outside the web directory.
     */
    public static StoredFile storeSecurely(Path baseDir,
                                           String originalFilename,
                                           String declaredContentType,
                                           InputStream inputStream,
                                           long maxBytes,
                                           Set<String> allowedTypeUpper) throws IOException {
        if (originalFilename == null || originalFilename.isBlank()) {
            throw new ValidationException("Uploaded file must have a valid filename.");
        }
        if (originalFilename.indexOf('\0') >= 0) {
            throw new SecurityViolationException("Invalid filename containing null byte.");
        }

        String sanitizedDisplay = OutputEncoder.sanitizeDisplayFilename(originalFilename);
        rejectDangerousDoubleExtension(sanitizedDisplay);

        String ext = extractExtension(sanitizedDisplay);
        if (!EXT_TO_MIME.containsKey(ext)) {
            throw new ValidationException("Unsupported file type. Allowed types: PDF, JPG, PNG.");
        }
        String normalizedType = ext.equals("jpeg") ? "JPG" : ext.toUpperCase(Locale.ROOT);
        if (allowedTypeUpper != null && !allowedTypeUpper.isEmpty() && !allowedTypeUpper.contains(normalizedType)) {
            throw new ValidationException("File type " + normalizedType + " is not permitted for this document. Allowed: "
                    + String.join(", ", allowedTypeUpper));
        }

        long effectiveMax = Math.min(maxBytes, AppConfig.getMaxFileSizeBytes());
        byte[] content = readWithLimit(inputStream, effectiveMax);
        if (content.length == 0) {
            throw new ValidationException("Uploaded file is empty.");
        }

        String detectedType = detectTypeByMagicBytes(content);
        if (detectedType == null) {
            throw new SecurityViolationException("File content does not match any approved format (PDF, JPG, PNG).");
        }
        if (!detectedType.equals(normalizedType)) {
            throw new SecurityViolationException("File content mismatch: extension indicates " + normalizedType
                    + " but file signature indicates " + detectedType + ".");
        }

        String canonicalMime = EXT_TO_MIME.get(ext);
        String storedExt = ext.equals("jpeg") ? "jpg" : ext;
        String storedFilename = UUID.randomUUID() + "." + storedExt;

        LocalDate today = LocalDate.now();
        String relativePath = today.getYear() + "/" + String.format("%02d", today.getMonthValue()) + "/" + storedFilename;

        Path root = ensureBaseDirectory(baseDir);
        Path targetPath = resolveSafePath(root, relativePath);
        Files.createDirectories(targetPath.getParent());

        // Write exclusively (prevents overwriting existing files)
        Files.write(targetPath, content, StandardOpenOption.CREATE_NEW, StandardOpenOption.WRITE);

        String checksum = computeSha256(content);
        return new StoredFile(storedFilename, sanitizedDisplay, canonicalMime, content.length, checksum, relativePath);
    }

    /**
     * Resolves a stored relative path strictly inside baseDir, blocking path traversal and symlinks.
     */
    public static Path resolveSafePath(Path baseDir, String relativePath) {
        if (relativePath == null || relativePath.isBlank()) {
            throw new SecurityViolationException("Invalid file path.");
        }
        if (relativePath.indexOf('\0') >= 0 || relativePath.contains("..") || relativePath.startsWith("/") || relativePath.startsWith("\\")) {
            throw new SecurityViolationException("Path traversal attempt detected.");
        }
        Path rootNormalized = baseDir.toAbsolutePath().normalize();
        Path resolved = rootNormalized.resolve(relativePath.replace('\\', '/')).normalize();
        if (!resolved.startsWith(rootNormalized)) {
            throw new SecurityViolationException("Resolved file path escapes storage directory.");
        }
        try {
            if (Files.exists(rootNormalized, LinkOption.NOFOLLOW_LINKS)) {
                Path realRoot = rootNormalized.toRealPath(LinkOption.NOFOLLOW_LINKS);
                // If target exists, verify its real path (following no symlinks) remains inside realRoot
                if (Files.exists(resolved, LinkOption.NOFOLLOW_LINKS)) {
                    if (Files.isSymbolicLink(resolved)) {
                        throw new SecurityViolationException("Symbolic links are not permitted in document storage.");
                    }
                    Path realTarget = resolved.toRealPath(LinkOption.NOFOLLOW_LINKS);
                    if (!realTarget.startsWith(realRoot)) {
                        throw new SecurityViolationException("Canonical file path escapes storage directory.");
                    }
                } else {
                    // Check parent chain for symlink escapes
                    Path cursor = resolved.getParent();
                    while (cursor != null && !cursor.equals(rootNormalized)) {
                        if (Files.exists(cursor, LinkOption.NOFOLLOW_LINKS) && Files.isSymbolicLink(cursor)) {
                            throw new SecurityViolationException("Symbolic link directory detected.");
                        }
                        cursor = cursor.getParent();
                    }
                }
            }
        } catch (IOException ex) {
            throw new SecurityViolationException("Unable to verify storage path integrity.");
        }
        return resolved;
    }

    public static Path ensureBaseDirectory(Path baseDir) throws IOException {
        Path normalized = baseDir.toAbsolutePath().normalize();
        Files.createDirectories(normalized);
        return normalized;
    }

    public static boolean deleteSafely(Path baseDir, String relativePath) {
        try {
            Path resolved = resolveSafePath(baseDir, relativePath);
            return Files.deleteIfExists(resolved);
        } catch (Exception ex) {
            return false;
        }
    }

    public static String detectTypeByMagicBytes(byte[] bytes) {
        if (bytes == null || bytes.length < 4) {
            return null;
        }
        // PDF: 25 50 44 46 2D  ("%PDF-")
        if (bytes.length >= 5
                && bytes[0] == 0x25 && bytes[1] == 0x50 && bytes[2] == 0x44
                && bytes[3] == 0x46 && bytes[4] == 0x2D) {
            return "PDF";
        }
        // PNG: 89 50 4E 47 0D 0A 1A 0A
        if (bytes.length >= 8
                && (bytes[0] & 0xFF) == 0x89 && bytes[1] == 0x50 && bytes[2] == 0x4E && bytes[3] == 0x47
                && bytes[4] == 0x0D && bytes[5] == 0x0A && bytes[6] == 0x1A && bytes[7] == 0x0A) {
            return "PNG";
        }
        // JPEG: FF D8 FF
        if ((bytes[0] & 0xFF) == 0xFF && (bytes[1] & 0xFF) == 0xD8 && (bytes[2] & 0xFF) == 0xFF) {
            return "JPG";
        }
        return null;
    }

    public static String computeSha256(byte[] content) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(md.digest(content));
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 algorithm unavailable", ex);
        }
    }

    public static String computeSha256(InputStream in) throws IOException {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            try (DigestInputStream din = new DigestInputStream(in, md)) {
                din.transferTo(java.io.OutputStream.nullOutputStream());
            }
            return HexFormat.of().formatHex(md.digest());
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 algorithm unavailable", ex);
        }
    }

    private static byte[] readWithLimit(InputStream in, long maxBytes) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] buffer = new byte[8192];
        long total = 0;
        int read;
        while ((read = in.read(buffer)) != -1) {
            total += read;
            if (total > maxBytes) {
                throw new ValidationException("File exceeds maximum allowed size of " + (maxBytes / 1024) + " KB.");
            }
            out.write(buffer, 0, read);
        }
        return out.toByteArray();
    }

    private static String extractExtension(String filename) {
        int dot = filename.lastIndexOf('.');
        if (dot <= 0 || dot == filename.length() - 1) {
            return "";
        }
        return filename.substring(dot + 1).toLowerCase(Locale.ROOT);
    }

    private static void rejectDangerousDoubleExtension(String filename) {
        String[] parts = filename.toLowerCase(Locale.ROOT).split("\\.");
        if (parts.length > 2) {
            for (int i = 1; i < parts.length - 1; i++) {
                if (DANGEROUS_EXTENSIONS.contains(parts[i])) {
                    throw new SecurityViolationException("Filename contains a disallowed intermediate extension.");
                }
            }
        }
    }
}
