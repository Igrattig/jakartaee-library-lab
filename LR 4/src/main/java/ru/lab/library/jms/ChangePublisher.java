package ru.lab.library.jms;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jms.core.JmsTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import ru.lab.library.entity.Author;
import ru.lab.library.entity.Book;
import tools.jackson.databind.json.JsonMapper;

@Component
public class ChangePublisher {
    private final JdbcTemplate jdbc;
    private final JmsTemplate jms;
    private final JsonMapper json;

    public ChangePublisher(JdbcTemplate jdbc, JmsTemplate jms, JsonMapper json) {
        this.jdbc = jdbc;
        this.jms = jms;
        this.json = json;
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void record(Change.Operation operation, Author author) {
        enqueue(Change.of(operation, author));
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void record(Change.Operation operation, Book book) {
        enqueue(Change.of(operation, book));
    }

    private void enqueue(Change event) {
        jdbc.update("INSERT INTO jms_outbox(payload) VALUES (?)", json.writeValueAsString(event));
    }

    // Видны только зафиксированные изменения. При сбое отправки запись остаётся для повтора.
    @Scheduled(fixedDelay = 500, initialDelay = 1500)
    public void publish() {
        var pending = jdbc.queryForList("SELECT id, payload FROM jms_outbox ORDER BY id LIMIT 100");
        for (var row : pending) {
            String payload = (String) row.get("payload");
            jms.send(JmsConfig.TOPIC, session -> {
                var message = session.createTextMessage(payload);
                message.setJMSType(JmsConfig.TYPE);
                message.setStringProperty("_AMQ_DUPL_ID", json.readTree(payload).get("eventId").asString());
                return message;
            });
            jdbc.update("DELETE FROM jms_outbox WHERE id = ?", row.get("id"));
        }
    }
}
