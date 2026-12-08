# localization

Supply a nullable locale through `localeProvider`. A ComponentDefinition contains a default source and a map of LocalizedDefinition values. For ko-KR, the engine tries ko-KR, ko and then the default. Each nested entry performs its own selection with the original locale. Tags accept hyphens and underscores. Duplicate normalized keys fail. Client-side Adventure translations remain translatable components.
