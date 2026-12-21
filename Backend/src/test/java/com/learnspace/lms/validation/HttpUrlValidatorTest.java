package com.learnspace.lms.validation;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class HttpUrlValidatorTest {

    private final HttpUrlValidator validator =
            new HttpUrlValidator();

    @Test
    void shouldAcceptNull() {
        assertTrue(validator.isValid(null, null));
    }

    @Test
    void shouldAcceptHttpsUrl() {
        assertTrue(validator.isValid(
                "https://example.com/image.jpg", null
        ));
    }

    @Test
    void shouldAcceptHttpUrl() {
        assertTrue(validator.isValid(
                "http://example.com/video.mp4", null
        ));
    }

    @Test
    void shouldAcceptUppercaseScheme() {
        assertTrue(validator.isValid(
                "HTTPS://example.com/resource.pdf", null
        ));
    }

    @Test
    void shouldAcceptUrlWithQueryParameters() {
        assertTrue(validator.isValid(
                "https://example.com/video?id=123&quality=hd",
                null
        ));
    }

    @Test
    void shouldAcceptUrlWithFragment() {
        assertTrue(validator.isValid(
                "https://example.com/document#section1", null
        ));
    }

    @Test
    void shouldAcceptValidExplicitPort() {
        assertTrue(validator.isValid(
                "https://example.com:8443/resource", null
        ));
    }

    @Test
    void shouldAcceptEncodedWhitespace() {
        assertTrue(validator.isValid(
                "https://example.com/my%20document.pdf", null
        ));
    }

    @Test
    void shouldAcceptIpv4Host() {
        assertTrue(validator.isValid(
                "http://192.0.2.1/resource", null
        ));
    }

    @Test
    void shouldAcceptIpv6Host() {
        assertTrue(validator.isValid(
                "http://[2001:db8::1]/resource", null
        ));
    }

    @Test
    void shouldAcceptMaximumLengthUrl() {

        String prefix = "https://example.com/";

        String url = prefix
                + "a".repeat(2048 - prefix.length());

        assertEquals(2048, url.length());
        assertTrue(validator.isValid(url, null));
    }

    @Test
    void shouldRejectEmptyString() {
        assertFalse(validator.isValid("", null));
    }

    @Test
    void shouldRejectBlankString() {
        assertFalse(validator.isValid("   ", null));
    }

    @Test
    void shouldRejectLeadingWhitespace() {
        assertFalse(validator.isValid(
                " https://example.com", null
        ));
    }

    @Test
    void shouldRejectTrailingWhitespace() {
        assertFalse(validator.isValid(
                "https://example.com ", null
        ));
    }

    @Test
    void shouldRejectRelativeUrl() {
        assertFalse(validator.isValid(
                "/images/course.jpg", null
        ));
    }

    @Test
    void shouldRejectUrlWithoutScheme() {
        assertFalse(validator.isValid(
                "example.com/resource", null
        ));
    }

    @Test
    void shouldRejectProtocolRelativeUrl() {
        assertFalse(validator.isValid(
                "//example.com/resource", null
        ));
    }

    @Test
    void shouldRejectFtpUrl() {
        assertFalse(validator.isValid(
                "ftp://example.com/resource", null
        ));
    }

    @Test
    void shouldRejectJavascriptUrl() {
        assertFalse(validator.isValid(
                "javascript:alert(1)", null
        ));
    }

    @Test
    void shouldRejectFileUrl() {
        assertFalse(validator.isValid(
                "file:///example/document.pdf", null
        ));
    }

    @Test
    void shouldRejectDataUrl() {
        assertFalse(validator.isValid(
                "data:text/plain,example", null
        ));
    }

    @Test
    void shouldRejectMissingHost() {
        assertFalse(validator.isValid(
                "https:///resource.pdf", null
        ));
    }

    @Test
    void shouldRejectOpaqueHttpUri() {
        assertFalse(validator.isValid(
                "http:example.com", null
        ));
    }

    @Test
    void shouldRejectEmbeddedCredentials() {
        assertFalse(validator.isValid(
                "https://user:password@example.com/resource",
                null
        ));
    }

    @Test
    void shouldRejectEmbeddedUsername() {
        assertFalse(validator.isValid(
                "https://user@example.com/resource", null
        ));
    }

    @Test
    void shouldRejectZeroPort() {
        assertFalse(validator.isValid(
                "https://example.com:0/resource", null
        ));
    }

    @Test
    void shouldRejectPortAboveMaximum() {
        assertFalse(validator.isValid(
                "https://example.com:65536/resource", null
        ));
    }

    @Test
    void shouldRejectNegativePort() {
        assertFalse(validator.isValid(
                "https://example.com:-1/resource", null
        ));
    }

    @Test
    void shouldRejectMalformedHost() {
        assertFalse(validator.isValid(
                "https://invalid_host.com/resource", null
        ));
    }

    @Test
    void shouldRejectUnencodedWhitespace() {
        assertFalse(validator.isValid(
                "https://example.com/my document.pdf", null
        ));
    }

    @Test
    void shouldRejectInvalidPercentEncoding() {
        assertFalse(validator.isValid(
                "https://example.com/resource%ZZ", null
        ));
    }

    @Test
    void shouldRejectControlCharacters() {
        assertFalse(validator.isValid(
                "https://example.com/\nresource", null
        ));
    }

    @Test
    void shouldRejectMalformedIpv6Host() {
        assertFalse(validator.isValid(
                "http://[invalid]/resource", null
        ));
    }

    @Test
    void shouldRejectUrlExceedingMaximumLength() {

        String prefix = "https://example.com/";

        String url = prefix
                + "a".repeat(2049 - prefix.length());

        assertEquals(2049, url.length());
        assertFalse(validator.isValid(url, null));
    }
}