package in.shopsphere.configuration;

import io.swagger.v3.oas.models.media.StringSchema;
import io.swagger.v3.oas.models.parameters.Parameter;
import org.springdoc.core.customizers.OperationCustomizer;
import org.springframework.context.annotation.*;

@Configuration
public class Docs {
  @Bean
  OperationCustomizer shopHeader() {
    return (op, handler) -> {
      op.addParametersItem(
          new Parameter()
              .in("header")
              .name("X-Shop")
              .description("Required for writes")
              .example("1")
              .schema(new StringSchema()._default("1")));
      return op;
    };
  }
}
