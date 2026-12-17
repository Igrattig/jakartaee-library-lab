package ru.lab.library.api;

import org.springframework.http.HttpStatus;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import ru.lab.library.service.BusinessException;
import ru.lab.library.service.RecordNotFoundException;
import tools.jackson.dataformat.xml.annotation.JacksonXmlRootElement;

@RestControllerAdvice(basePackageClasses = ApiErrors.class)
class ApiErrors {
    @JacksonXmlRootElement(localName = "error")
    record ErrorBody(String message) {}

    @ExceptionHandler(RecordNotFoundException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    ErrorBody missing(RecordNotFoundException ex) {
        return new ErrorBody(ex.getMessage());
    }

    @ExceptionHandler(BusinessException.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    ErrorBody conflict(BusinessException ex) {
        return new ErrorBody(ex.getMessage());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    ErrorBody invalid(MethodArgumentNotValidException ex) {
        return new ErrorBody(ex.getBindingResult().getAllErrors().getFirst().getDefaultMessage());
    }

    @ExceptionHandler({HttpMessageNotReadableException.class, MethodArgumentTypeMismatchException.class})
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    ErrorBody malformed() {
        return new ErrorBody("Проверьте формат запроса и типы полей");
    }
}
