/*
 * This source file is part of Lexel.
 * Copyright (c) 2026 toxicity188
 * SPDX-License-Identifier: MIT
 * See LICENSE.md for the full license text.
 */

package io.github.toxicity188.lexel.exception;

/**
 * Base unchecked exception for failures reported by the Lexel engine.
 *
 * @since 1.0.0
 */
public class LexelException extends RuntimeException {
    /**
     * Creates an exception with the supplied diagnostic.
     *
     * @param message the diagnostic message
     * @since 1.0.0
     */
    public LexelException(String message) {
        super(message);
    }

    /**
     * Creates an exception with the supplied diagnostic and underlying cause.
     *
     * @param message the diagnostic message
     * @param cause the underlying failure, or {@code null} if unavailable
     * @since 1.0.0
     */
    public LexelException(String message, Throwable cause) {
        super(message, cause);
    }
}
