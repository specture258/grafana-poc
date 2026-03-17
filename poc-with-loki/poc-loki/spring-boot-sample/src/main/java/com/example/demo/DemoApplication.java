package com.example.demo;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@SpringBootApplication
@RestController
public class DemoApplication {

    private final Counter helloCounter;

    public DemoApplication(MeterRegistry registry) {
        this.helloCounter = Counter.builder("api.hello.requests.total")
                .description("Total number of /hello requests")
                .register(registry);
    }

    public static void main(String[] args) {
        SpringApplication.run(DemoApplication.class, args);
    }

    @GetMapping("/hello")
    public String hello() {
        helloCounter.increment();
        return "Hello from Spring Boot! (check /actuator/prometheus)";
    }

    @GetMapping("/health-check")
    public String healthCheck() {
        return "OK";
    }
}
