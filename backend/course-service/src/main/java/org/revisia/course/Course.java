package org.revisia.course;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "courses", indexes = @Index(name = "idx_course_teacher", columnList = "teacher_id"))
public class Course {
    @Id private String id;
    @Column(name = "teacher_id", nullable = false) private String teacherId;
    @Column(nullable = false, length = 200) private String title;
    @Column(nullable = false, length = 255) private String fileName;
    @Column(nullable = false, columnDefinition = "text") private String extractedText;
    @Column(name = "created_at", nullable = false) private Instant createdAt;
    protected Course() {}
    Course(String teacherId, String title, String extractedText) {
        this.id = UUID.randomUUID().toString();
        this.teacherId = teacherId;
        this.title = title;
        this.fileName = this.id + ".pdf";
        this.extractedText = extractedText;
        this.createdAt = Instant.now();
    }
    public String getId() { return id; }
    public String getTeacherId() { return teacherId; }
    public String getTitle() { return title; }
    public String getFileName() { return fileName; }
    public String getExtractedText() { return extractedText; }
    public Instant getCreatedAt() { return createdAt; }
}
