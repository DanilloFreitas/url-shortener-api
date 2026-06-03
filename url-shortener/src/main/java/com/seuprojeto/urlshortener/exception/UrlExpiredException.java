package com.seuprojeto.urlshortener.exception;


public class UrlExpiredException extends RuntimeException {
    public UrlExpiredException(String hash) {
        super("O link para o hash '" + hash + "' expirou e não está mais disponível.");
    }
}
