package org.revisia.ai;

import com.google.gson.*;
import com.sun.net.httpserver.HttpServer;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.*;
import org.revisia.proto.*;
import static org.junit.jupiter.api.Assertions.*;

/** Vérifie le contrat HTTP avec un serveur local contrôlé, sans simuler un résultat de modèle réel. */
class OllamaGeneratorTest {
    private HttpServer server;
    private final Gson gson = new Gson();
    @AfterEach void stop() { if (server != null) server.stop(0); }

    @Test void sendsJsonSchemaAndMapsTheStructuredModelReply() throws Exception {
        var received = new AtomicReference<JsonObject>();
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/api/chat", exchange -> {
            received.set(JsonParser.parseString(new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8)).getAsJsonObject());
            var questions = new JsonArray();
            for (var q : FixtureGenerator.generate(5).getQuestionsList()) {
                var item = new JsonObject(); item.addProperty("prompt", q.getPrompt());
                item.add("options", gson.toJsonTree(q.getOptionsList()));
                item.addProperty("correctIndex", q.getCorrectIndex()); item.addProperty("explanation", q.getExplanation());
                questions.add(item);
            }
            var content = new JsonObject(); content.add("questions", questions);
            byte[] bytes = gson.toJson(Map.of("message", Map.of("content", gson.toJson(content)))).getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(200, bytes.length); exchange.getResponseBody().write(bytes); exchange.close();
        });
        server.start();
        var generator = new OllamaGenerator("http://127.0.0.1:" + server.getAddress().getPort(), "test-model");
        var reply = generator.generate(GenerateRequest.newBuilder().setCourseText("Cours HTTP et API")
                .setDifficulty("EASY").setQuestionCount(5).build());
        assertEquals(5, reply.getQuestionsCount());
        assertEquals("OLLAMA / test-model", reply.getSource());
        assertFalse(received.get().get("stream").getAsBoolean());
        assertEquals(5, received.get().getAsJsonObject("format").getAsJsonObject("properties")
                .getAsJsonObject("questions").get("minItems").getAsInt());
        assertTrue(received.get().getAsJsonArray("messages").get(1).getAsJsonObject().get("content").getAsString().contains("Cours HTTP et API"));
    }
    @Test void surfacesAnUnavailableModelInsteadOfInventingQuestions() throws Exception {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/api/chat", exchange -> { exchange.sendResponseHeaders(503, -1); exchange.close(); });
        server.start();
        var generator = new OllamaGenerator("http://127.0.0.1:" + server.getAddress().getPort(), "absent-model");
        var request = GenerateRequest.newBuilder().setCourseText("Cours HTTP").setDifficulty("EASY").setQuestionCount(5).build();
        var error = assertThrows(IllegalStateException.class, () -> generator.generate(request));
        assertTrue(error.getMessage().contains("503"));
    }
}
