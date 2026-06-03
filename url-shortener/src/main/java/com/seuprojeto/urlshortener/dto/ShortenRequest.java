package com.seuprojeto.urlshortener.dto;

import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.NotBlank;
import org.hibernate.validator.constraints.URL;

import java.time.LocalDateTime;


public record ShortenRequest(

    @NotBlank(message = "A URL não pode ser vazia.")
    @URL(message = "Formato de URL inválido. Certifique-se de incluir http:// ou https://")
    String url,

    @Future(message = "A data de expiração deve ser uma data futura.")
    LocalDateTime expiresAt

) {}
