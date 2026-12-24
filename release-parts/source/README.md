Public error archive Android integration, v1.2.63/code84.

PublicErrors.java uses Android APIs and the existing package-private CatButtons.ensure(Button). Compile against Android35, exclude the compile-only CatButtons stub from the shipped DEX, D8 with min-api30, and merge the resulting PublicErrors smali into the current classes3 DEX. Apply integration.patch against the disassembly of released v1.2.62. Update binary manifest to version1.2.63/code84, preserve every resource/library entry, zipalign16KB and sign with the existing key. Never commit signing keys.

PublicErrorsTest runs the actual new Java nickname/redaction code and public read-only API with JVM Handler/Looper adapters and org.json. It does not simulate Android UI. Certificate fingerprint/byte checks and roundtrip comparison retained195 existing classes unchanged and changed only3 integration/version classes, plus21 new report classes. Physical Android UI/gesture validation remains outstanding.
