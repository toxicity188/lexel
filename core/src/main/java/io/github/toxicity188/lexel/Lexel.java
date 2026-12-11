/*
 * This source file is part of Lexel.
 * Copyright (c) 2026 toxicity188
 * SPDX-License-Identifier: MIT
 * See LICENSE.md for the full license text.
 */

package io.github.toxicity188.lexel;

import io.github.toxicity188.lexel.config.ComponentDefinition;
import io.github.toxicity188.lexel.context.Context;
import io.github.toxicity188.lexel.dictionary.Dictionary;
import io.github.toxicity188.lexel.exception.DictionaryCycleException;
import io.github.toxicity188.lexel.exception.TemplateParseException;
import io.github.toxicity188.lexel.exception.TemplateRenderException;
import io.github.toxicity188.lexel.placeholder.BuiltinPlaceholders;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.ComponentLike;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.jetbrains.annotations.Nullable;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.text.DecimalFormat;
import java.util.*;
import java.util.function.Function;

/**
 * Compiles reusable Adventure component templates from MiniMessage and Lexel placeholders.
 * An engine snapshots its configuration and can be used concurrently when supplied callbacks
 * and platform access support the caller's threading model. Each template invocation resolves
 * its locale once and keeps render state local to that invocation.
 *
 * @param <P> the player type passed to templates and callbacks
 * @since 1.0.0
 */
public final class Lexel<P> {
    /**
     * The default DecimalFormat pattern used by a new builder.
     *
     * @since 1.0.1
     */
    public static final String DEFAULT_NUMBER_FORMAT = "#,##0.##";

    private static final String FORMAT_SUFFIX = "|format=";

    private final LexelBuilder<P> options;
    private final Set<String> keys;
    private final Dictionary<P> dictionary;

    Lexel(LexelBuilder<P> options) {
        this.options = options;
        var definitions = options.dictionary.definitions();
        keys = definitions.keySet();
        var linked = new LinkedHashMap<String, ComponentTemplate<P>>();
        definitions.forEach((key, factory) -> linked.put(key, factory.apply(this)));
        dictionary = new Dictionary<>(linked);
    }

    /**
     * Starts a configuration with built-in context, dictionary, and MoLang placeholders.
     * {@snippet :
     * var engine = Lexel.<String>builder().create();
     * var template = engine.parse("<green>Hello");
     * }
     *
     * @param <P> the player type used by the new engine
     * @return a new mutable builder with standard MiniMessage and default-language rendering
     * @since 1.0.0
     */
    public static <P> LexelBuilder<P> builder() {
        return new LexelBuilder<>();
    }

    /**
     * Returns the dictionary linked to this engine. A template retrieved directly from the dictionary
     * starts its own render when built.
     * {@snippet :
     * var engine = Lexel.<String>builder()
     *     .dictionary(d -> d.put("greeting", "Hello"))
     *     .create();
     * var hasGreeting = engine.dictionary().contains("greeting"); // true
     * }
     *
     * @return the engine's immutable dictionary snapshot
     * @since 1.0.0
     */
    public Dictionary<P> dictionary() {
        return dictionary;
    }

    /**
     * Copies engine settings and original dictionary registrations. Creating another engine from the copy
     * links source definitions against the new dictionary. Caller-provided callbacks are shared.
     * {@snippet :
     * var engine = Lexel.<String>builder()
     *     .dictionary(d -> d.put("greeting", "Hello"))
     *     .create();
     * var updated = engine.newBuilder()
     *     .dictionary(d -> d.remove("greeting").put("greeting", "Welcome"))
     *     .create();
     * }
     *
     * @return an independent mutable builder
     * @since 1.0.0
     */
    public LexelBuilder<P> newBuilder() {
        return options.copy();
    }

    /**
     * Returns the default pattern captured when this engine was created.
     *
     * @return the DecimalFormat pattern, or {@code null} if the engine default is disabled
     * @since 1.0.1
     */
    public @Nullable String numberFormat() {
        return options.numberFormat == null ? null : options.numberFormat.pattern();
    }

    private static @Nullable NumberPattern compileNumberPattern(@Nullable String pattern, String location) {
        if (pattern == null) return null;
        try {
            return new NumberPattern(pattern);
        } catch (IllegalArgumentException failure) {
            throw new TemplateParseException("Invalid number format for " + location, failure);
        }
    }

    private final class Session {
        final P player;
        final Context context;
        final @Nullable Locale locale;
        final Deque<String> stack = new ArrayDeque<>();
        @Nullable NumberPattern numberFormat = options.numberFormat;
        @Nullable Map<String, DecimalFormat> numberFormats;
        int expansions;

        Session(P player, Context context) {
            this.player = Objects.requireNonNull(player);
            this.context = Objects.requireNonNull(context);
            locale = options.locale.locale(player);
        }

        Component number(Number value, @Nullable NumberPattern override) {
            if (!(value instanceof BigInteger || value instanceof BigDecimal) && !Double.isFinite(value.doubleValue())) {
                throw new TemplateRenderException("Non-finite numeric placeholder result");
            }
            var active = override == null ? numberFormat : override;
            if (active == null) return Component.text(value.toString());
            if (numberFormats == null) numberFormats = new HashMap<>();
            var formatter = numberFormats.computeIfAbsent(active.pattern(),
                ignored -> active.formatter(locale == null ? Locale.ROOT : locale));
            // Widening a float to double exposes digits beyond the float's decimal precision.
            var decimal = value instanceof Float floatValue && floatValue != 0
                ? new BigDecimal(Float.toString(floatValue)) : value;
            return Component.text(formatter.format(decimal));
        }

        Component reference(String key) {
            if (stack.contains(key))
                throw new DictionaryCycleException(String.join(" -> ", stack) + " -> " + key);
            if (stack.size() >= 64 || ++expansions > 4096)
                throw new TemplateRenderException("Dictionary limit at " + key);
            stack.addLast(key);
            try {
                var target = Objects.requireNonNull(dictionary.get(key));
                if (target instanceof Lexel<?>.Compiled compiled && compiled.owner() == Lexel.this) {
                    @SuppressWarnings("unchecked") var local = (Compiled) compiled;
                    return local.plan.apply(this);
                }
                return Objects.requireNonNull(target.build(player, context));
            } finally {
                stack.removeLast();
            }
        }
    }

    private final class Compiled implements ComponentTemplate<P> {
        final Function<Session, Component> plan;

        Compiled(Function<Session, Component> plan) {
            this.plan = plan;
        }

        Lexel<P> owner() {
            return Lexel.this;
        }

        public Component build(P player, Context context) {
            return plan.apply(new Session(player, context));
        }
    }

    /**
     * Prepares MiniMessage source and compiles each bracket placeholder occurrence. Static templates
     * reuse their parsed component. Dynamic templates insert components while deserializing the
     * prepared markup for each render. Bracket placeholders are supported in visible text.
     * MiniMessage tag arguments, including hover text, reject bracket placeholders. Numeric
     * placeholders can override the active pattern with {@code [context:total|format="#,##0.00"]}.
     * {@snippet :
     * var engine = Lexel.<String>builder().create();
     * var template = engine.parse("<yellow>Score: [molang:q.score]");
     * var result = template.build("Kai", Context.builder().put("score", 7).build());
     * }
     *
     * @param source the MiniMessage source, up to 65,536 characters
     * @return a reusable template linked to this engine
     * @throws io.github.toxicity188.lexel.exception.TemplateParseException if a Lexel limit is exceeded,
     *                                                                      a placeholder is invalid, or a reference cannot be resolved
     * @throws NullPointerException                                         if the source is null
     * @throws net.kyori.adventure.text.minimessage.ParsingException        if the configured MiniMessage rejects
     *                                                                      static markup
     * @since 1.0.0
     */
    public ComponentTemplate<P> parse(String source) {
        return new Compiled(compile(source, null));
    }

    /**
     * Compiles the default source and every translation up front. Each render selects the exact
     * canonical locale tag first, then the language tag, then the default source. Translations inherit
     * the definition pattern when omitted. Dictionary references inherit the active pattern and locale
     * and select their own variants and overrides.
     * {@snippet :
     * var engine = Lexel.<String>builder().localeProvider(name -> Locale.KOREA).create();
     * var definition = new ComponentDefinition("Hello", Map.of(
     *     "ko_kr", new LocalizedDefinition("안녕하세요")));
     * var result = engine.parse(definition).build("Kai");
     * }
     *
     * @param definition the default source and optional translated sources
     * @return a reusable template linked to this engine
     * @throws io.github.toxicity188.lexel.exception.TemplateParseException if a source violates a Lexel
     *                                                                      limit or has an invalid placeholder, pattern, or reference
     * @throws NullPointerException                                         if the definition is null
     * @throws net.kyori.adventure.text.minimessage.ParsingException        if the configured MiniMessage rejects
     *                                                                      static markup in a variant
     * @since 1.0.0
     */
    public ComponentTemplate<P> parse(ComponentDefinition definition) {
        var pattern = compileNumberPattern(definition.numberFormat(), "default definition");
        var fallback = compile(definition.value(), pattern);
        if (definition.lang().isEmpty()) return new Compiled(fallback);
        var variants = new HashMap<String, Function<Session, Component>>();
        definition.lang().forEach((tag, value) -> {
            var override = compileNumberPattern(value.numberFormat(), "locale " + tag);
            variants.put(tag, compile(value.value(), override == null ? pattern : override));
        });
        return new Compiled(session -> {
            var locale = session.locale;
            return (locale == null ? fallback : variants.getOrDefault(locale.toLanguageTag(),
                variants.getOrDefault(locale.getLanguage(), fallback))).apply(session);
        });
    }

    private Function<Session, Component> compile(String source, @Nullable NumberPattern pattern) {
        if (source.length() > 65536) throw new TemplateParseException("Template exceeds 65536 characters");
        String token;
        var lower = source.toLowerCase(Locale.ROOT);
        do {
            token = "lexel_" + UUID.randomUUID().toString().replace("-", "") + "_";
        }
        while (lower.contains(token));
        final String prefix = token;
        var rewritten = new StringBuilder();
        var parts = new ArrayList<Function<Session, Component>>();
        boolean tag = false;
        char quote = 0;
        for (int i = 0; i < source.length();) {
            char c = source.charAt(i++);
            if (c == '\\' && i < source.length()) {
                char next = source.charAt(i++);
                if (next != '[' && next != ']') rewritten.append(c);
                rewritten.append(next);
                continue;
            }
            if (tag && (c == '"' || c == '\'')) {
                if (quote == c) quote = 0;
                else if (quote == 0) quote = c;
            }
            if (c == '<' && i < source.length() && (Character.isLetter(source.charAt(i)) || source.charAt(i) == '/')) tag = true;
            if (c == '>' && quote == 0) tag = false;
            if (c != '[') {
                rewritten.append(c);
                continue;
            }
            int start = i;
            while (i < source.length() && (Character.isLetterOrDigit(source.charAt(i)) || source.charAt(i) == '_')) i++;
            if (i == start || i >= source.length() || source.charAt(i) != ':') {
                rewritten.append(source, start - 1, i);
                continue;
            }
            var kind = source.substring(start, i).toLowerCase(Locale.ROOT);
            int argument = ++i;
            int format = -1;
            int depth = 1;
            char string = 0;
            while (i < source.length() && depth > 0) {
                char ch = source.charAt(i++);
                if (ch == '\\' && i < source.length()) i++;
                else if (string != 0) {
                    if (ch == string) string = 0;
                } else if (ch == '"' || ch == '\'') string = ch;
                else if (ch == '[' && ++depth > 64) throw new TemplateParseException("Placeholder nesting at " + start);
                else if (ch == ']') depth--;
                else if (ch == '|' && depth == 1 && format < 0 && source.startsWith(FORMAT_SUFFIX, i - 1)) {
                    format = i - 1;
                }
            }
            if (depth != 0 || tag) throw new TemplateParseException("Unsupported or unterminated placeholder at " + (start - 1) + " in " + source);
            var arg = source.substring(argument, format < 0 ? i - 1 : format).replace("\\]", "]").replace("\\[", "[");
            rewritten.append('<').append(prefix).append(parts.size()).append('>');
            try {
                var override = format < 0 ? null : inlinePattern(source, format + FORMAT_SUFFIX.length(), i - 1);
                var resolver = resolve(kind, arg, override);
                var location = kind + ":" + arg + " at " + (start - 1);
                parts.add(session -> {
                    try {
                        return resolver.apply(session);
                    } catch (DictionaryCycleException cycle) {
                        throw cycle;
                    } catch (RuntimeException failure) {
                        throw new TemplateRenderException("Rendering " + location + " (locale " +
                            session.locale + ", dictionary " + session.stack + ")", failure);
                    }
                });
            } catch (RuntimeException ex) {
                throw new TemplateParseException(kind + ":" + arg + " at " + (start - 1), ex);
            }
        }
        var markup = rewritten.toString();
        if (parts.isEmpty()) {
            var component = options.mini.deserialize(markup);
            return session -> component;
        }
        return session -> {
            var inherited = session.numberFormat;
            if (pattern != null) session.numberFormat = pattern;
            try {
                var tags = TagResolver.builder();
                for (int i = 0; i < parts.size(); i++) {
                    tags.resolver(Placeholder.component(prefix + i, parts.get(i).apply(session)));
                }
                return options.mini.deserialize(markup, tags.build());
            } finally {
                session.numberFormat = inherited;
            }
        };
    }

    private static NumberPattern inlinePattern(String source, int start, int end) {
        if (end - start < 2 || source.charAt(start) != '"' || source.charAt(end - 1) != '"') {
            throw new IllegalArgumentException("Expected a double-quoted number format");
        }
        var pattern = new StringBuilder(end - start - 2);
        for (int i = start + 1; i < end - 1; i++) {
            char ch = source.charAt(i);
            if (ch == '"') throw new IllegalArgumentException("Unescaped quote in number format");
            if (ch == '\\') {
                if (++i >= end - 1) throw new IllegalArgumentException("Incomplete escape in number format");
                ch = source.charAt(i);
                if (ch != '\\' && ch != '"') throw new IllegalArgumentException("Invalid escape in number format");
            }
            pattern.append(ch);
        }
        return new NumberPattern(pattern.toString());
    }

    private Function<Session, Component> resolve(String kind, String argument, @Nullable NumberPattern override) {
        return switch (kind) {
            case BuiltinPlaceholders.CONTEXT -> session -> {
                var value = session.context.get(argument);
                if (override == null && value instanceof ComponentLike component) return component.asComponent();
                if (value instanceof Number number) return session.number(number, override);
                if (override != null) throw new TemplateRenderException("Expected a numeric context value " + argument);
                if (value instanceof String || value instanceof Boolean || value instanceof Character)
                    return Component.text(value.toString());
                throw new TemplateRenderException("Missing or unsupported context value " + argument);
            };
            case BuiltinPlaceholders.DICTIONARY -> {
                if (override != null) throw new IllegalArgumentException("Number format requires a numeric placeholder");
                if (!keys.contains(argument)) throw new IllegalArgumentException("Unknown dictionary key " + argument);
                yield session -> session.reference(argument);
            }
            case BuiltinPlaceholders.MOLANG -> {
                var expression = Molang.compile(argument, options.queries);
                yield session -> {
                    float result = expression.apply(session.player, session.context);
                    if (override != null || session.numberFormat != null) return session.number(result, override);
                    var text = result == 0 ? "0"
                        : new BigDecimal(Float.toString(result)).stripTrailingZeros().toPlainString();
                    return Component.text(text);
                };
            }

            default -> {
                var numeric = options.numericPlaceholders.get(kind);
                if (numeric != null) {
                    var callback = Objects.requireNonNull(numeric.compile(argument));
                    yield session -> session.number(Objects.requireNonNull(callback.apply(session.player, session.context)), override);
                }
                if (override != null) throw new IllegalArgumentException("Number format requires a numeric placeholder");
                var resolver = options.placeholders.get(kind);
                if (resolver == null) throw new IllegalArgumentException("Unknown placeholder " + kind);
                var template = Objects.requireNonNull(resolver.compile(argument));
                yield session -> Objects.requireNonNull(template.build(session.player, session.context));
            }
        };
    }
}
