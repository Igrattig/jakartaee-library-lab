package ru.lab.library.jms;

import jakarta.jms.JMSException;
import jakarta.jms.Message;
import jakarta.jms.TextMessage;
import jakarta.validation.Validator;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jms.annotation.JmsListener;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;

import java.sql.Timestamp;

@Component
public class ChangeListeners {
    private static final Logger log = LoggerFactory.getLogger(ChangeListeners.class);
    private final JsonMapper json;
    private final Validator validator;
    private final JdbcTemplate jdbc;
    private final JavaMailSender mail;
    private final String from;
    private final String[] recipients;

    public ChangeListeners(JsonMapper json, Validator validator, JdbcTemplate jdbc, JavaMailSender mail,
                           @Value("${library.mail.from}") String from,
                           @Value("${library.mail.to}") String[] recipients) {
        this.json = json;
        this.validator = validator;
        this.jdbc = jdbc;
        this.mail = mail;
        this.from = from;
        this.recipients = recipients;
    }

    private Change decode(Message message) throws JMSException {
        if (message instanceof TextMessage text && JmsConfig.TYPE.equals(text.getJMSType())) {
            try {
                Change event = json.readValue(text.getText(), Change.class);
                if (event != null && (event.author() == null) != (event.book() == null)
                        && validator.validate(event).isEmpty()) {
                    return event;
                }
            } catch (JacksonException | IllegalArgumentException invalid) {
                log.warn("Некорректный JSON в сообщении {}", message.getJMSMessageID());
                return null;
            }
        }
        log.warn("Отклонено сообщение {} с неверным типом или полями", message.getJMSMessageID());
        return null;
    }

    @JmsListener(destination = JmsConfig.TOPIC, subscription = "library.audit", containerFactory = "topicFactory")
    public void audit(Message message) throws JMSException {
        Change event = decode(message);
        if (event == null) return;
        boolean author = event.author() != null;
        jdbc.update("""
                INSERT INTO change_log(event_id, changed_at, operation, entity_type, entity_id, details)
                VALUES (?, ?, ?, ?, ?, CAST(? AS jsonb)) ON CONFLICT (event_id) DO NOTHING
                """, event.eventId(), Timestamp.from(event.changedAt()), event.operation().name(),
                author ? "Author" : "Book", event.entityId(),
                json.writeValueAsString(author ? event.author() : event.book()));
    }

    @JmsListener(destination = JmsConfig.TOPIC, subscription = "library.mail", containerFactory = "topicFactory")
    public void notifyReaders(Message message) throws JMSException {
        Change event = decode(message);
        if (event == null || event.operation() != Change.Operation.INSERT || event.book() == null) return;
        Change.BookFields book = event.book();
        var letter = new SimpleMailMessage();
        letter.setFrom(from);
        letter.setTo(recipients);
        letter.setSubject("Новая книга в библиотеке №" + event.entityId());
        letter.setText("В каталог добавлена книга «" + book.title() + "».\nАвтор №" + book.authorId()
                + "\nКнига №" + event.entityId() + "\nСобытие " + event.eventId());
        mail.send(letter);
    }
}
