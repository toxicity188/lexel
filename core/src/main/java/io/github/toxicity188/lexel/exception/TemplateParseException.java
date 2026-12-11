/*
 * This source file is part of Lexel.
 * Copyright (c) 2026 toxicity188
 * SPDX-License-Identifier: MIT
 * See LICENSE.md for the full license text.
 */

package io.github.toxicity188.lexel.exception;

/**
 * Signals a failure while preparing a template or resolving its bracket placeholder registrations.
 *
 * @since 1.0.0
 */
public class TemplateParseException extends LexelException {
    /**
     * Creates an exception with the supplied diagnostic.
     *
     * @param message the diagnostic message for the source or placeholder
     * @since 1.0.0
     */
    public TemplateParseException(String message) {
        super(message);
    }

    /**
     * Creates an exception with the supplied diagnostic and underlying cause.
     *
     * @param message the diagnostic message for the source or placeholder
     * @param cause the underlying failure, or {@code null} if unavailable
     * @since 1.0.0
     */
    public TemplateParseException(String message, Throwable cause) {
        super(message, cause);
    }
}
