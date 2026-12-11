/*
 * This source file is part of Lexel.
 * Copyright (c) 2026 toxicity188
 * SPDX-License-Identifier: MIT
 * See LICENSE.md for the full license text.
 */

package io.github.toxicity188.lexel.localization;

import java.util.Locale;

/**
 * Supplies the locale used for server-side selection of localized template sources. The engine uses
 * the same resolved locale across all dictionary entries in a render.
 *
 * @param <P> the player type supplied by the engine
 * @since 1.0.0
 */
@FunctionalInterface
public interface LocaleProvider<P> {
    /**
     * Selects the locale for one top-level render.
     * {@snippet :
     * LocaleProvider<String> provider = name -> Locale.KOREA;
     * var engine = Lexel.<String>builder().localeProvider(provider).create();
     * }
     *
     * @param player the current player
     * @return the player's locale, or {@code null} to select default sources
     * @since 1.0.0
     */
    @org.jetbrains.annotations.Nullable Locale locale(P player);
}
