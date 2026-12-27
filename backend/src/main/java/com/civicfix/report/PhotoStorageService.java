package com.civicfix.report;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import com.civicfix.common.ApiException;

@Service
public class PhotoStorageService {

	private static final long MAX_PHOTO_BYTES = 5L * 1024 * 1024;
	private static final Logger logger = LoggerFactory.getLogger(PhotoStorageService.class);
	private final Path uploadDirectory;

	public PhotoStorageService(@Value("${civicfix.upload-directory}") String uploadDirectory) {
		this.uploadDirectory = Path.of(uploadDirectory).toAbsolutePath().normalize();
	}

	public List<StoredPhoto> storeAll(List<MultipartFile> photos) {
		List<StoredPhoto> storedPhotos = new ArrayList<>();
		try {
			for (MultipartFile photo : photos) {
				storedPhotos.add(store(photo));
			}
			return storedPhotos;
		} catch (RuntimeException exception) {
			deleteAll(storedPhotos);
			throw exception;
		}
	}

	public StoredPhoto storeOne(MultipartFile photo) {
		return store(photo);
	}

	public StoredImage load(String storageKey) {
		Path path = resolveStoragePath(storageKey);
		if (!Files.isRegularFile(path)) {
			throw new ApiException(HttpStatus.NOT_FOUND, "photo_not_found", "The report photo was not found.");
		}

		try {
			return new StoredImage(Files.readAllBytes(path), contentTypeFor(path));
		} catch (IOException exception) {
			throw new ApiException(
					HttpStatus.INTERNAL_SERVER_ERROR,
					"photo_read_failed",
					"The report photo could not be read.");
		}
	}

	public void deleteAll(List<StoredPhoto> photos) {
		for (StoredPhoto photo : photos) {
			try {
				Files.deleteIfExists(resolveStoragePath(photo.storageKey()));
			} catch (IOException exception) {
				logger.error("Could not remove incomplete report photo {}", photo.storageKey(), exception);
			}
		}
	}

	private StoredPhoto store(MultipartFile photo) {
		if (photo == null || photo.isEmpty()) {
			throw invalidPhoto();
		}
		if (photo.getSize() > MAX_PHOTO_BYTES) {
			throw new ApiException(
					HttpStatus.PAYLOAD_TOO_LARGE,
					"file_too_large",
					"Each uploaded photo must be 5 MB or smaller.");
		}

		byte[] contents;
		try {
			contents = photo.getBytes();
		} catch (IOException exception) {
			throw new ApiException(HttpStatus.BAD_REQUEST, "photo_unreadable", "An uploaded photo could not be read.");
		}

		String extension = detectExtension(contents);
		if (extension == null) {
			throw invalidPhoto();
		}

		String storageKey = UUID.randomUUID() + extension;
		Path destination = resolveStoragePath(storageKey);
		try {
			Files.createDirectories(uploadDirectory);
			Files.write(destination, contents);
		} catch (IOException exception) {
			throw new ApiException(
					HttpStatus.INTERNAL_SERVER_ERROR,
					"photo_storage_failed",
					"An uploaded photo could not be stored.");
		}

		return new StoredPhoto(
				storageKey,
				extension.equals(".png") ? "image/png" : "image/jpeg",
				contents.length);
	}

	private Path resolveStoragePath(String storageKey) {
		Path path = uploadDirectory.resolve(storageKey).normalize();
		if (!path.startsWith(uploadDirectory)) {
			throw new ApiException(HttpStatus.NOT_FOUND, "photo_not_found", "The report photo was not found.");
		}
		return path;
	}

	private static String contentTypeFor(Path path) {
		return path.toString().endsWith(".png") ? "image/png" : "image/jpeg";
	}

	private static ApiException invalidPhoto() {
		return new ApiException(HttpStatus.BAD_REQUEST, "invalid_photo", "Choose a JPG or PNG image.");
	}

	private static String detectExtension(byte[] contents) {
		if (contents.length >= 8
				&& (contents[0] & 0xff) == 0x89
				&& contents[1] == 0x50
				&& contents[2] == 0x4e
				&& contents[3] == 0x47
				&& contents[4] == 0x0d
				&& contents[5] == 0x0a
				&& contents[6] == 0x1a
				&& contents[7] == 0x0a) {
			return ".png";
		}
		if (contents.length >= 3
				&& (contents[0] & 0xff) == 0xff
				&& (contents[1] & 0xff) == 0xd8
				&& (contents[2] & 0xff) == 0xff) {
			return ".jpg";
		}
		return null;
	}

	public record StoredPhoto(String storageKey, String contentType, long fileSize) {
	}

	public record StoredImage(byte[] content, String contentType) {
	}
}
