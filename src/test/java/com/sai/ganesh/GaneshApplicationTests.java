package com.sai.ganesh;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class GaneshApplicationTests {

	@LocalServerPort
	private int port;

	@Test
	void contextLoads() {
	}

	@Test
	void servesSwaggerUiYamlAndDocumentsAllControllerRoutes() throws Exception {
		HttpClient client = HttpClient.newBuilder().followRedirects(HttpClient.Redirect.NORMAL).build();
		HttpResponse<String> ui = client.send(request("/swagger-ui.html"),
				HttpResponse.BodyHandlers.ofString());
		assertEquals(200, ui.statusCode());

		HttpResponse<String> yaml = client.send(request("/docs/swagger.yml"), HttpResponse.BodyHandlers.ofString());
		assertEquals(200, yaml.statusCode());
		assertTrue(yaml.body().contains("openapi: 3.0.3"));

		HttpResponse<String> apiDocs = client.send(request("/v3/api-docs"),
				HttpResponse.BodyHandlers.ofString());
		assertEquals(200, apiDocs.statusCode());
		for (String path : new String[] {
				"/api/links", "/api/links/{shortCode}", "/{shortCode}",
				"/signin", "/users/{username}", "/login", "/api/protected"
		}) {
			assertTrue(apiDocs.body().contains(path), "OpenAPI document must include " + path);
		}
	}

	private HttpRequest request(String path) {
		return HttpRequest.newBuilder(URI.create("http://localhost:" + port + path))
				.GET()
				.build();
	}

}
