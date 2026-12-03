package com.sgca.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

/** Requisição que viola uma regra de negócio (códigos desconhecidos, notas fora da faixa…). Responde 400. */
public class RequisicaoInvalidaException extends ResponseStatusException {

    public RequisicaoInvalidaException(String detalhe) {
        super(HttpStatus.BAD_REQUEST, detalhe);
    }
}
