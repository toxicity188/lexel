/*
 * This source file is part of Lexel.
 * Copyright (c) 2026 toxicity188
 * SPDX-License-Identifier: MIT
 * See LICENSE.md for the full license text.
 */

package io.github.toxicity188.lexel;

import java.io.IOException;
import java.math.BigDecimal;
import java.util.*;
import io.github.toxicity188.lexel.exception.*;
import io.github.toxicity188.lexel.molang.QueryProvider;
import net.kyori.adventure.text.Component;
import org.redlance.mocha.parser.MolangParser;
import org.redlance.mocha.runtime.MolangInterpreter;
import org.redlance.mocha.runtime.value.*;

/**
 * Compiles scalar MoLang placeholders and evaluates them with invocation-local query bindings.
 *
 * @since 1.0.0
 */
final class Molang {
    private Molang() {}

    /**
     * Parses a bounded scalar source once. Each build evaluates the parsed expressions with a fresh
     * interpreter and formats a finite float as locale-independent text.
     *
     * @param <P> the player type supplied to query providers
     * @param source the scalar MoLang expression
     * @param queries the registered query providers used for fallback lookup
     * @return the template that evaluates and formats the expression
     * @throws TemplateParseException if the source violates the length or scalar restrictions, or the
     *     parser reports an I/O failure
     * @since 1.0.0
     */
    static <P> ComponentTemplate<P> compile(String source, Map<String,QueryProvider<P>> queries) {
        if (source.isBlank() || source.length() > 256 || source.contains("["))
            throw new TemplateParseException("Expected a scalar expression of 1 to 256 characters");
        try (var parser = MolangParser.parser(source)) {
            var expressions = List.copyOf(parser.parseAll());
            return (player, context) -> {
                ObjectValue query = key -> {
                    var value = context.get(key);
                    if (value == null) {
                        for (var entry : context.values().entrySet()) {
                            if (!entry.getKey().equalsIgnoreCase(key)) continue;
                            if (value != null) throw new TemplateRenderException("Ambiguous context query " + key);
                            value = entry.getValue();
                        }
                    }
                    double number;
                    if (value instanceof Number n) number = n.doubleValue();
                    else if (value instanceof Boolean b) number = b ? 1 : 0;
                    else {
                        var provider = queries.get(key);
                        if (provider == null) throw new TemplateRenderException("Unknown numeric query " + key);
                        number = provider.evaluate(player, context);
                    }
                    if (!Float.isFinite((float)number)) throw new TemplateRenderException("Non-finite query " + key);
                    return ObjectProperty.property(Value.of(number), false);
                };
                try {
                    var interpreter = MolangInterpreter.standard().evaluationLimit(4096)
                        .handleEvaluationLimit(error -> { throw error; });
                    float result = interpreter.eval(expressions, scope -> {
                        scope.set("q", query);
                        scope.set("query", query);
                    });
                    if (!Float.isFinite(result)) throw new TemplateRenderException("Non-finite result");
                    return Component.text(result == 0 ? "0" : new BigDecimal(Float.toString(result)).stripTrailingZeros().toPlainString());
                } catch (RuntimeException ex) { throw new TemplateRenderException("Evaluating " + source, ex); }
            };
        } catch (IOException ex) { throw new TemplateParseException("Parsing " + source, ex); }
    }
}
