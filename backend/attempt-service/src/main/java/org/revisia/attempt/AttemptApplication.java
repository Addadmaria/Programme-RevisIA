package org.revisia.attempt;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication(scanBasePackages = {"org.revisia.attempt", "org.revisia.common"})
public class AttemptApplication {
    public static void main(String[] args) {
        SpringApplication.run(AttemptApplication.class, args);
    }
}
