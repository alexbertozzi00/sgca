package com.sgca.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

/** Recurso inexistente ou não pertencente ao usuário autenticado (ambos respondem 404). */
public class RecursoNaoEncontradoException extends ResponseStatusException {

    public RecursoNaoEncontradoException(String detalhe) {
        super(HttpStatus.NOT_FOUND, detalhe);
    }
}
