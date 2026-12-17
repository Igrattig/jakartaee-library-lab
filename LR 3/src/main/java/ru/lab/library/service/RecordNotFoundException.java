package ru.lab.library.service;

/** В формах отображается как бизнес-ошибка, в REST соответствует HTTP 404. */
public class RecordNotFoundException extends BusinessException {
    public RecordNotFoundException(String message) {
        super(message);
    }
}
