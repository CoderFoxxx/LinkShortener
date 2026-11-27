package me.twintailedfoxxx.linkshortener.controller;

import me.twintailedfoxxx.linkshortener.entity.Link;
import me.twintailedfoxxx.linkshortener.service.LinkShorteningService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Optional;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(LinkShorteningController.class)
class LinkShorteningControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private LinkShorteningService linkShorteningService;

    @Test
    void shorten_validUrl_returnsCreatedAndCode() throws Exception {
        when(linkShorteningService.shorten("https://example.com/path"))
                .thenReturn(new Link("AbCd1234", "https://example.com/path"));

        mockMvc.perform(post("/shorten").param("longUrl", "https://example.com/path"))
                .andExpect(status().isCreated())
                .andExpect(content().string("AbCd1234"));
    }

    @Test
    void shorten_blankUrl_returnsBadRequestWithMessage() throws Exception {
        mockMvc.perform(post("/shorten").param("longUrl", "   "))
                .andExpect(status().isBadRequest())
                .andExpect(content().string("URL cannot be empty."));
    }

    @Test
    void shorten_unsupportedScheme_returnsBadRequestWithMessage() throws Exception {
        mockMvc.perform(post("/shorten").param("longUrl", "ftp://example.com/file"))
                .andExpect(status().isBadRequest())
                .andExpect(content().string("Only http:// and https:// URLs are supported."));
    }

    @Test
    void shorten_missingHost_returnsBadRequestWithMessage() throws Exception {
        mockMvc.perform(post("/shorten").param("longUrl", "https://"))
                .andExpect(status().isBadRequest())
                .andExpect(content().string("URL syntax is invalid."));
    }

    @Test
    void redirect_existingCode_returnsFoundWithLocationHeader() throws Exception {
        when(linkShorteningService.resolve("AbCd1234"))
                .thenReturn(Optional.of("https://example.com/path"));

        mockMvc.perform(get("/AbCd1234"))
                .andExpect(status().isFound())
                .andExpect(header().string("Location", "https://example.com/path"));
    }

    @Test
    void redirect_unknownCode_returnsNotFound() throws Exception {
        when(linkShorteningService.resolve("Unknown1")).thenReturn(Optional.empty());

        mockMvc.perform(get("/Unknown1"))
                .andExpect(status().isNotFound());
    }
}
