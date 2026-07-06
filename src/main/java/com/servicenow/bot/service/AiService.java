package com.servicenow.bot.service;

import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Service
public class AiService {

    private static final Logger LOGGER = LoggerFactory.getLogger(AiService.class);
    private static final int DISCORD_MESSAGE_LIMIT = 1900;
    private static final String SYSTEM_INSTRUCTION = "Voce e um engenheiro especialista em ServiceNow. "
            + "Responda as duvidas de forma clara, tecnica e objetiva, utilizando formatacao Markdown adequada para o Discord.";

    private final RestTemplate restTemplate;
    private final String apiUrl;
    private final String apiKey;

    public AiService(
            @Value("${ia.api.url}") String apiUrl,
            @Value("${ia.api.key}") String apiKey) {
        this.restTemplate = new RestTemplate();
        this.apiUrl = apiUrl;
        this.apiKey = apiKey;
    }

    public String responderPergunta(String pergunta) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.set("X-goog-api-key", apiKey);

        Map<String, Object> requestBody = Map.of(
                "system_instruction", Map.of(
                        "parts", List.of(Map.of("text", SYSTEM_INSTRUCTION))
                ),
                "contents", List.of(
                        Map.of(
                                "role", "user",
                                "parts", List.of(Map.of("text", pergunta))
                        )
                )
        );

        try {
            HttpEntity<Map<String, Object>> request = new HttpEntity<>(requestBody, headers);
            Map<?, ?> response = restTemplate.postForObject(apiUrl, request, Map.class);
            return limitDiscordMessage(extractText(response));
        } catch (Exception e) {
            LOGGER.error("Erro ao consultar a IA", e);
            return "Nao foi possivel consultar a IA no momento. Tente novamente em alguns instantes.";
        }
    }

    private String extractText(Map<?, ?> response) {
        if (response == null) {
            return "Nao foi possivel obter uma resposta da IA no momento.";
        }

        Object candidatesObject = response.get("candidates");
        if (!(candidatesObject instanceof List<?> candidates) || candidates.isEmpty()) {
            return "A IA nao retornou uma resposta valida.";
        }

        Object firstCandidateObject = candidates.get(0);
        if (!(firstCandidateObject instanceof Map<?, ?> firstCandidate)) {
            return "A IA retornou uma resposta em formato inesperado.";
        }

        Object contentObject = firstCandidate.get("content");
        if (!(contentObject instanceof Map<?, ?> content)) {
            return "A IA retornou um conteudo em formato inesperado.";
        }

        Object partsObject = content.get("parts");
        if (!(partsObject instanceof List<?> parts) || parts.isEmpty()) {
            return "A IA retornou uma resposta vazia.";
        }

        Object firstPartObject = parts.get(0);
        if (!(firstPartObject instanceof Map<?, ?> firstPart)) {
            return "A IA retornou uma resposta em formato inesperado.";
        }

        Object textObject = firstPart.get("text");
        if (!(textObject instanceof String text) || text.isBlank()) {
            return "A IA retornou uma resposta vazia.";
        }

        return text;
    }

    private String limitDiscordMessage(String text) {
        if (text.length() <= DISCORD_MESSAGE_LIMIT) {
            return text;
        }

        return text.substring(0, DISCORD_MESSAGE_LIMIT) + "\n\n[Resposta cortada por limite do Discord.]";
    }
}
