package gr.aueb.cf.hireflow.core;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;
import java.time.ZoneId;

@Configuration
public class ClockConfig {
    public static final ZoneId ZONE = ZoneId.of("Europe/Athens");

    @Bean
    public Clock clock() {
        return Clock.system(ZONE);
    }
}
