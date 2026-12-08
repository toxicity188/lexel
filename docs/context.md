# context

Build a shallow snapshot with `Context.builder().put("score", 7).build()`. Keys are case-sensitive. Null keys and values are invalid. Typed lookups return null for absent keys and throw ClassCastException for incompatible values. Arbitrary objects are available to callbacks. Visible context placeholders accept strings, characters, numbers, booleans and ComponentLike.
