# #0010 LexelGaml and LexelGson template deserializers bypass host ComponentDefinition adapters.

- 2026-12-13T10:39:20Z `issue`: LexelGaml and LexelGson template deserializers bypass host ComponentDefinition adapters.
- 2026-12-13T10:42:35Z `attempt`: Delegate via context.deserialize and add a lower-priority hierarchy deserializer for the final definition record. :gaml:test passed. (worked)
- 2026-12-13T10:42:38Z `fix`: BindingTest.nestedTemplatesUseHostDefinitions failed for both registration orders before the change. Both now pass alongside template-only shorthand, exact tokens and numeric formatting.
