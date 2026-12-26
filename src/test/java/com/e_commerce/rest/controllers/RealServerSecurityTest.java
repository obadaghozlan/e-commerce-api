package com.e_commerce.rest.controllers;

import com.e_commerce.rest.TestContainerConfig;
import com.e_commerce.rest.repositories.UserRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Import;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Runs against a real embedded server with real JWTs.
 *
 * MockMvc tests cannot catch some security bugs, because MockMvc never does the
 * internal forward to /error that a real server does after sendError(403).
 * Without "/error" in permitAll, that forward runs without the JWT and a logged-in
 * user gets 401 instead of 403. This test fails if that comes back.
 */
@Import(TestContainerConfig.class)
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
public class RealServerSecurityTest {

    private static final String USERNAME = "realserveruser";
    private static final String PASSWORD = "password1234";

    @LocalServerPort
    private int port;

    @Autowired
    private UserRepository userRepository;

    private final HttpClient client = HttpClient.newHttpClient();
    private String token;

    @BeforeEach
    void registerAndLogIn() throws Exception {
        String credentials = "{\"username\":\"" + USERNAME + "\",\"password\":\"" + PASSWORD + "\"}";
        post("/api/auth/register",
                "{\"name\":\"Real\",\"email\":\"real@example.com\",\"lastName\":\"Server\",\"username\":\"" + USERNAME + "\",\"password\":\"" + PASSWORD + "\"}",
                null);

        HttpResponse<String> login = post("/api/auth/login", credentials, null);
        assertEquals(200, login.statusCode());
        token = login.body().replaceAll(".*\"token\"\\s*:\\s*\"([^\"]+)\".*", "$1");
    }

    @AfterEach
    void removeUser() {
        userRepository.findUserByUsername(USERNAME).ifPresent(userRepository::delete);
    }

    @Test
    void loggedInUser_shouldGetForbidden_notUnauthorized_onAdminEndpoint() throws Exception {
        HttpResponse<String> response = post("/api/product/products",
                "{\"productName\":\"Bottle\",\"productPrice\":10.0,\"stockQuantity\":5}", token);

        assertEquals(403, response.statusCode());
    }

    @Test
    void loggedInUser_shouldBeAllowed_onUserEndpoint() throws Exception {
        HttpResponse<String> response = client.send(
                HttpRequest.newBuilder(url("/api/product/products"))
                        .header("Authorization", "Bearer " + token)
                        .GET().build(),
                HttpResponse.BodyHandlers.ofString());

        assertEquals(200, response.statusCode());
    }

    @Test
    void requestWithoutToken_shouldStillBeUnauthorized() throws Exception {
        HttpResponse<String> response = post("/api/product/products",
                "{\"productName\":\"Bottle\",\"productPrice\":10.0,\"stockQuantity\":5}", null);

        assertEquals(401, response.statusCode());
    }

    private HttpResponse<String> post(String path, String json, String bearer) throws Exception {
        HttpRequest.Builder request = HttpRequest.newBuilder(url(path))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(json));
        if (bearer != null) {
            request.header("Authorization", "Bearer " + bearer);
        }
        return client.send(request.build(), HttpResponse.BodyHandlers.ofString());
    }

    private URI url(String path) {
        return URI.create("http://localhost:" + port + path);
    }
}
