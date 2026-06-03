package com.seuprojeto.urlshortener.service;

import com.seuprojeto.urlshortener.dto.ShortenRequest;
import com.seuprojeto.urlshortener.dto.ShortenResponse;
import com.seuprojeto.urlshortener.exception.UrlExpiredException;
import com.seuprojeto.urlshortener.exception.UrlNotFoundException;
import com.seuprojeto.urlshortener.model.Url;
import com.seuprojeto.urlshortener.repository.UrlRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;


@Service
@RequiredArgsConstructor
public class UrlService {

    // Alfabeto Base 62: 26 minúsculas + 26 maiúsculas + 10 dígitos = 62 símbolos
    private static final String BASE62_CHARS =
        "abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789";

    private static final int HASH_LENGTH = 6;

    // Número máximo de tentativas antes de aumentar o comprimento do hash
    private static final int MAX_COLLISION_RETRIES = 5;

    private final UrlRepository urlRepository;

    private final SecureRandom secureRandom = new SecureRandom();

    @Value("${app.base-url}")
    private String baseUrl;


    @Transactional
    public ShortenResponse shorten(ShortenRequest request) {
        String hash = generateUniqueHash();

        Url url = Url.builder()
            .hash(hash)
            .originalUrl(request.url())
            .expiresAt(request.expiresAt()) // null se não informado
            .build();

        Url saved = urlRepository.save(url);

        return toResponse(saved);
    }


    @Transactional(readOnly = true)
    public String resolve(String hash) {
        Url url = urlRepository.findByHash(hash)
            .orElseThrow(() -> new UrlNotFoundException(hash));

        if (url.isExpired()) {
            throw new UrlExpiredException(hash);
        }

        return url.getOriginalUrl();
    }


    private String generateUniqueHash() {
        for (int attempt = 0; attempt < MAX_COLLISION_RETRIES; attempt++) {
            String hash = generateHash(HASH_LENGTH);
            if (!urlRepository.existsByHash(hash)) {
                return hash;
            }
        }

        return generateHash(HASH_LENGTH + 1);
    }


    private String generateHash(int length) {
        StringBuilder sb = new StringBuilder(length);
        for (int i = 0; i < length; i++) {
            sb.append(BASE62_CHARS.charAt(secureRandom.nextInt(BASE62_CHARS.length())));
        }
        return sb.toString();
    }

    private ShortenResponse toResponse(Url url) {
        return new ShortenResponse(
            baseUrl + "/" + url.getHash(),
            url.getOriginalUrl(),
            url.getHash(),
            url.getExpiresAt(),
            url.getCreatedAt()
        );
    }
}
