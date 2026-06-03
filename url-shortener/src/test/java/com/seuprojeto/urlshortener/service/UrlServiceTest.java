package com.seuprojeto.urlshortener.service;

import com.seuprojeto.urlshortener.dto.ShortenRequest;
import com.seuprojeto.urlshortener.dto.ShortenResponse;
import com.seuprojeto.urlshortener.exception.UrlExpiredException;
import com.seuprojeto.urlshortener.exception.UrlNotFoundException;
import com.seuprojeto.urlshortener.model.Url;
import com.seuprojeto.urlshortener.repository.UrlRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("UrlService — Testes Unitários")
class UrlServiceTest {

    @Mock
    private UrlRepository urlRepository;

    @InjectMocks
    private UrlService urlService;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(urlService, "baseUrl", "http://localhost:8080");
    }

    // -------------------------------------------------------------------------
    // shorten()
    // -------------------------------------------------------------------------

    @Test
    @DisplayName("shorten: deve criar e retornar a URL encurtada com sucesso")
    void shorten_success() {
        ShortenRequest request = new ShortenRequest("https://www.github.com/usuario/repo", null);

        when(urlRepository.existsByHash(anyString())).thenReturn(false);
        when(urlRepository.save(any(Url.class))).thenAnswer(inv -> {
            Url url = inv.getArgument(0);
            ReflectionTestUtils.setField(url, "createdAt", LocalDateTime.now());
            return url;
        });

        ShortenResponse response = urlService.shorten(request);

        assertThat(response).isNotNull();
        assertThat(response.shortUrl()).startsWith("http://localhost:8080/");
        assertThat(response.hash()).hasSizeBetween(6, 7);
        assertThat(response.originalUrl()).isEqualTo("https://www.github.com/usuario/repo");
        assertThat(response.expiresAt()).isNull();
        verify(urlRepository, times(1)).save(any(Url.class));
    }

    @Test
    @DisplayName("shorten: deve gerar novo hash em caso de colisão")
    void shorten_collisionRetry() {
        ShortenRequest request = new ShortenRequest("https://exemplo.com", null);

        // Simula 1 colisão antes de encontrar hash livre
        when(urlRepository.existsByHash(anyString()))
            .thenReturn(true)
            .thenReturn(false);
        when(urlRepository.save(any(Url.class))).thenAnswer(inv -> {
            Url url = inv.getArgument(0);
            ReflectionTestUtils.setField(url, "createdAt", LocalDateTime.now());
            return url;
        });

        ShortenResponse response = urlService.shorten(request);

        assertThat(response).isNotNull();
        verify(urlRepository, atLeast(2)).existsByHash(anyString());
    }

    @Test
    @DisplayName("shorten: deve respeitar a data de expiração informada")
    void shorten_withExpiration() {
        LocalDateTime expiresAt = LocalDateTime.now().plusDays(7);
        ShortenRequest request = new ShortenRequest("https://exemplo.com", expiresAt);

        when(urlRepository.existsByHash(anyString())).thenReturn(false);
        when(urlRepository.save(any(Url.class))).thenAnswer(inv -> {
            Url url = inv.getArgument(0);
            ReflectionTestUtils.setField(url, "createdAt", LocalDateTime.now());
            return url;
        });

        ShortenResponse response = urlService.shorten(request);

        assertThat(response.expiresAt()).isEqualTo(expiresAt);
    }

    // -------------------------------------------------------------------------
    // resolve()
    // -------------------------------------------------------------------------

    @Test
    @DisplayName("resolve: deve retornar a URL original para um hash válido")
    void resolve_success() {
        Url url = Url.builder()
            .hash("abc123")
            .originalUrl("https://www.exemplo.com/pagina-longa")
            .build();

        when(urlRepository.findByHash("abc123")).thenReturn(Optional.of(url));

        String result = urlService.resolve("abc123");

        assertThat(result).isEqualTo("https://www.exemplo.com/pagina-longa");
    }

    @Test
    @DisplayName("resolve: deve lançar UrlNotFoundException para hash inexistente")
    void resolve_notFound() {
        when(urlRepository.findByHash("xyz999")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> urlService.resolve("xyz999"))
            .isInstanceOf(UrlNotFoundException.class)
            .hasMessageContaining("xyz999");
    }

    @Test
    @DisplayName("resolve: deve lançar UrlExpiredException para link expirado")
    void resolve_expired() {
        Url url = Url.builder()
            .hash("exp123")
            .originalUrl("https://www.exemplo.com")
            .expiresAt(LocalDateTime.now().minusDays(1)) // expirou ontem
            .build();

        when(urlRepository.findByHash("exp123")).thenReturn(Optional.of(url));

        assertThatThrownBy(() -> urlService.resolve("exp123"))
            .isInstanceOf(UrlExpiredException.class)
            .hasMessageContaining("exp123");
    }

    @Test
    @DisplayName("resolve: link sem expiração nunca deve expirar")
    void resolve_noExpiration_alwaysValid() {
        Url url = Url.builder()
            .hash("forever")
            .originalUrl("https://www.exemplo.com")
            .expiresAt(null) // sem expiração
            .build();

        when(urlRepository.findByHash("forever")).thenReturn(Optional.of(url));

        String result = urlService.resolve("forever");

        assertThat(result).isEqualTo("https://www.exemplo.com");
    }
}
