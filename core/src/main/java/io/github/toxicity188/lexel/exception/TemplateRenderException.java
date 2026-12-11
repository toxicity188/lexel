/*
 * This source file is part of Lexel.
 * Copyright (c) 2026 toxicity188
 * SPDX-License-Identifier: MIT
 * See LICENSE.md for the full license text.
 */

package io.github.toxicity188.lexel.exception;

/**
 * Signals a failure while rendering an engine-owned placeholder or following a dictionary reference.
 * A cause can carry the original callback or evaluation failure.
 *
 * @since 1.0.0
 */
public class TemplateRenderException extends LexelException {
    /**
     * Creates an exception with the supplied diagnostic.
     *
     * @param message the diagnostic message for the render failure
     * @since 1.0.0
     */
    public TemplateRenderException(String message) {
        super(message);
    }

    /**
     * Creates an exception with the supplied diagnostic and underlying cause.
     *
     * @param message the diagnostic message for the render failure
     * @param cause the underlying failure, or {@code null} if unavailable
     * @since 1.0.0
     */
    public TemplateRenderException(String message, Throwable cause) {
        super(message, cause);
    }
}
