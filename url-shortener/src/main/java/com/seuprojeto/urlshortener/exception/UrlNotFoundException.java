package com.seuprojeto.urlshortener.exception;

public class UrlNotFoundException extends RuntimeException {
    public UrlNotFoundException(String hash) {
        super("Nenhuma URL encontrada para o hash: " + hash);
    }
}
