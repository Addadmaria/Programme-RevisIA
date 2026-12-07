package org.revisia.course;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;
import java.io.IOException;
import java.nio.file.*;
import java.time.Instant;
import java.util.List;

@Service
public class CourseService {
    private final CourseRepository repository;
    private final PdfTextExtractor extractor;
    private final Path uploadDirectory;
    public CourseService(CourseRepository repository, PdfTextExtractor extractor,
                         @Value("${app.upload-dir:./data/courses}") String uploadDirectory) {
        this.repository = repository;
        this.extractor = extractor;
        this.uploadDirectory = Path.of(uploadDirectory).toAbsolutePath().normalize();
    }
    public Summary upload(String teacherId, String title, MultipartFile file) {
        if (title == null || title.isBlank() || title.strip().length() > 200) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Le titre doit contenir entre 1 et 200 caractères.");
        }
        if (file == null || file.isEmpty() || file.getSize() > PdfTextExtractor.MAX_BYTES) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Choisissez un PDF non vide de 10 Mo maximum.");
        }
        final byte[] bytes;
        try { bytes = file.getBytes(); }
        catch (IOException exception) { throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Impossible de lire le fichier envoyé."); }
        String text = extractor.extract(bytes);
        Course course = new Course(teacherId, title.strip(), text);
        Path target = uploadDirectory.resolve(course.getFileName());
        try {
            Files.createDirectories(uploadDirectory);
            Files.write(target, bytes, StandardOpenOption.CREATE_NEW);
        } catch (IOException exception) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Le stockage du cours est temporairement indisponible.");
        }
        try { return summary(repository.saveAndFlush(course)); }
        catch (RuntimeException exception) {
            try { Files.deleteIfExists(target); } catch (IOException ignored) { /* Orphan can be cleaned by maintenance. */ }
            throw exception;
        }
    }
    @Transactional(readOnly = true)
    public List<Summary> list(String teacherId) {
        return repository.findByTeacherIdOrderByCreatedAtDesc(teacherId).stream().map(CourseService::summary).toList();
    }
    @Transactional(readOnly = true)
    public CourseContent content(String id) {
        Course course = repository.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Cours introuvable."));
        return new CourseContent(course.getId(), course.getTitle(), course.getTeacherId(), course.getExtractedText());
    }
    static Summary summary(Course course) { return new Summary(course.getId(), course.getTitle(), course.getTeacherId(), course.getCreatedAt(), course.getFileName()); }
    public record Summary(String id, String title, String teacherId, Instant createdAt, String fileName) {}
    public record CourseContent(String id, String title, String teacherId, String text) {}
}
