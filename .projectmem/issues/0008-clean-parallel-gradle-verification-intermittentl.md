# #0008 Clean parallel Gradle verification intermittently fails Bukkit PapiTest with NoClassDefFoundError; inspect the missing class and the test task classpaths.

- 2026-12-08T14:45:40Z `issue`: Clean parallel Gradle verification intermittently fails Bukkit PapiTest with NoClassDefFoundError; inspect the missing class and the test task classpaths. [bukkit/src/test/java/io/github/toxicity188/lexel/bukkit/PapiTest.java:31]
- 2026-12-08T14:49:48Z `fix`: The failure occurred while a separate PAPIComponents change was in progress. After those changes landed in the working tree, all three platform test tasks and two forced clean full builds passed. No extra dependency was added for this issue. [bukkit/src/test/java/io/github/toxicity188/lexel/bukkit/PapiTest.java:31]
