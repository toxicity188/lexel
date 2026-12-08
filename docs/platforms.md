# platforms

Use `BukkitLexel.builder().placeholderAPI().create()` on Paper 26.3 (Java 25). Player fields are name, display_name, uuid and world. Health and level queries are numeric. Optional PlaceholderAPI output is plain text. Missing plugins produce a warning and leave papi unregistered. The Velocity module targets the 3.5.0-SNAPSHOT API. `VelocityLexel.builder().create()` supports name, uuid, server and locale. An absent server renders empty text. Call on threads permitted by your platform. These libraries do not send messages or schedule callbacks.
