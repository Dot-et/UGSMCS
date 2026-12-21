package et.edu.dbu.ugsmcs.shared.config;

import java.time.Clock;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class AppConfig {

    /** One clock for the whole application, so time can be fixed in unit tests. */
    @Bean
    public Clock clock() {
        return Clock.systemUTC();
    }
}