/*
 * This source file is part of Lexel.
 * Copyright (c) 2026 toxicity188
 * SPDX-License-Identifier: MIT
 * See LICENSE.md for the full license text.
 */

package io.github.toxicity188.lexel.exception;

/**
 * Signals that a dictionary reference repeats on the active render stack. The engine's diagnostic
 * includes the path to the repeated key.
 *
 * @since 1.0.0
 */
public class DictionaryCycleException extends TemplateRenderException {
    /**
     * Creates an exception with the supplied diagnostic.
     *
     * @param message the diagnostic message describing the cycle
     * @since 1.0.0
     */
    public DictionaryCycleException(String message) {
        super(message);
    }

    /**
     * Creates an exception with the supplied diagnostic and underlying cause.
     *
     * @param message the diagnostic message describing the cycle
     * @param cause the underlying failure, or {@code null} if unavailable
     * @since 1.0.0
     */
    public DictionaryCycleException(String message, Throwable cause) {
        super(message, cause);
    }
}
