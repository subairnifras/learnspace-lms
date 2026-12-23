package com.learnspace.lms.validation.json;

import com.learnspace.lms.dto.assignment.CreateAssignmentRequest;
import com.learnspace.lms.dto.assignment.UpdateAssignmentRequest;
import com.learnspace.lms.dto.common.PatchField;
import com.learnspace.lms.dto.error.FieldValidationError;
import com.learnspace.lms.exception.InvalidRequestException;
import com.learnspace.lms.exception.RequestValidationException;
import com.learnspace.lms.service.AssignmentQueryPolicy;
import tools.jackson.core.JacksonException;
import tools.jackson.core.JsonParser;
import tools.jackson.core.StreamReadFeature;
import tools.jackson.databind.json.JsonMapper;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import static tools.jackson.core.JsonToken.*;

public final class AssignmentRequestParser {
    private static final JsonMapper JSON = JsonMapper.builder()
            .enable(StreamReadFeature.STRICT_DUPLICATE_DETECTION).build();

    private AssignmentRequestParser() {}

    public static CreateAssignmentRequest parseCreate(String body) {
        var fields = parseUpdate(body);
        return new CreateAssignmentRequest(fields.title().value(), fields.description().value(),
                fields.instructions().value(), fields.dueAt().value(), fields.maxMarks().value());
    }

    public static UpdateAssignmentRequest parseUpdate(String body) {
        PatchField<String> title = PatchField.absent();
        PatchField<String> description = PatchField.absent();
        PatchField<String> instructions = PatchField.absent();
        PatchField<Instant> dueAt = PatchField.absent();
        PatchField<BigDecimal> maxMarks = PatchField.absent();
        try (var parser = JSON.createParser(body)) {
            if (parser.nextToken() != START_OBJECT) {
                throw new InvalidRequestException();
            }
            while (parser.nextToken() != END_OBJECT) {
                if (parser.currentToken() != PROPERTY_NAME) {
                    throw new InvalidRequestException();
                }
                String name = parser.currentName();
                parser.nextToken();
                switch (name) {
                    case "title" -> title = PatchField.of(text(parser));
                    case "description" -> description = PatchField.of(text(parser));
                    case "instructions" -> instructions = PatchField.of(text(parser));
                    case "dueAt" -> dueAt = PatchField.of(AssignmentQueryPolicy.instant("dueAt", text(parser)));
                    case "maxMarks" -> maxMarks = PatchField.of(marks(parser));
                    default -> throw new InvalidRequestException();
                }
            }
            if (parser.nextToken() != null) {
                throw new InvalidRequestException();
            }
        } catch (JacksonException ex) {
            throw new InvalidRequestException();
        }
        return new UpdateAssignmentRequest(title, description, instructions, dueAt, maxMarks);
    }

    private static String text(JsonParser parser) {
        if (parser.currentToken() == VALUE_NULL) {
            return null;
        }
        if (parser.currentToken() != VALUE_STRING) {
            throw new InvalidRequestException();
        }
        String value = parser.getString();
        if (value.indexOf('\0') >= 0) {
            throw new InvalidRequestException();
        }
        return value;
    }

    private static BigDecimal marks(JsonParser parser) {
        if (parser.currentToken() == VALUE_NULL) {
            return null;
        }
        if (parser.currentToken() != VALUE_NUMBER_INT && parser.currentToken() != VALUE_NUMBER_FLOAT) {
            throw new InvalidRequestException();
        }
        // Inspect the original token before numeric conversion loses exponent notation or trailing zeros.
        String token = parser.getString();
        if (token.indexOf('e') >= 0 || token.indexOf('E') >= 0) {
            throw new RequestValidationException(List.of(
                    new FieldValidationError("maxMarks", "Use ordinary decimal notation")));
        }
        return new BigDecimal(token);
    }
}
