package kz.libratrack;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class LibraTrackApplication {

    public static void main(String[] args) {
        SpringApplication.run(LibraTrackApplication.class, args);
    }
}
