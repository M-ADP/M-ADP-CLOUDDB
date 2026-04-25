package madp.clouddb.global.configuration;

import org.springframework.boot.context.properties.ConfigurationPropertiesScan;
import org.springframework.context.annotation.Configuration;

@Configuration
@ConfigurationPropertiesScan(basePackages = "madp.clouddb.global.properties")
public class PropertiesConfiguration {
}
