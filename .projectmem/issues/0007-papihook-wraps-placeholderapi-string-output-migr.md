# #0007 PapiHook wraps PlaceholderAPI string output. Migrate to the Component overload provided by PlaceholderAPI 2.12.3.

- 2026-12-08T14:45:11Z `issue`: PapiHook wraps PlaceholderAPI string output. Migrate to the Component overload provided by PlaceholderAPI 2.12.3. [bukkit/src/main/java/io/github/toxicity188/lexel/bukkit/PapiHook.java:32]
- 2026-12-08T14:47:52Z `attempt`: Use PAPIComponents with a compiled placeholder component and link the optional method at registration. The Bukkit check and Javadoc tasks passed. (worked)
- 2026-12-08T14:48:07Z `fix`: PapiHook returns the Adventure component from PAPIComponents. PapiTest verifies style and literal text, and :bukkit:check passes with and without the PAPI JAR. :bukkit:javadoc passes. [bukkit/src/main/java/io/github/toxicity188/lexel/bukkit/PapiHook.java:32]
