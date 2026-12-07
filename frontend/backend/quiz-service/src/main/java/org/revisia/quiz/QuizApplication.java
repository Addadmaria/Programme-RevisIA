package org.revisia.quiz;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@EnableScheduling
@SpringBootApplication(scanBasePackages = {"org.revisia.quiz", "org.revisia.common"})
public class QuizApplication {
    public static void main(String[] args) { SpringApplication.run(QuizApplication.class, args); }
}
