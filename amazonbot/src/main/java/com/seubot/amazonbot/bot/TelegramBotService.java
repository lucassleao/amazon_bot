package com.seubot.amazonbot.bot;

import com.seubot.amazonbot.model.Promocao;
import com.seubot.amazonbot.repository.PromocaoRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.telegram.telegrambots.bots.TelegramLongPollingBot;
import org.telegram.telegrambots.meta.api.methods.send.SendMessage;
import org.telegram.telegrambots.meta.api.objects.Update;

import java.math.BigDecimal;
import java.util.List;

@Slf4j
@Service
public class TelegramBotService extends TelegramLongPollingBot {

    private final PromocaoRepository repository;

    @Value("${telegram.bot.username}")
    private String username;

    @Value("${telegram.canal.id}")
    private String canalId;

    public TelegramBotService(
            @Value("${telegram.bot.token}") String token,
            PromocaoRepository repository) {
        super(token);
        this.repository = repository;
    }

    @Override
    public String getBotUsername() { return username; }

    @Override
    public void onUpdateReceived(Update update) { }

    @Scheduled(fixedDelay = 40 * 60 * 1000, initialDelay = 60_000)
    public void enviarOfertas() {
        List<Promocao> pendentes = repository.findByEnviadoFalse();
        log.info("Enviando {} ofertas pendentes", pendentes.size());

        for (Promocao p : pendentes) {
            try {
                String mensagem = formatarMensagem(p);
                SendMessage msg = new SendMessage(canalId, mensagem);
                msg.setParseMode("Markdown");
                execute(msg);

                p.setEnviado(true);
                repository.save(p);

                Thread.sleep(2000);

            } catch (Exception e) {
                log.error("Erro DETALHADO ao enviar oferta {}: {} - {}",
                        p.getId(), e.getClass().getName(), e.getMessage());
            }
        }
    }

    private String formatarMensagem(Promocao p) {
        StringBuilder sb = new StringBuilder();
        sb.append("*").append(p.getTitulo()).append("*\n\n");

        boolean temDesconto = p.getPrecoOriginal() != null
                && p.getPrecoOriginal().compareTo(p.getPrecoAtual()) > 0
                && p.getPercentualDesconto() != null
                && p.getPercentualDesconto() >= 5;

        if (temDesconto) {
            sb.append("~~R$ ").append(String.format("%.2f", p.getPrecoOriginal())).append("~~\n");
            sb.append("*R$ ").append(String.format("%.2f", p.getPrecoAtual())).append("*");
            sb.append("  *(-").append(p.getPercentualDesconto()).append("%)*");
        } else {
            sb.append("*R$ ").append(String.format("%.2f", p.getPrecoAtual())).append("*");
        }

        sb.append("\n\nComprar agora: ").append(p.getLinkAfiliado());
        return sb.toString();
    }
}