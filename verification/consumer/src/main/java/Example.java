/*
 * This source file is part of Lexel.
 * Copyright (c) 2026 toxicity188
 * SPDX-License-Identifier: MIT
 * See LICENSE.md for the full license text.
 */

import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import io.github.toxicity188.lexel.ComponentTemplate;
import io.github.toxicity188.lexel.Lexel;
import io.github.toxicity188.lexel.gson.LexelGson;
import net.kyori.adventure.text.Component;

public final class Example {
    public static void main(String[] args) {
        var engine = Lexel.<Integer>builder().registerQuery("score", (p,c) -> p).create();
        var type = new TypeToken<ComponentTemplate<Integer>>() {};
        var binder = LexelGson.registerTemplates(new GsonBuilder(), engine, type).create();
        var template = binder.fromJson("\"[molang:q.score + 1]\"", type);
        if (!template.build(6).compact().equals(Component.text("7")))
            throw new AssertionError("Unexpected component");
    }
}
