package com.sgca.controller;

import com.sgca.model.dto.MetodologiaResponse;
import com.sgca.service.MetodologiaService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
public class MetodologiaController {

    private final MetodologiaService metodologiaService;

    public MetodologiaController(MetodologiaService metodologiaService) {
        this.metodologiaService = metodologiaService;
    }

    @GetMapping("/methodology/current")
    public MetodologiaResponse buscarAtual() {
        return metodologiaService.buscarAtual();
    }

    @GetMapping("/methodologies/{versao}")
    public MetodologiaResponse buscarPorVersao(@PathVariable String versao) {
        return metodologiaService.buscarPorVersao(versao);
    }
}
