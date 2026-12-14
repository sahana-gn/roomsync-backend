package com.roomsync.auth.controller;

import com.jayway.jsonpath.JsonPath;
import com.roomsync.auth.dto.SignupRequest;
import com.roomsync.auth.repository.UserRepository;
import com.roomsync.auth.service.SignupService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import tools.jackson.databind.json.JsonMapper;

import java.net.CookieManager;
import java.net.CookiePolicy;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class HttpSessionApiTest {

    private static final String PASSWORD = "RoomSync HTTP test passphrase!";

    @Value("${local.server.port}")
    private int port;

    @Autowired
    private SignupService signupService;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private JsonMapper jsonMapper;

    private UUID userId;
    private String email;

    @BeforeEach
    void createAccount() {
        email = "http-session-" + UUID.randomUUID() + "@example.test";
        userId = signupService.signup(new SignupRequest(email, PASSWORD)).id();
    }

    @AfterEach
    void removeAccount() {
        if (userId != null) {
            userRepository.deleteById(userId);
        }
    }

    @Test
    void rejectsTokenWithoutItsSessionCookie() throws Exception {
        try (HttpClient withCookies = client(new CookieManager(null, CookiePolicy.ACCEPT_ALL));
             HttpClient withoutCookies = HttpClient.newHttpClient()) {
            Csrf csrf = csrf(withCookies);

            var response = send(withoutCookies, "POST", "/api/v1/auth/login", credentials(PASSWORD), csrf);

            assertThat(response.statusCode()).isEqualTo(403);
            assertThat(field(response, "$.code")).isEqualTo("CSRF_SESSION_REQUIRED");
        }
    }

    @Test
    void rejectsTokenFromAnotherSession() throws Exception {
        try (HttpClient first = client(new CookieManager(null, CookiePolicy.ACCEPT_ALL));
             HttpClient second = client(new CookieManager(null, CookiePolicy.ACCEPT_ALL))) {
            Csrf firstToken = csrf(first);
            csrf(second);

            var response = send(second, "POST", "/api/v1/auth/login", credentials(PASSWORD), firstToken);

            assertThat(response.statusCode()).isEqualTo(403);
            assertThat(field(response, "$.code")).isEqualTo("CSRF_TOKEN_INVALID");
        }
    }

    @Test
    void rejectsHeaderNamePlacedInQueryParameters() throws Exception {
        try (HttpClient client = client(new CookieManager(null, CookiePolicy.ACCEPT_ALL))) {
            Csrf csrf = csrf(client);
            String query = URLEncoder.encode(csrf.token(), StandardCharsets.UTF_8);

            var response = send(client, "POST", "/api/v1/auth/login?X-CSRF-TOKEN=" + query,
                    credentials(PASSWORD), null);

            assertThat(response.statusCode()).isEqualTo(403);
            assertThat(field(response, "$.code")).isEqualTo("CSRF_TOKEN_REQUIRED");
        }
    }

    @Test
    void returnsCredentialErrorWhenCsrfAndCookieAreValid() throws Exception {
        try (HttpClient client = client(new CookieManager(null, CookiePolicy.ACCEPT_ALL))) {
            Csrf csrf = csrf(client);

            var response = send(client, "POST", "/api/v1/auth/login",
                    credentials("An incorrect HTTP test passphrase!"), csrf);

            assertThat(response.statusCode()).isEqualTo(401);
            assertThat(field(response, "$.code")).isEqualTo("INVALID_CREDENTIALS");
        }
    }

    @Test
    void realCookiesSupportLoginProfilePersistenceAndLogout() throws Exception {
        CookieManager cookies = new CookieManager(null, CookiePolicy.ACCEPT_ALL);
        try (HttpClient client = client(cookies)) {
            Csrf beforeLogin = csrf(client);
            String originalSessionId = sessionId(cookies);

            var login = send(client, "POST", "/api/v1/auth/login", credentials(PASSWORD), beforeLogin);
            assertThat(login.statusCode()).isEqualTo(200);
            assertThat(sessionId(cookies)).isNotEqualTo(originalSessionId);

            var currentUser = send(client, "GET", "/api/v1/auth/me", null, null);
            assertThat(currentUser.statusCode()).isEqualTo(200);
            assertThat(field(currentUser, "$.id")).isEqualTo(userId.toString());

            var missingProfile = send(client, "GET", "/api/v1/profile/me", null, null);
            assertThat(missingProfile.statusCode()).isEqualTo(404);
            assertThat(field(missingProfile, "$.code")).isEqualTo("PROFILE_NOT_FOUND");

            String profile = jsonMapper.writeValueAsString(Map.of(
                    "displayName", "HTTP Test Profile", "searchIntent", "NEED_ROOM"));

            var staleToken = send(client, "PUT", "/api/v1/profile/me", profile, beforeLogin);
            assertThat(staleToken.statusCode()).isEqualTo(403);
            assertThat(field(staleToken, "$.code")).isEqualTo("CSRF_TOKEN_INVALID");

            var missingToken = send(client, "PUT", "/api/v1/profile/me", profile, null);
            assertThat(missingToken.statusCode()).isEqualTo(403);
            assertThat(field(missingToken, "$.code")).isEqualTo("CSRF_TOKEN_REQUIRED");

            Csrf afterLogin = csrf(client);
            var saved = send(client, "PUT", "/api/v1/profile/me", profile, afterLogin);
            assertThat(saved.statusCode()).isEqualTo(200);
            assertThat(field(saved, "$.userId")).isEqualTo(userId.toString());
            assertThat(field(saved, "$.searchStatus")).isEqualTo("PAUSED");

            var reloaded = send(client, "GET", "/api/v1/profile/me", null, null);
            assertThat(reloaded.statusCode()).isEqualTo(200);
            assertThat(field(reloaded, "$.displayName")).isEqualTo("HTTP Test Profile");

            assertThat(send(client, "POST", "/api/v1/auth/logout", null, afterLogin).statusCode())
                    .isEqualTo(204);
            assertThat(send(client, "GET", "/api/v1/auth/me", null, null).statusCode())
                    .isEqualTo(401);
        }
    }

    private HttpClient client(CookieManager cookies) {
        return HttpClient.newBuilder().cookieHandler(cookies)
                .connectTimeout(Duration.ofSeconds(5)).build();
    }

    private Csrf csrf(HttpClient client) throws Exception {
        var response = send(client, "GET", "/api/v1/auth/csrf", null, null);
        assertThat(response.statusCode()).isEqualTo(200);
        return new Csrf(field(response, "$.headerName"), field(response, "$.token"));
    }

    private String credentials(String password) {
        return jsonMapper.writeValueAsString(Map.of("email", email, "password", password));
    }

    private HttpResponse<String> send(HttpClient client, String method, String path,
                                      String body, Csrf csrf) throws Exception {
        var request = HttpRequest.newBuilder(URI.create("http://localhost:" + port + path))
                .timeout(Duration.ofSeconds(15)).header("Accept", "application/json");
        if (csrf != null) {
            request.header(csrf.headerName(), csrf.token());
        }
        if (body != null) {
            request.header("Content-Type", "application/json");
        }
        return client.send(request.method(method, body == null
                        ? HttpRequest.BodyPublishers.noBody()
                        : HttpRequest.BodyPublishers.ofString(body)).build(),
                HttpResponse.BodyHandlers.ofString());
    }

    private static String field(HttpResponse<String> response, String path) {
        return JsonPath.read(response.body(), path);
    }

    private static String sessionId(CookieManager cookies) {
        return cookies.getCookieStore().getCookies().stream()
                .filter(cookie -> "JSESSIONID".equals(cookie.getName()))
                .findFirst().orElseThrow().getValue();
    }

    private record Csrf(String headerName, String token) {
    }
}
