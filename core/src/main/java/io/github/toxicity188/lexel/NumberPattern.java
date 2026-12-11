/*
 * This source file is part of Lexel.
 * Copyright (c) 2026 toxicity188
 * SPDX-License-Identifier: MIT
 * See LICENSE.md for the full license text.
 */

package io.github.toxicity188.lexel;

import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.Locale;

/**
 * Compiles a pattern once and creates independent formatters for render sessions.
 */
final class NumberPattern {
    private final String pattern;
    private final DecimalFormat prototype;

    NumberPattern(String pattern) {
        if (pattern.isBlank()) throw new IllegalArgumentException("Blank number format");
        this.pattern = pattern;
        prototype = new DecimalFormat(pattern, DecimalFormatSymbols.getInstance(Locale.ROOT));
    }

    String pattern() {
        return pattern;
    }

    DecimalFormat formatter(Locale locale) {
        var formatter = (DecimalFormat) prototype.clone();
        if (!Locale.ROOT.equals(locale)) formatter.setDecimalFormatSymbols(DecimalFormatSymbols.getInstance(locale));
        return formatter;
    }
}
