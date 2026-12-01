# Signing: Play App Signing with the existing release key

For the developer. You do the Console steps yourself.

## Decision

Play App Signing must use the **existing release key**, not a new one Google generates. Then a Raabta installed from GitHub and one installed from Google Play are signed by the same certificate, so each source can update the other.

Play re-signs every APK it delivers with the app-signing key. You sign the uploaded bundle with a separate **upload key**.

You cannot change this choice after a release goes to open testing or production. Decide before the first upload. Source: [Play App Signing help](https://support.google.com/googleplay/android-developer/answer/9842756).

The certificate that must end up as the app-signing key:

```
SHA-256  6578512c6e6129c387daf0c55cbb7ffb9fdc0f6d1f69a1b3b014a36df40178d0
```

Never write the keystore path, alias or passwords in the repo or in docs. They live in `keystore.properties`, which is gitignored.

## Steps

1. **Generate an upload key.** It must be RSA, at least 2048 bits, and a different key from the release key.

   ```
   keytool -genkeypair -v -keystore ~/raabta-upload.jks -alias upload -keyalg RSA -keysize 4096 -validity 10000
   ```

   Keep it outside the repo.

2. **Create the app** in Play Console. Package name `com.hotmail.arehmananis.raabta`. See the [console checklist](console-checklist.md).

3. **Open Play App Signing.** In Play Console go to the app, then Test and release → App integrity → App signing (the menu wording can change). Choose **Use a different key**, then **Export and upload a key from Java keystore**.

4. **Download the PEPK tool and the encryption key** from that same Console screen.

5. **Run the PEPK command that Console shows.** Copy it from Console, because the flags can change. Its documented form is:

   ```
   java -jar pepk.jar --keystore=<release keystore> --alias=<release alias> --output=<output.zip> --include-cert --rsa-aes-encryption --encryption-key-path=<encryption_public_key.pem>
   ```

   The keystore and alias are the ones in `keystore.properties`. PEPK asks for the passwords. Type them at the prompt.

6. **Upload the zip** in Console.

7. **Register the upload certificate.** Console asks for the upload key's public certificate. Export it:

   ```
   keytool -export -rfc -keystore ~/raabta-upload.jks -alias upload -file upload_certificate.pem
   ```

   Upload `upload_certificate.pem`.

8. **Build the bundle signed with the upload key.** No code change is needed. AGP's injected signing properties override the release signing config. Put the passwords in environment variables so they stay out of shell history:

   ```
   export UPLOAD_STORE_PW=...   # set these in your shell, never in a file in the repo
   export UPLOAD_KEY_PW=...
   ./gradlew :app:bundleRelease \
     -Pandroid.injected.signing.store.file=$HOME/raabta-upload.jks \
     -Pandroid.injected.signing.store.password="$UPLOAD_STORE_PW" \
     -Pandroid.injected.signing.key.alias=upload \
     -Pandroid.injected.signing.key.password="$UPLOAD_KEY_PW"
   ```

9. **Verify the bundle** was signed by the upload key, not the release key:

   ```
   keytool -printcert -jarfile app/build/outputs/bundle/release/app-release.aab
   ```

   The SHA-256 shown must be the upload certificate's, and must not be `6578512c...`.

10. **Upload the AAB** to a testing track.

11. **Confirm the app-signing key.** In Play Console go to App integrity → App signing. The app signing key certificate SHA-256 must be exactly the value in the Decision section above. If it differs, stop and do not release.

## The GitHub APK is unchanged

The APK on GitHub Releases is still built from `keystore.properties` with the release key:

```
./gradlew :app:assembleRelease
```

Same key as Play's app-signing key, so installs from either place update each other.

## Backups

Keep both keystores backed up in two places, with their passwords.

- **Release key.** You still need it to sign the GitHub APK. Without it, GitHub installs can no longer be updated by a new APK signed the same way.
- **Upload key.** If you lose it, use Play Console → App integrity → Request upload key reset, and give it the `upload_certificate.pem` from step 7. Check in Play Console for the current reset steps.

## Developer verification

Android's developer verification starts on September 30, 2026 in Brazil, Indonesia, Singapore and Thailand, with a global rollout planned from 2027. Pakistan was not listed when this was checked. Apps that use Play App Signing are claimed automatically for the Play package. Check in Play Console that the GitHub package (`com.hotmail.arehmananis.raabta`, the same package name) shows as registered, and register it if it does not. Source: [developer.android.com/developer-verification](https://developer.android.com/developer-verification).
