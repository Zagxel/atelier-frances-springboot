package com.cefire.profesor.joseramon.chatbot.controller;

import java.net.URI;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.client.RestClient;
import org.springframework.web.util.UriComponentsBuilder;

import com.cefire.profesor.joseramon.chatbot.service.GroqAIService;

@RestController
@RequestMapping("api/v1")
public class GroqAIController {

    private final GroqAIService groqService;

    public GroqAIController(GroqAIService groqService) {
        this.groqService = groqService;
    }

    @GetMapping("/getPresentacionAlUsuario")
    public String getPresentacionAlUsuario() {
        return groqService.getPresentacionAlUsuario("Simarret");
    }

    @GetMapping("/getChisteTematico")
    public String getChisteTematico(@RequestParam String tema) {
        return groqService.getChisteTematico(tema);
    }

    @GetMapping(value = "/audio", produces = "audio/mpeg")
    public byte[] getAudioFrances(@RequestParam String texto) {

        URI uri = UriComponentsBuilder
                .fromUriString("https://translate.google.com/translate_tts")
                .queryParam("ie", "UTF-8")
                .queryParam("client", "tw-ob")
                .queryParam("tl", "fr")
                .queryParam("q", "{texto}")
                .encode()
                .buildAndExpand(texto)
                .toUri();

        System.out.println("Texto recibido: " + texto);
        System.out.println("URI enviada: " + uri);

        return RestClient.create()
                .get()
                .uri(uri)
                .header("User-Agent", "Mozilla/5.0")
                .retrieve()
                .body(byte[].class);
    }
}