# component-template

Compile once with `engine.parse(source)` and call `template.build(player, context)` for each recipient. Static templates reuse their component. Dynamic templates deserialize prepared MiniMessage markup with invocation-local component insertion tags. Reuse across threads requires thread-safe callbacks and platform access.
