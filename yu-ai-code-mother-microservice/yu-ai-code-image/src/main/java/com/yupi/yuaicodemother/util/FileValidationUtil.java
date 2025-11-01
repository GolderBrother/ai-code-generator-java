package com.yupi.yuaicodemother.util;

import com.yupi.yuaicodemother.exception.ImageValidationException;
import lombok.extern.slf4j.Slf4j;
import org.apache.tika.Tika;
import org.springframework.web.multipart.MultipartFile;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.util.Arrays;
import java.util.List;

/**
 * File Validation Utility
 * Multi-layer validation: MIME type + magic number + image parsing
 */
@Slf4j
public class FileValidationUtil {

    private static final long MAX_FILE_SIZE = 10 * 1024 * 1024; // 10MB
    private static final List<String> ALLOWED_MIME_TYPES = Arrays.asList(
        "image/png", "image/jpeg", "image/jpg", "image/webp"
    );
    private static final Tika tika = new Tika();

    /**
     * Validate uploaded image file
     */
    public static void validateImageFile(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new ImageValidationException("File is empty", "EMPTY_FILE");
        }

        // Layer 1: Size validation
        if (file.getSize() > MAX_FILE_SIZE) {
            throw new ImageValidationException(
                String.format("Image size exceeds 10MB limit. Uploaded: %.2fMB, Maximum: 10MB",
                    file.getSize() / (1024.0 * 1024.0)),
                "FILE_TOO_LARGE"
            );
        }

        // Layer 2: MIME type validation
        String contentType = file.getContentType();
        if (contentType == null || !ALLOWED_MIME_TYPES.contains(contentType.toLowerCase())) {
            throw new ImageValidationException(
                "Unsupported file type. Please upload PNG, JPG, JPEG, or WebP images.",
                "INVALID_FILE_TYPE"
            );
        }

        try (InputStream inputStream = file.getInputStream()) {
            // Layer 3: Magic number verification with Tika
            String detectedType = tika.detect(inputStream);
            if (!ALLOWED_MIME_TYPES.contains(detectedType)) {
                throw new ImageValidationException(
                    "File content does not match extension. Detected type: " + detectedType,
                    "FILE_CONTENT_MISMATCH"
                );
            }

            // Layer 4: Image parsing validation
            inputStream.reset();
            BufferedImage image = ImageIO.read(inputStream);
            if (image == null) {
                throw new ImageValidationException(
                    "Cannot parse image. File may be corrupted.",
                    "CORRUPTED_IMAGE"
                );
            }

            log.info("Image validation passed: {} ({}x{})", file.getOriginalFilename(),
                image.getWidth(), image.getHeight());

        } catch (IOException e) {
            throw new ImageValidationException(
                "Failed to read image file: " + e.getMessage(),
                "IO_ERROR"
            );
        }
    }

    /**
     * Get image dimensions
     */
    public static int[] getImageDimensions(MultipartFile file) {
        try (InputStream inputStream = file.getInputStream()) {
            BufferedImage image = ImageIO.read(inputStream);
            if (image != null) {
                return new int[]{image.getWidth(), image.getHeight()};
            }
        } catch (IOException e) {
            log.warn("Failed to get image dimensions: {}", e.getMessage());
        }
        return new int[]{0, 0};
    }
}
