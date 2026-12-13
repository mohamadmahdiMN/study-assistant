package com.studyield.backend.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.assertj.core.api.Assertions.*;

class AiGatewayTest {
    @Test
    void singleQuestionIsNotAnArrayOfChoices() throws Exception {
        var service = gateway(200, "");
        var question = service.parseJson("{\"question\":\"2+2?\",\"options\":[\"3\",\"4\"]}");
        assertThat(service.asArray(question).size()).isEqualTo(1);
        assertThat(service.asArray(question).get(0)).isEqualTo(question);
    }

    @SuppressWarnings("unchecked")
    private OpenRouterAiService gateway(int status, String body) throws Exception {
        var service = new OpenRouterAiService("test-key", "openai/gpt-oss-120b", "", "openrouter/free", new ObjectMapper());
        HttpClient client = mock(HttpClient.class);
        HttpResponse<String> response = mock(HttpResponse.class);
        when(response.statusCode()).thenReturn(status);
        when(response.body()).thenReturn(body);
        when(client.send(any(HttpRequest.class), any(HttpResponse.BodyHandler.class))).thenReturn(response);
        ReflectionTestUtils.setField(service, "httpClient", client);
        return service;
    }

    @Test
    void configuredProviderFailureDoesNotBecomeSampleStudyContent() throws Exception {
        var service = gateway(401, "{\"error\":\"Invalid key\"}");
        assertThatThrownBy(() -> service.chat("Tutor", "Explain photosynthesis"))
                .isInstanceOf(ResponseStatusException.class)
                .extracting(error -> ((ResponseStatusException) error).getStatusCode().value()).isEqualTo(503);
    }

    @Test
    void providerQuotaIsReportedAs429() throws Exception {
        var service = gateway(429, "{\"error\":\"Quota reached\"}");
        assertThatThrownBy(() -> service.chat("Tutor", "Explain photosynthesis"))
                .isInstanceOf(ResponseStatusException.class)
                .extracting(error -> ((ResponseStatusException) error).getStatusCode().value()).isEqualTo(429);
    }

    @Test
    void parsesStructuredProviderOutput() throws Exception {
        var service = gateway(200, "{\"choices\":[{\"message\":{\"content\":\"{\\\"answer\\\":4}\"}}]}");
        assertThat(service.parseJson(service.chatJson("Tutor", "Add 2 and 2")).path("answer").asInt()).isEqualTo(4);
    }

    @Test
    @SuppressWarnings("unchecked")
    void retriesInvalidGeneratedJsonOnce() throws Exception {
        var service = gateway(200, "");
        var client = (HttpClient) ReflectionTestUtils.getField(service, "httpClient");
        HttpResponse<String> rejected = mock(HttpResponse.class);
        when(rejected.statusCode()).thenReturn(400);
        when(rejected.body()).thenReturn("{\"error\":{\"code\":\"json_validate_failed\"}}");
        HttpResponse<String> success = mock(HttpResponse.class);
        when(success.statusCode()).thenReturn(200);
        when(success.body()).thenReturn("{\"choices\":[{\"message\":{\"content\":\"{\\\"answer\\\":4}\"}}]}");
        when(client.send(any(HttpRequest.class), any(HttpResponse.BodyHandler.class))).thenReturn(rejected, success);
        assertThat(service.parseJson(service.chatJson("Tutor", "Add 2 and 2")).path("answer").asInt()).isEqualTo(4);
        verify(client, times(2)).send(any(HttpRequest.class), any(HttpResponse.BodyHandler.class));
    }
}
