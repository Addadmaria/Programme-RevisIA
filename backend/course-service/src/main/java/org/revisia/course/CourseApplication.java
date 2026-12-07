package org.revisia.course;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication(scanBasePackages = {"org.revisia.course", "org.revisia.common"})
public class CourseApplication {
    public static void main(String[] args) { SpringApplication.run(CourseApplication.class, args); }
}
