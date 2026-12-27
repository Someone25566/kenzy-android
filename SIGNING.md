# Signing this app

The keystore is not in this repository and the passwords are not in the code.

`app/build.gradle.kts` reads them from the environment when it builds a release:

```
export KENZY_STORE_PASSWORD='...'
export KENZY_KEY_PASSWORD='...'
./gradlew assembleRelease
```

The keystore path and alias are in the same `signingConfigs` block; point `storeFile`
at your own `.p12`/`.jks` and set `keyAlias` to your key's alias.

Never commit the keystore or its passwords. A published keystore password lets
anyone sign an update that Android will install over this app.
