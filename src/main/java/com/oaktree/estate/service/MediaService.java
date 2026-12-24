package com.oaktree.estate.service;

import com.oaktree.estate.common.ApiException;
import com.oaktree.estate.common.SlugUtils;
import com.oaktree.estate.domain.MediaFile;
import com.oaktree.estate.domain.MediaFolder;
import com.oaktree.estate.dto.MediaFileDto;
import com.oaktree.estate.dto.MediaFolderDto;
import com.oaktree.estate.dto.MediaLibraryDto;
import com.oaktree.estate.repository.MediaFileRepository;
import com.oaktree.estate.repository.MediaFolderRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Stream;

@Service
public class MediaService {

    private static final Set<String> ALLOWED_EXTENSIONS = Set.of(
            "jpg", "jpeg", "png", "gif", "webp", "avif", "svg",
            "pdf", "doc", "docx", "xls", "xlsx", "csv", "txt", "zip"
    );
    private static final long MAX_FILE_BYTES = 20L * 1024 * 1024;

    private final MediaFolderRepository folderRepository;
    private final MediaFileRepository fileRepository;
    private final ActivityLogService activityLog;
    private final Path root;

    public MediaService(MediaFolderRepository folderRepository,
                        MediaFileRepository fileRepository,
                        ActivityLogService activityLog,
                        @Value("${app.upload-dir:./uploads}") String uploadDir) {
        this.folderRepository = folderRepository;
        this.fileRepository = fileRepository;
        this.activityLog = activityLog;
        this.root = Paths.get(uploadDir).toAbsolutePath().normalize();
        try {
            Files.createDirectories(root);
        } catch (IOException e) {
            throw new IllegalStateException("Unable to create upload directory " + root, e);
        }
    }

    public Path root() {
        return root;
    }

    private static boolean hasText(String value) {
        return value != null && !value.isBlank();
    }

    private MediaFolderDto toFolderDto(MediaFolder folder) {
        return new MediaFolderDto(
                folder.getId(),
                folder.getName(),
                folder.getSlug(),
                fileRepository.countByFolderId(folder.getId()),
                folder.getCreatedAt() == null ? null : folder.getCreatedAt().toString()
        );
    }

    private MediaFileDto toFileDto(MediaFile file) {
        return new MediaFileDto(
                file.getId(),
                file.getName(),
                file.getOriginalName(),
                file.getUrl(),
                file.getMimeType(),
                file.getExtension(),
                file.getSize(),
                file.getFolder() != null ? file.getFolder().getId() : null,
                file.getFolder() != null ? file.getFolder().getName() : null,
                file.getCreatedAt() == null ? null : file.getCreatedAt().toString(),
                file.getUpdatedAt() == null ? null : file.getUpdatedAt().toString()
        );
    }

    private MediaFolder requireFolder(Long id) {
        return folderRepository.findById(id)
                .orElseThrow(() -> ApiException.notFound("Folder not found."));
    }

    private MediaFile requireFile(Long id) {
        return fileRepository.findById(id)
                .orElseThrow(() -> ApiException.notFound("File not found."));
    }

    @Transactional(readOnly = true)
    public MediaLibraryDto library(Long folderId, String search, String type) {
        List<MediaFolderDto> folders = folderRepository.findAllByOrderByNameAsc().stream()
                .map(this::toFolderDto)
                .toList();

        List<MediaFile> source = folderId == null
                ? fileRepository.findAllByOrderByCreatedAtDesc()
                : fileRepository.findByFolderIdOrderByCreatedAtDesc(folderId);

        String needle = hasText(search) ? search.trim().toLowerCase(Locale.ROOT) : "";
        String kind = hasText(type) ? type.trim().toLowerCase(Locale.ROOT) : "all";

        List<MediaFileDto> files = source.stream()
                .filter(file -> needle.isEmpty() || matches(file, needle))
                .filter(file -> kind.equals("all") || matchesType(file, kind))
                .map(this::toFileDto)
                .toList();

        return new MediaLibraryDto(folders, files, fileRepository.count(), folderRepository.count());
    }

    private boolean matches(MediaFile file, String needle) {
        String name = file.getName() == null ? "" : file.getName().toLowerCase(Locale.ROOT);
        String original = file.getOriginalName() == null ? "" : file.getOriginalName().toLowerCase(Locale.ROOT);
        return name.contains(needle) || original.contains(needle);
    }

    private boolean matchesType(MediaFile file, String kind) {
        boolean image = file.getMimeType() != null && file.getMimeType().toLowerCase(Locale.ROOT).startsWith("image/");
        if (kind.equals("image") || kind.equals("images")) {
            return image;
        }
        if (kind.equals("document") || kind.equals("documents") || kind.equals("file") || kind.equals("files")) {
            return !image;
        }
        return true;
    }

    @Transactional(readOnly = true)
    public List<MediaFileDto> allFiles(String search) {
        String needle = hasText(search) ? search.trim().toLowerCase(Locale.ROOT) : "";
        return fileRepository.findAllByOrderByCreatedAtDesc().stream()
                .filter(file -> needle.isEmpty() || matches(file, needle))
                .map(this::toFileDto)
                .toList();
    }

    private record StoredMeta(String name, String storedName, String originalName, String url,
                              String mimeType, String extension, long size) {
    }

    private StoredMeta write(MultipartFile file, MediaFolder folder) {
        if (file == null || file.isEmpty()) {
            throw ApiException.badRequest("The uploaded file is empty.");
        }
        if (file.getSize() > MAX_FILE_BYTES) {
            throw ApiException.badRequest("Files must be 20 MB or smaller.");
        }
        String rawName = file.getOriginalFilename() == null ? "file" : file.getOriginalFilename();
        String original = rawName.replace('\\', '/');
        original = original.substring(original.lastIndexOf('/') + 1);
        if (original.isBlank()) {
            original = "file";
        }
        String ext = extensionOf(original);
        if (!ALLOWED_EXTENSIONS.contains(ext)) {
            throw ApiException.badRequest("Unsupported file type. Allowed: images, PDF, Office documents, CSV, TXT and ZIP.");
        }
        String baseName = original.contains(".") ? original.substring(0, original.lastIndexOf('.')) : original;
        if (baseName.isBlank()) {
            baseName = "file";
        }
        String cleanBase = SlugUtils.slugify(baseName);
        if (cleanBase.isBlank()) {
            cleanBase = "file";
        }
        if (cleanBase.length() > 60) {
            cleanBase = cleanBase.substring(0, 60);
        }
        String storedName = UUID.randomUUID().toString().replace("-", "").substring(0, 10) + "-" + cleanBase + "." + ext;
        Path dir = folder == null ? root : root.resolve(folder.getSlug()).normalize();
        if (!dir.startsWith(root)) {
            throw ApiException.badRequest("Invalid folder.");
        }
        try {
            Files.createDirectories(dir);
            Path target = dir.resolve(storedName).normalize();
            if (!target.startsWith(root)) {
                throw ApiException.badRequest("Invalid file name.");
            }
            try (InputStream in = file.getInputStream()) {
                Files.copy(in, target, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException e) {
            throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "Unable to store the uploaded file.");
        }
        String url = "/uploads/" + (folder == null ? "" : folder.getSlug() + "/") + storedName;
        String mime = file.getContentType();
        if (!hasText(mime) || mime.equalsIgnoreCase("application/octet-stream")) {
            mime = guessMime(ext);
        }
        return new StoredMeta(baseName.trim(), storedName, original, url, mime, ext, file.getSize());
    }

    private static String extensionOf(String filename) {
        int dot = filename.lastIndexOf('.');
        if (dot < 0 || dot == filename.length() - 1) {
            return "";
        }
        return filename.substring(dot + 1).toLowerCase(Locale.ROOT);
    }

    private static String guessMime(String ext) {
        return switch (ext) {
            case "jpg", "jpeg" -> "image/jpeg";
            case "png" -> "image/png";
            case "gif" -> "image/gif";
            case "webp" -> "image/webp";
            case "avif" -> "image/avif";
            case "svg" -> "image/svg+xml";
            case "pdf" -> "application/pdf";
            case "doc" -> "application/msword";
            case "docx" -> "application/vnd.openxmlformats-officedocument.wordprocessingml.document";
            case "xls" -> "application/vnd.ms-excel";
            case "xlsx" -> "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet";
            case "csv" -> "text/csv";
            case "txt" -> "text/plain";
            case "zip" -> "application/zip";
            default -> "application/octet-stream";
        };
    }

    private MediaFileDto persist(StoredMeta meta, MediaFolder folder) {
        MediaFile entity = MediaFile.builder()
                .name(meta.name())
                .storedName(meta.storedName())
                .originalName(meta.originalName())
                .url(meta.url())
                .mimeType(meta.mimeType())
                .extension(meta.extension())
                .size(meta.size())
                .folder(folder)
                .build();
        return toFileDto(fileRepository.save(entity));
    }

    @Transactional
    public List<MediaFileDto> upload(List<MultipartFile> files, Long folderId, String defaultFolderSlug) {
        if (files == null || files.isEmpty()) {
            throw ApiException.badRequest("Choose at least one file to upload.");
        }
        MediaFolder folder;
        if (folderId != null) {
            folder = requireFolder(folderId);
        } else if (hasText(defaultFolderSlug)) {
            folder = folderRepository.findBySlug(defaultFolderSlug.trim()).orElse(null);
        } else {
            folder = null;
        }
        List<MediaFileDto> saved = new ArrayList<>();
        for (MultipartFile file : files) {
            StoredMeta meta = write(file, folder);
            saved.add(persist(meta, folder));
        }
        activityLog.log("media.uploaded", "Uploaded " + saved.size() + " file" + (saved.size() == 1 ? "" : "s")
                + (folder != null ? " to \"" + folder.getName() + "\"" : " to the media root"));
        return saved;
    }

    private void deleteFromDisk(MediaFile file) {
        String url = file.getUrl();
        if (url == null || !url.startsWith("/uploads/")) {
            return;
        }
        Path target = root.resolve(url.substring("/uploads/".length())).normalize();
        if (!target.startsWith(root)) {
            return;
        }
        try {
            Files.deleteIfExists(target);
        } catch (IOException ignored) {
            /* the database record is still removed even if the file is locked */
        }
    }

    @Transactional
    public MediaFileDto replace(Long id, MultipartFile file) {
        MediaFile existing = requireFile(id);
        if (file == null || file.isEmpty()) {
            throw ApiException.badRequest("The uploaded file is empty.");
        }
        if (file.getSize() > MAX_FILE_BYTES) {
            throw ApiException.badRequest("Files must be 20 MB or smaller.");
        }
        String rawName = file.getOriginalFilename() == null ? "file" : file.getOriginalFilename();
        String original = rawName.replace('\\', '/');
        original = original.substring(original.lastIndexOf('/') + 1);
        if (original.isBlank()) {
            original = "file";
        }
        String ext = extensionOf(original);
        if (!ALLOWED_EXTENSIONS.contains(ext)) {
            throw ApiException.badRequest("Unsupported file type. Allowed: images, PDF, Office documents, CSV, TXT and ZIP.");
        }
        Path target = resolveStoredPath(existing);
        try {
            Files.createDirectories(target.getParent());
            try (InputStream in = file.getInputStream()) {
                Files.copy(in, target, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException e) {
            throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "Unable to store the uploaded file.");
        }
        String baseName = original.contains(".") ? original.substring(0, original.lastIndexOf('.')) : original;
        String mime = file.getContentType();
        if (!hasText(mime) || mime.equalsIgnoreCase("application/octet-stream")) {
            mime = guessMime(existing.getExtension() == null || existing.getExtension().isBlank() ? ext : existing.getExtension());
        }
        // Keep storedName, url and extension so listings and pages referencing this file stay valid.
        existing.setName(baseName.isBlank() ? "file" : baseName.trim());
        existing.setOriginalName(original);
        existing.setMimeType(mime);
        existing.setSize(file.getSize());
        com.oaktree.estate.common.AuditContext.touch(existing);
        MediaFile saved = fileRepository.save(existing);
        activityLog.log("media.updated", "Replaced \"" + saved.getName() + "." + saved.getExtension() + "\"");
        return toFileDto(saved);
    }

    private Path resolveStoredPath(MediaFile file) {
        String url = file.getUrl();
        if (url == null || !url.startsWith("/uploads/")) {
            throw ApiException.badRequest("This file cannot be replaced.");
        }
        Path target = root.resolve(url.substring("/uploads/".length())).normalize();
        if (!target.startsWith(root)) {
            throw ApiException.badRequest("Invalid file path.");
        }
        return target;
    }

    @Transactional
    public MediaFolderDto createFolder(String rawName) {
        String name = rawName == null ? "" : rawName.trim();
        if (name.isEmpty()) {
            throw ApiException.badRequest("Folder name is required.");
        }
        if (folderRepository.existsByNameIgnoreCase(name)) {
            throw ApiException.conflict("A folder with that name already exists.");
        }
        String base = SlugUtils.slugify(name);
        if (base.isBlank()) {
            base = "folder";
        }
        String slug = base;
        int suffix = 2;
        while (folderRepository.existsBySlug(slug)) {
            slug = base + "-" + suffix++;
        }
        MediaFolder folder = folderRepository.save(MediaFolder.builder()
                .name(name)
                .slug(slug)
                .build());
        activityLog.log("media.folder.created", "Created folder \"" + name + "\"");
        return toFolderDto(folder);
    }

    @Transactional
    public void deleteFolder(Long id) {
        MediaFolder folder = requireFolder(id);
        List<MediaFile> files = fileRepository.findByFolderIdOrderByCreatedAtDesc(id);
        for (MediaFile file : files) {
            deleteFromDisk(file);
        }
        fileRepository.deleteAll(files);
        folderRepository.delete(folder);
        try {
            Files.deleteIfExists(root.resolve(folder.getSlug()));
        } catch (IOException ignored) {
            /* folder directory may already be empty or locked */
        }
        activityLog.log("media.folder.deleted", "Deleted folder \"" + folder.getName() + "\" and " + files.size() + " file(s)");
    }

    @Transactional
    public void deleteFile(Long id) {
        MediaFile file = requireFile(id);
        deleteFromDisk(file);
        fileRepository.delete(file);
        activityLog.log("media.deleted", "Deleted file \"" + file.getOriginalName() + "\"");
    }

    public long storageBytes() {
        if (!Files.isDirectory(root)) {
            return 0;
        }
        try (Stream<Path> paths = Files.walk(root)) {
            return paths.filter(Files::isRegularFile).mapToLong(path -> {
                try {
                    return Files.size(path);
                } catch (IOException e) {
                    return 0L;
                }
            }).sum();
        } catch (IOException e) {
            return 0L;
        }
    }
}
