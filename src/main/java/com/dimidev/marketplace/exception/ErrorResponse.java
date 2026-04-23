package com.dimidev.marketplace.exception;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import com.dimidev.marketplace.time.TimeZones;
import org.springframework.http.HttpStatus;

import java.time.ZonedDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class ErrorResponse {

    private int status;
    private String error;
    private String message;
    private ZonedDateTime timestamp;
    private List<FieldError> errors;

    public static ErrorResponse of(HttpStatus status, String message) {
        return new ErrorResponse(
                status.value(),
                status.getReasonPhrase(),
                message,
                TimeZones.nowMoscowZoned(),
                null
        );
    }

    public static ErrorResponse validationFailed(List<FieldError> errors) {
        ErrorResponse r = of(HttpStatus.BAD_REQUEST, "Ошибка валидации");
        r.setErrors(errors);
        return r;
    }

    @Getter
    @AllArgsConstructor
    @NoArgsConstructor
    public static class FieldError {
        private String field;
        private String message;

        public static List<FieldError> fromBindingResult(org.springframework.validation.BindingResult bindingResult) {
            return bindingResult.getFieldErrors().stream()
                    .map(e -> new FieldError(e.getField(), e.getDefaultMessage() != null ? e.getDefaultMessage() : "Некорректное значение"))
                    .collect(Collectors.toList());
        }
    }
}
