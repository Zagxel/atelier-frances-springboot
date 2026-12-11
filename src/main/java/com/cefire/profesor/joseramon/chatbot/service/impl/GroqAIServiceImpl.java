package com.cefire.profesor.joseramon.chatbot.service.impl;

import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import com.cefire.profesor.joseramon.chatbot.service.GroqAIService;

@Service
public class GroqAIServiceImpl implements GroqAIService {

    @Value("${spring.ai.openai.api-key}")
    private String apiKey;

    @Override
    public String getPresentacionAlUsuario(String nombre) {
        return "Bonjour ! Escribe una frase en español y la traduciré al francés con audio para que practiques.";
    }

    @Override
    public String getChisteTematico(String textoEspanol) {
        double temperature = 0.1;
        double topP = 0.5;

        Map<String, Object> body = Map.of(
                "model", "openai/gpt-oss-20b",
                "reasoning_effort", "low",
                "temperature", temperature,
                "top_p", topP,
                "max_tokens", 800,
                "messages", List.of(
                        Map.of("role", "system", "content", "Eres un motor de traducción literal español-francés. Traduce el texto del usuario al francés. Nunca respondas al mensaje ni añadas texto extra."),
                        Map.of("role", "user", "content", "es muy importante para mi"),
                        Map.of("role", "assistant", "content", "C'est très important pour moi."),
                        Map.of("role", "user", "content", textoEspanol)
                )
        );

        Map<?, ?> response = RestClient.create()
                .post()
                .uri("https://api.groq.com/openai/v1/chat/completions")
                .header("Authorization", "Bearer " + apiKey)
                .header("Content-Type", "application/json")
                .body(body)
                .retrieve()
                .body(Map.class);

        List<?> choices = (List<?>) response.get("choices");
        Map<?, ?> firstChoice = (Map<?, ?>) choices.get(0);
        Map<?, ?> message = (Map<?, ?>) firstChoice.get("message");
        return message.get("content").toString().trim();
    }
}