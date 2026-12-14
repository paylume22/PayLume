package com.workharbor.hr;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.Operation;
import io.swagger.v3.oas.models.PathItem;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.media.Content;
import io.swagger.v3.oas.models.media.MediaType;
import io.swagger.v3.oas.models.media.ObjectSchema;
import io.swagger.v3.oas.models.media.StringSchema;
import io.swagger.v3.oas.models.parameters.HeaderParameter;
import io.swagger.v3.oas.models.parameters.RequestBody;
import io.swagger.v3.oas.models.responses.ApiResponse;
import io.swagger.v3.oas.models.responses.ApiResponses;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.servers.Server;
import java.util.List;
import java.util.Set;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
class OpenApiConfig {
    private static final String SESSION = "session";
    private static final String BEARER = "bearer";
    private static final String CSRF_HEADER = "X-CSRF-TOKEN";
    private static final Set<String> PUBLIC_PATHS = Set.of("/api/health", "/api/csrf", "/api/login",
            "/api/register", "/api/registration/check", "/api/password/reset",
            "/api/auth/token", "/api/auth/refresh", "/api/auth/revoke");
    private static final Set<String> SESSION_ONLY = Set.of("/api/logout", "/api/password");
    private static final Set<PathItem.HttpMethod> WRITE_METHODS = Set.of(PathItem.HttpMethod.POST,
            PathItem.HttpMethod.PUT, PathItem.HttpMethod.PATCH, PathItem.HttpMethod.DELETE);

    @Bean
    OpenAPI workHarborOpenApi() {
        return new OpenAPI()
                .info(new Info().title("WorkHarbor HR API").version("1.0.0")
                        .description("Sign in using POST /api/login. Swagger UI uses the browser's session cookie "
                                + "and fetches CSRF tokens for session writes. When JWT is enabled, API clients can use "
                                + "POST /api/auth/token and send the access token using Bearer authorization."))
                .servers(List.of(new Server().url("/")))
                .components(new Components().addSecuritySchemes(SESSION, new SecurityScheme()
                        .type(SecurityScheme.Type.APIKEY).in(SecurityScheme.In.COOKIE).name("JSESSIONID"))
                        .addSecuritySchemes(BEARER, new SecurityScheme().type(SecurityScheme.Type.HTTP)
                                .scheme("bearer").bearerFormat("JWT")));
    }

    @Bean
    OpenApiCustomizer sessionDocumentation() {
        return api -> {
            // Spring Security handles these routes before MVC, so springdoc cannot discover them from controllers.
            api.path("/api/login", new PathItem().post(loginOperation()));
            api.path("/api/logout", new PathItem().post(new Operation().operationId("logout").addTagsItem("Session")
                    .summary("End the current session").responses(new ApiResponses()
                            .addApiResponse("204", new ApiResponse().description("Session ended")))));

            api.getPaths().forEach((path, item) -> item.readOperationsMap().forEach((method, operation) -> {
                boolean requiresSession = !PUBLIC_PATHS.contains(path);
                boolean requiresCsrf = WRITE_METHODS.contains(method) && !path.startsWith("/api/auth/");
                if (requiresSession) {
                    operation.addSecurityItem(new SecurityRequirement().addList(SESSION));
                    if (api.getPaths().containsKey("/api/auth/token") && !SESSION_ONLY.contains(path)) {
                        operation.addSecurityItem(new SecurityRequirement().addList(BEARER));
                    }
                    operation.getResponses().putIfAbsent("401", new ApiResponse().description("Sign in required"));
                }
                if (requiresCsrf) {
                    // Leave the Swagger input optional so Try it out reaches the interceptor that supplies the token.
                    operation.addParametersItem(new HeaderParameter().name(CSRF_HEADER)
                            .description("Required when using a browser session. Swagger UI supplies it automatically.")
                            .schema(new StringSchema()));
                }
                if (requiresSession || requiresCsrf) {
                    operation.getResponses().putIfAbsent("403",
                            new ApiResponse().description("Insufficient role permissions or invalid CSRF token"));
                }
            }));
        };
    }

    private Operation loginOperation() {
        var credentials = new ObjectSchema()
                .addProperty("email", new StringSchema().format("email"))
                .addProperty("password", new StringSchema().format("password"))
                .required(List.of("email", "password"));
        return new Operation().operationId("login").addTagsItem("Session").summary("Sign in")
                .requestBody(new RequestBody().required(true).content(new Content()
                        .addMediaType("application/x-www-form-urlencoded", new MediaType().schema(credentials))))
                .responses(new ApiResponses()
                        .addApiResponse("204", new ApiResponse().description("Signed in. The response sets the session cookie."))
                        .addApiResponse("401", new ApiResponse().description("Invalid credentials or unavailable account")));
    }
}
