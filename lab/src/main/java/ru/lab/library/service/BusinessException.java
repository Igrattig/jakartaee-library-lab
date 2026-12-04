package ru.lab.library.service;

import jakarta.ejb.ApplicationException;

/**
 * БИЗНЕС-СЛОЙ. Нарушение бизнес-правила (например, попытка удалить автора, у которого есть книги).
 * <p>
 * {@code @ApplicationException}: EJB-контейнер передаёт исключение вызывающему коду как есть
 * (не заворачивает в EJBException), а {@code rollback = true} — откатывает транзакцию.
 */
@ApplicationException(rollback = true)
public class BusinessException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public BusinessException(String message) {
        super(message);
    }
}
