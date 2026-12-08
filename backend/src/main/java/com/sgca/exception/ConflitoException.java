package com.sgca.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

/** Operação incompatível com o estado atual do recurso (ex.: editar ameaça arquivada). Responde 409. */
public class ConflitoException extends ResponseStatusException {

    public ConflitoException(String detalhe) {
        super(HttpStatus.CONFLICT, detalhe);
    }
}
