package org.delcom.ifs25037springbootsmartcanteen.adapter.storage;

import org.delcom.ifs25037springbootsmartcanteen.domain.exception.ValidationException;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

public class FileStorage {
    public static final int MAX_FILE_SIZE_BYTES = 5 * 1024 * 1024;
    private static final String UPLOADS_PREFIX = "/uploads/";
    private static final Set<String> ALLOWED_EXTENSIONS = Set.of(".png", ".jpg", ".jpeg", ".webp");
    private static final byte[] PNG_SIG = new byte[]{(byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A};
    private static final byte[] JPEG_SIG = new byte[]{(byte) 0xFF, (byte) 0xD8, (byte) 0xFF};
    private static final byte[] RIFF_SIG = "RIFF".getBytes(StandardCharsets.US_ASCII);
    private static final byte[] WEBP_SIG = "WEBP".getBytes(StandardCharsets.US_ASCII);

    private final Path baseDir;

    public FileStorage(String uploadDir) {
        this.baseDir = Path.of(uploadDir).toAbsolutePath().normalize();
    }

    public String save(String subDir, String originalFilename, byte[] content) throws ValidationException {
        if (content == null || content.length == 0) {
            throw new ValidationException("File yang diunggah kosong");
        }
        if (content.length > MAX_FILE_SIZE_BYTES) {
            throw new ValidationException("Ukuran file maksimal 5 MB");
        }
        if (subDir == null || !subDir.matches("[A-Za-z0-9_-]+")) {
            throw new ValidationException("Direktori penyimpanan tidak valid");
        }
        validateDeclaredExtension(originalFilename);
        String ext = detectImageExtension(content);

        String filename = UUID.randomUUID() + ext;
        Path folder = baseDir.resolve(subDir).normalize();
        try {
            Files.createDirectories(folder);
            Path target = folder.resolve(filename).normalize();
            Files.write(target, content);
            return UPLOADS_PREFIX + subDir + "/" + filename;
        } catch (IOException e) {
            throw new ValidationException("Gagal menyimpan file gambar");
        }
    }

    public void deleteIfExists(String publicPath) {
        if (publicPath == null || !publicPath.startsWith(UPLOADS_PREFIX)) {
            return;
        }
        String relative = publicPath.substring(UPLOADS_PREFIX.length());
        Path target = baseDir.resolve(relative).normalize();
        if (!target.startsWith(baseDir)) {
            return;
        }
        try {
            Files.deleteIfExists(target);
        } catch (IOException ignored) {
            // Abaikan bila file lama sudah tidak dapat dihapus
        }
    }

    public Path getBaseDir() {
        return baseDir;
    }

    private void validateDeclaredExtension(String originalFilename) throws ValidationException {
        if (originalFilename == null || originalFilename.isBlank()) {
            return;
        }
        int dot = originalFilename.lastIndexOf('.');
        if (dot < 0 || dot == originalFilename.length() - 1) {
            return;
        }
        String ext = originalFilename.substring(dot).toLowerCase(Locale.ROOT);
        if (!ALLOWED_EXTENSIONS.contains(ext)) {
            throw new ValidationException("Ekstensi file tidak diizinkan; gunakan PNG, JPG, atau WEBP");
        }
    }

    private String detectImageExtension(byte[] content) throws ValidationException {
        if (matchesPrefix(content, 0, PNG_SIG)) {
            return ".png";
        }
        if (matchesPrefix(content, 0, JPEG_SIG)) {
            return ".jpg";
        }
        if (matchesPrefix(content, 0, RIFF_SIG) && matchesPrefix(content, 8, WEBP_SIG)) {
            return ".webp";
        }
        throw new ValidationException("Konten file bukan gambar PNG, JPG, atau WEBP yang valid");
    }

    private static boolean matchesPrefix(byte[] content, int offset, byte[] signature) {
        if (content.length < offset + signature.length) {
            return false;
        }
        for (int i = 0; i < signature.length; i++) {
            if (content[offset + i] != signature[i]) {
                return false;
            }
        }
        return true;
    }
}
