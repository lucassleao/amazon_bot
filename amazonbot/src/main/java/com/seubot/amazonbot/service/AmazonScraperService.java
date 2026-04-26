package com.seubot.amazonbot.service;

import com.seubot.amazonbot.model.Promocao;
import com.seubot.amazonbot.repository.PromocaoRepository;
import io.github.bonigarcia.wdm.WebDriverManager;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.openqa.selenium.*;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.*;

@Slf4j
@Service
@RequiredArgsConstructor
public class AmazonScraperService {

    private final PromocaoRepository repository;

    private static final String TAG_AFILIADO = "ofertasbr038-20";

    private static final String[] URLS = {
            "https://www.amazon.com.br/deals",
            "https://www.amazon.com.br/gp/goldbox",
            "https://www.amazon.com.br/s?k=smartphone&s=review-rank",
            "https://www.amazon.com.br/s?k=fone+de+ouvido&s=review-rank",
            "https://www.amazon.com.br/s?k=notebook&s=review-rank",
            "https://www.amazon.com.br/s?k=televisao&s=review-rank",
            "https://www.amazon.com.br/s?k=tablet&s=review-rank",
            "https://www.amazon.com.br/s?k=smartwatch&s=review-rank",
            "https://www.amazon.com.br/s?k=iphone&s=review-rank",
            "https://www.amazon.com.br/s?k=samsung+galaxy&s=review-rank",
            "https://www.amazon.com.br/s?k=air+fryer&s=review-rank",
            "https://www.amazon.com.br/s?k=aspirador+de+po&s=review-rank",
            "https://www.amazon.com.br/s?k=fritadeira+eletrica&s=review-rank",
            "https://www.amazon.com.br/s?k=cafeteira&s=review-rank",
            "https://www.amazon.com.br/s?k=micro-ondas&s=review-rank",
            "https://www.amazon.com.br/s?k=ar+condicionado&s=review-rank",
            "https://www.amazon.com.br/s?k=ventilador&s=review-rank",
            "https://www.amazon.com.br/s?k=perfume&s=review-rank",
            "https://www.amazon.com.br/s?k=secador+de+cabelo&s=review-rank",
            "https://www.amazon.com.br/s?k=escova+alisadora&s=review-rank",
            "https://www.amazon.com.br/s?k=suplementos&s=review-rank",
            "https://www.amazon.com.br/s?k=proteina+whey&s=review-rank",
            "https://www.amazon.com.br/s?k=games+ps5&s=review-rank",
            "https://www.amazon.com.br/s?k=cadeira+gamer&s=review-rank",
            "https://www.amazon.com.br/s?k=teclado+gamer&s=review-rank",
            "https://www.amazon.com.br/s?k=mouse+gamer&s=review-rank",
            "https://www.amazon.com.br/s?k=headset+gamer&s=review-rank",
            "https://www.amazon.com.br/s?k=kindle&s=review-rank",
            "https://www.amazon.com.br/s?k=livros+mais+vendidos&s=review-rank",
            "https://www.amazon.com.br/s?k=tenis+masculino&s=review-rank",
            "https://www.amazon.com.br/s?k=tenis+feminino&s=review-rank"
    };

    public void buscarOfertas() {
        WebDriver driver = criarDriver();
        try {
            List<String> lista = new ArrayList<>(Arrays.asList(URLS));
            Collections.shuffle(lista);
            List<String> selecionadas = lista.subList(0, Math.min(5, lista.size()));

            for (String url : selecionadas) {
                try {
                    log.info("Buscando em: {}", url);
                    driver.get(url);
                    Thread.sleep(4000);

                    int encontrados = extrairProdutos(driver);
                    log.info("Encontrados {} produtos em {}", encontrados, url);
                    Thread.sleep(2000);

                } catch (Exception e) {
                    log.error("Erro ao buscar em {}: {}", url, e.getMessage());
                }
            }
        } finally {
            driver.quit();
        }
    }

    private WebDriver criarDriver() {
        WebDriverManager.chromiumdriver().setup();
        ChromeOptions options = new ChromeOptions();
        options.setBinary("/usr/bin/chromium-browser");
        options.addArguments("--headless");
        options.addArguments("--no-sandbox");
        options.addArguments("--disable-dev-shm-usage");
        options.addArguments("--disable-gpu");
        options.addArguments("--window-size=1920,1080");
        options.addArguments("--user-agent=Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 Chrome/120.0.0.0 Safari/537.36");
        options.addArguments("--lang=pt-BR");
        return new ChromeDriver(options);
    }

    private int extrairProdutos(WebDriver driver) {
        int count = 0;
        try {
            List<WebElement> items = driver.findElements(
                    By.cssSelector("[data-asin]:not([data-asin=''])"));

            log.info("Total de itens encontrados: {}", items.size());

            for (WebElement item : items) {
                try {
                    String asin = item.getAttribute("data-asin");
                    if (asin == null || asin.isBlank()) continue;

                    String titulo = textoSeguro(item, "h2 .a-text-normal, .a-text-normal, h2 a span");
                    if (titulo.isBlank()) continue;

                    String precoTxt = textoSeguro(item, ".a-price .a-offscreen");
                    if (precoTxt.isBlank()) continue;

                    BigDecimal preco = parsarPreco(precoTxt);
                    if (preco.compareTo(BigDecimal.ZERO) <= 0) continue;

                    String precoOriginalTxt = textoSeguro(item, ".a-text-price .a-offscreen");
                    BigDecimal precoOriginal = parsarPreco(precoOriginalTxt);

                    Integer desconto = null;
                    if (precoOriginal.compareTo(BigDecimal.ZERO) > 0
                            && precoOriginal.compareTo(preco) > 0) {
                        desconto = precoOriginal.subtract(preco)
                                .multiply(BigDecimal.valueOf(100))
                                .divide(precoOriginal, 0, RoundingMode.HALF_UP)
                                .intValue();
                    }

                    String link = "https://www.amazon.com.br/dp/" + asin + "?tag=" + TAG_AFILIADO;
                    String hash = gerarHash(asin + precoTxt);

                    if (repository.existsByHash(hash)) continue;

                    Promocao p = new Promocao();
                    p.setTitulo(titulo);
                    p.setAsin(asin);
                    p.setPrecoAtual(preco);
                    p.setPrecoOriginal(precoOriginal.compareTo(BigDecimal.ZERO) > 0 ? precoOriginal : null);
                    p.setPercentualDesconto(desconto);
                    p.setLinkAfiliado(link);
                    p.setHash(hash);

                    repository.save(p);
                    count++;
                    log.info("Salvo: {} - R${} (de R${}, -{}%)", titulo, preco, precoOriginal, desconto);

                } catch (Exception e) {
                    log.warn("Erro no item: {}", e.getMessage());
                }
            }
        } catch (Exception e) {
            log.error("Erro ao extrair produtos: {}", e.getMessage());
        }
        return count;
    }

    private String textoSeguro(WebElement item, String seletor) {
        try {
            WebElement el = item.findElement(By.cssSelector(seletor));
            if (el == null) return "";
            String texto = el.getText().trim();
            if (texto.isBlank()) {
                texto = el.getAttribute("textContent");
                if (texto != null) texto = texto.trim();
            }
            return texto != null ? texto : "";
        } catch (Exception e) {
            return "";
        }
    }

    private BigDecimal parsarPreco(String texto) {
        try {
            if (texto == null || texto.isBlank()) return BigDecimal.ZERO;
            String limpo = texto.replaceAll("[^0-9,]", "").replace(",", ".");
            if (limpo.isBlank()) return BigDecimal.ZERO;
            return new BigDecimal(limpo);
        } catch (Exception e) {
            return BigDecimal.ZERO;
        }
    }

    private String gerarHash(String entrada) throws Exception {
        byte[] bytes = MessageDigest.getInstance("MD5")
                .digest(entrada.getBytes(StandardCharsets.UTF_8));
        return HexFormat.of().formatHex(bytes);
    }
}