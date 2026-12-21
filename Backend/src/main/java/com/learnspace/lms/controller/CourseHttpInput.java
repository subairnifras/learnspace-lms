package com.learnspace.lms.controller;

import com.learnspace.lms.dto.error.FieldValidationError;
import com.learnspace.lms.exception.InvalidRequestException;
import com.learnspace.lms.exception.RequestValidationException;

import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.StandardCharsets;
import java.util.List;

final class CourseHttpInput {

    private CourseHttpInput() {
    }

    static String json(byte[] body) {
        try {
            return StandardCharsets.UTF_8.newDecoder().decode(ByteBuffer.wrap(body)).toString();
        } catch (CharacterCodingException ex) {
            throw new InvalidRequestException();
        }
    }

    static void requireEmpty(byte[] body) {
        if (body != null && body.length != 0) {
            throw new InvalidRequestException();
        }
    }

    static long id(String field, String value) {
        try {
            long number = Long.parseLong(value);
            if (number > 0 && value.matches("[0-9]+")) {
                return number;
            }
        } catch (NumberFormatException ignored) {
            // Report malformed and overflowing identifiers consistently.
        }
        throw invalid(field, "Expected a positive 64-bit integer");
    }

    static RequestValidationException invalid(String field, String message) {
        return new RequestValidationException(List.of(new FieldValidationError(field, message)));
    }
}
