package in.shopsphere.configuration;

import in.shopsphere.service.impl.Identity;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.*;
import org.springframework.core.env.Environment;

@Configuration
public class Bootstrap {
  @Bean
  ApplicationRunner initialize(Identity identity, Environment env) {
    return args ->
        identity.init(
            env.getProperty("app.demo", Boolean.class, false),
            env.getProperty("DEMO_PASSWORD"),
            env.getProperty("ADMIN_PASSWORD"),
            env.getProperty("ADMIN_EMAIL", "admin@shopsphere.test"));
  }
}
