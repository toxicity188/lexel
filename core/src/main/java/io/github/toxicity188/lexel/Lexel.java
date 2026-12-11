/*
 * This source file is part of Lexel.
 * Copyright (c) 2026 toxicity188
 * SPDX-License-Identifier: MIT
 * See LICENSE.md for the full license text.
 */

package io.github.toxicity188.lexel;

import io.github.toxicity188.lexel.config.*;
import io.github.toxicity188.lexel.context.Context;
import io.github.toxicity188.lexel.dictionary.Dictionary;
import io.github.toxicity188.lexel.exception.*;
import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.*;
import java.util.function.Function;
import net.kyori.adventure.text.*;
import net.kyori.adventure.text.minimessage.tag.resolver.*;
import org.jetbrains.annotations.Nullable;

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
    public static <P> LexelBuilder<P> builder() { return new LexelBuilder<>(); }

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
    public Dictionary<P> dictionary() { return dictionary; }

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
    public LexelBuilder<P> newBuilder() { return options.copy(); }

    static DecimalFormat decimalFormat(String pattern, Locale locale) {
        if (pattern.isBlank()) throw new IllegalArgumentException("Blank number format");
        return new DecimalFormat(pattern, DecimalFormatSymbols.getInstance(locale));
    }

    private static void validateNumberFormat(@Nullable String pattern, String location) {
        if (pattern == null) return;
        try {
            decimalFormat(pattern, Locale.ROOT);
        } catch (IllegalArgumentException failure) {
            throw new TemplateParseException("Invalid number format for " + location, failure);
        }
    }

    private final class Session {
        final P player;
        final Context context;
        final @org.jetbrains.annotations.Nullable Locale locale;
        final Deque<String> stack = new ArrayDeque<>();
        @Nullable String numberFormat = options.numberFormat;
        @Nullable Map<String, DecimalFormat> numberFormats;
        int expansions;
        Session(P player, Context context) {
            this.player = Objects.requireNonNull(player);
            this.context = Objects.requireNonNull(context);
            locale = options.locale.locale(player);
        }

        Component number(Number value) {
            if (numberFormat == null) return Component.text(value.toString());
            if (numberFormats == null) numberFormats = new HashMap<>();
            var format = numberFormats.computeIfAbsent(numberFormat,
                pattern -> decimalFormat(pattern, locale == null ? Locale.ROOT : locale));
            return Component.text(format.format(value));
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
            } finally { stack.removeLast(); }
        }
    }

    private final class Compiled implements ComponentTemplate<P> {
        final Function<Session,Component> plan;
        Compiled(Function<Session,Component> plan) { this.plan = plan; }

        Lexel<P> owner() { return Lexel.this; }

        public Component build(P player, Context context) { return plan.apply(new Session(player, context)); }
    }

    /**
     * Prepares MiniMessage source and compiles each bracket placeholder occurrence. Static templates
     * reuse their parsed component. Dynamic templates insert components while deserializing the
     * prepared markup for each render. Bracket placeholders are supported in visible text.
     * MiniMessage tag arguments, including hover text, reject bracket placeholders.
     * {@snippet :
     * var engine = Lexel.<String>builder().create();
     * var template = engine.parse("<yellow>Score: [molang:q.score]");
     * var result = template.build("Kai", Context.builder().put("score", 7).build());
     * }
     *
     * @param source the MiniMessage source, up to 65,536 characters
     * @return a reusable template linked to this engine
     * @throws io.github.toxicity188.lexel.exception.TemplateParseException if a Lexel limit is exceeded,
     *     a placeholder is invalid, or a reference cannot be resolved
     * @throws NullPointerException if the source is null
     * @throws net.kyori.adventure.text.minimessage.ParsingException if the configured MiniMessage rejects
     *     static markup
     * @since 1.0.0
     */
    public ComponentTemplate<P> parse(String source) { return new Compiled(compile(source, null)); }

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
     *     limit or has an invalid placeholder or reference
     * @throws NullPointerException if the definition is null
     * @throws net.kyori.adventure.text.minimessage.ParsingException if the configured MiniMessage rejects
     *     static markup in a variant
     * @since 1.0.0
     */
    public ComponentTemplate<P> parse(ComponentDefinition definition) {
        var pattern = definition.numberFormat();
        validateNumberFormat(pattern, "default definition");
        var fallback = compile(definition.value(), pattern);
        if (definition.lang().isEmpty()) return new Compiled(fallback);
        var variants = new HashMap<String,Function<Session,Component>>();
        definition.lang().forEach((tag, value) -> {
            var override = value.numberFormat();
            validateNumberFormat(override, "locale " + tag);
            variants.put(tag, compile(value.value(), override == null ? pattern : override));
        });
        return new Compiled(session -> {
            var locale = session.locale;
            return (locale == null ? fallback : variants.getOrDefault(locale.toLanguageTag(),
                variants.getOrDefault(locale.getLanguage(), fallback))).apply(session);
        });
    }

    private Function<Session,Component> compile(String source, @Nullable String pattern) {
        if (source.length() > 65536) throw new TemplateParseException("Template exceeds 65536 characters");
        String token;
        var lower = source.toLowerCase(Locale.ROOT);
        do { token = "lexel_" + UUID.randomUUID().toString().replace("-", "") + "_"; }
        while (lower.contains(token));
        final String prefix = token;
        var rewritten = new StringBuilder();
        var parts = new ArrayList<Function<Session,Component>>();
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
            if (c == '<' && i < source.length() && (Character.isLetter(source.charAt(i)) || source.charAt(i)=='/')) tag = true;
            if (c == '>' && quote == 0) tag = false;
            if (c != '[') { rewritten.append(c); continue; }
            int start = i;
            while (i < source.length() && (Character.isLetterOrDigit(source.charAt(i)) || source.charAt(i)=='_')) i++;
            if (i == start || i >= source.length() || source.charAt(i) != ':') {
                rewritten.append(source, start - 1, i);
                continue;
            }
            var kind = source.substring(start,i).toLowerCase(Locale.ROOT);
            int argument = ++i;
            int depth = 1;
            char string = 0;
            while (i < source.length() && depth > 0) {
                char ch = source.charAt(i++);
                if (ch == '\\' && i < source.length()) i++;
                else if (string != 0) { if (ch == string) string = 0; }
                else if (ch == '"' || ch == '\'') string = ch;
                else if (ch == '[' && ++depth > 64) throw new TemplateParseException("Placeholder nesting at " + start);
                else if (ch == ']') depth--;
            }
            if (depth != 0 || tag) throw new TemplateParseException("Unsupported or unterminated placeholder at " + (start-1) + " in " + source);
            var arg = source.substring(argument,i-1).replace("\\]", "]").replace("\\[", "[");
            rewritten.append('<').append(prefix).append(parts.size()).append('>');
            try {
                var resolver = resolve(kind, arg);
                var location = kind + ":" + arg + " at " + (start - 1);
                parts.add(session -> {
                    try { return resolver.apply(session); }
                    catch (DictionaryCycleException cycle) { throw cycle; }
                    catch (RuntimeException failure) {
                        throw new TemplateRenderException("Rendering " + location + " (locale " +
                            session.locale + ", dictionary " + session.stack + ")", failure);
                    }
                });
            }
            catch (RuntimeException ex) { throw new TemplateParseException(kind + ":" + arg + " at " + (start-1), ex); }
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

    private Function<Session,Component> resolve(String kind,String argument) {
        return switch (kind) {
            case "context" -> session -> {
                var value = session.context.get(argument);
                if (value instanceof ComponentLike component) return component.asComponent();
                if (value instanceof Number number) return session.number(number);
                if (value instanceof String || value instanceof Boolean || value instanceof Character)
                    return Component.text(value.toString());
                throw new TemplateRenderException("Missing or unsupported context value " + argument);
            };
            case "dict" -> {
                if (!keys.contains(argument)) throw new IllegalArgumentException("Unknown dictionary key " + argument);
                yield session -> session.reference(argument);
            }
            case "molang" -> {
                var expression = Molang.compile(argument, options.queries);
                yield session -> {
                    float result = expression.apply(session.player, session.context);
                    if (session.numberFormat != null) return session.number(result);
                    var text = result == 0 ? "0"
                        : new BigDecimal(Float.toString(result)).stripTrailingZeros().toPlainString();
                    return Component.text(text);
                };
            }

            default -> {
                var numeric = options.numericPlaceholders.get(kind);
                if (numeric != null) {
                    var callback = Objects.requireNonNull(numeric.compile(argument));
                    yield session -> session.number(Objects.requireNonNull(callback.apply(session.player, session.context)));
                }
                var resolver = options.placeholders.get(kind);
                if (resolver == null) throw new IllegalArgumentException("Unknown placeholder " + kind);
                var template = Objects.requireNonNull(resolver.compile(argument));
                yield session -> Objects.requireNonNull(template.build(session.player, session.context));
            }
        };
    }
}
