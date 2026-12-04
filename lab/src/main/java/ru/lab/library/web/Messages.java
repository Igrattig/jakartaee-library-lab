package ru.lab.library.web;

import jakarta.faces.application.FacesMessage;
import jakarta.faces.context.FacesContext;

/**
 * Вспомогательный класс: сообщения пользователю вверху страницы (компонент h:messages).
 */
final class Messages {

    private Messages() {
    }

    /** Информационное сообщение, которое будет показано после redirect (хранится во Flash-области). */
    static void info(String text) {
        add(FacesMessage.SEVERITY_INFO, text, true);
    }

    /** Сообщение об ошибке, которое будет показано после redirect. */
    static void error(String text) {
        add(FacesMessage.SEVERITY_ERROR, text, true);
    }

    /** Сообщение об ошибке на текущей странице (без redirect). */
    static void errorNow(String text) {
        add(FacesMessage.SEVERITY_ERROR, text, false);
    }

    private static void add(FacesMessage.Severity severity, String text, boolean keepAfterRedirect) {
        FacesContext context = FacesContext.getCurrentInstance();
        context.addMessage(null, new FacesMessage(severity, text, null));
        if (keepAfterRedirect) {
            context.getExternalContext().getFlash().setKeepMessages(true);
        }
    }
}
