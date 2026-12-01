package com.datastraw.rosteriq.config;

import com.datastraw.rosteriq.dto.ApiError;
import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.security.*;
import io.swagger.v3.core.converter.ModelConverters;
import io.swagger.v3.oas.models.media.*;
import io.swagger.v3.oas.models.responses.ApiResponse;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springframework.context.annotation.*;

@Configuration
@OpenAPIDefinition(security = @SecurityRequirement(name = "bearer"))
@SecurityScheme(name = "bearer", type = SecuritySchemeType.HTTP, scheme = "bearer", bearerFormat = "JWT")
public class OpenApiConfig {
    @Bean
    OpenApiCustomizer errors() {
        return api -> {
            var model = ModelConverters.getInstance().readAllAsResolvedSchema(ApiError.class);
            model.referencedSchemas.forEach(api.getComponents()::addSchemas);
            var content = new Content().addMediaType("application/json", new MediaType().schema(model.schema));
            api.getPaths().values().forEach(path -> path.readOperations().forEach(operation -> {
                for (int code : new int[]{400, 401, 403, 404, 409}) {
                    var description = org.springframework.http.HttpStatus.valueOf(code).getReasonPhrase();
                    operation.getResponses().addApiResponse(String.valueOf(code),
                            new ApiResponse().description(description).content(content));
                }
            }));
        };
    }
}
