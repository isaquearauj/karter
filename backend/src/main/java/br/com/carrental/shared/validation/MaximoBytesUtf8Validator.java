package br.com.carrental.shared.validation;

import java.nio.charset.StandardCharsets;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

public class MaximoBytesUtf8Validator implements ConstraintValidator<MaximoBytesUtf8, String> {

    private int max;

    @Override
    public void initialize(MaximoBytesUtf8 annotation) {
        this.max = annotation.max();
    }

    @Override
    public boolean isValid(String value, ConstraintValidatorContext context) {
        if (value == null) {
            return true;
        }
        return value.getBytes(StandardCharsets.UTF_8).length <= max;
    }
}
