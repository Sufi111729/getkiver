package com.sufi.getkiver.service;

import com.sufi.getkiver.exception.BadRequestException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

@Service
public class FileStorageService {

	private static final Set<String> ALLOWED_TYPES = Set.of("image/jpeg", "image/png", "image/webp");

	@Value("${app.upload.public-dir:uploads/public}")
	private String publicDir;

	@Value("${app.upload.private-dir:uploads/private}")
	private String privateDir;

	public String storePublicImage(MultipartFile file) {
		return storeImage(file, publicDir, "/uploads/public/");
	}

	public String storePrivateImage(MultipartFile file) {
		return storeImage(file, privateDir, "/private-upload/");
	}

	private String storeImage(MultipartFile file, String directory, String urlPrefix) {
		if (file == null || file.isEmpty()) {
			throw new BadRequestException("Image file is required.");
		}
		if (!ALLOWED_TYPES.contains(file.getContentType())) {
			throw new BadRequestException("Only JPG, PNG, and WebP images are allowed.");
		}
		String extension = extension(file.getOriginalFilename());
		String filename = UUID.randomUUID() + extension;
		try {
			Path dir = Path.of(directory).toAbsolutePath().normalize();
			Files.createDirectories(dir);
			file.transferTo(dir.resolve(filename));
			return urlPrefix + filename;
		} catch (IOException ex) {
			throw new BadRequestException("Unable to store uploaded image.");
		}
	}

	private String extension(String filename) {
		if (filename == null || !filename.contains(".")) {
			return ".jpg";
		}
		String extension = filename.substring(filename.lastIndexOf('.')).toLowerCase(Locale.ROOT);
		return extension.matches("\\.(jpg|jpeg|png|webp)") ? extension : ".jpg";
	}
}
