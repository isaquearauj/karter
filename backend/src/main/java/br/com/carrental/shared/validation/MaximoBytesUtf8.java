package br.com.carrental.shared.validation;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

/**
 * Valida que um texto não ultrapassa um limite máximo em bytes UTF-8.
 * Necessário para senhas com BCrypt, que rejeita entradas acima de 72 bytes UTF-8.
 */
@Documented
@Constraint(validatedBy = MaximoBytesUtf8Validator.class)
@Target({ElementType.FIELD, ElementType.PARAMETER, ElementType.RECORD_COMPONENT})
@Retention(RetentionPolicy.RUNTIME)
public @interface MaximoBytesUtf8 {

    int max() default 72;

    String message() default "O campo excede o limite de {max} bytes.";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
