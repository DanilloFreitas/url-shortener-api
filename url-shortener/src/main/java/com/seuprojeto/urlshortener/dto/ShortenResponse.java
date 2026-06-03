package com.seuprojeto.urlshortener.dto;

import java.time.LocalDateTime;


public record ShortenResponse(
    String shortUrl,
    String originalUrl,
    String hash,
    LocalDateTime expiresAt,
    LocalDateTime createdAt
) {}
