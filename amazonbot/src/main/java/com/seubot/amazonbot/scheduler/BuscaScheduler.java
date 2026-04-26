package com.seubot.amazonbot.scheduler;

import com.seubot.amazonbot.service.AmazonScraperService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@EnableScheduling
@RequiredArgsConstructor
public class BuscaScheduler {

    private final AmazonScraperService scraper;

    @Scheduled(fixedDelay = 60 * 60 * 1000)
    public void buscar() {
        log.info("Iniciando busca de ofertas...");
        scraper.buscarOfertas();
    }
}