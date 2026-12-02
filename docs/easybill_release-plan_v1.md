# FreeBills — Release runbook (2.2.4)

**Last reviewed:** 1 December 2026  
**Package:** `com.ghostgroup.freebills`  
**Version:** `2.2.4` · **versionCode:** `20204`  
**Release branch:** `release/freebills-2.2.3`  
**Integrated work branch:** `feature/freebills-supabase-sync`

This runbook replaces the original pre-authentication release instructions. The app now uses Firebase email/password authentication, account-scoped Supabase Storage backup/restore, AdMob and Google Play Billing.

## 1. Signing identity — do not rotate

**Use the existing Play upload keystore already configured for this app. Do not create a new keystore, change its alias, or rotate the signing identity.**

GitHub repository secrets:
- `RELEASE_KEYSTORE_BASE64`
- `RELEASE_KEY_ALIAS`
- `RELEASE_STORE_PASSWORD`
- `RELEASE_KEY_PASSWORD`

GitHub repository variable:
- `EXPECTED_CERT_SHA256` — the existing upload certificate SHA-256 fingerprint, without colons.

The workflow decodes the keystore in the runner's temporary directory, validates the alias/password, signs the release APK and AAB, and checks both certificates against the expected fingerprint. It must fail closed: no unsigned or mismatched release artifact is uploaded.

**Play App Signing distinction:** the upload key signs the AAB submitted to Play. Google may use a separate app-signing key for APKs delivered by Play. Verify both certificates in Play Console. A GitHub APK signed with the upload key may not update in place to a Play-installed app if the Play app-signing key differs.

Never commit the keystore, base64 text, passwords or service credentials to Git.

## 2. Current CI workflow

The Android CI workflow runs on pull requests and release-branch updates. It:
1. Sets up JDK 21 and Android SDK.
2. Validates release signing secrets and the expected certificate.
3. Builds `assembleRelease` and `bundleRelease` only.
4. Runs unit, Room migration, PDF and app journey tests.
5. Runs lint.
6. Verifies the APK and AAB signatures against `EXPECTED_CERT_SHA256`.
7. Uploads signed release APK/AAB artifacts only after all required checks pass.

The workflow uses `--no-configuration-cache` because the Android build currently has a native-library task that cannot be safely serialized by Gradle's configuration cache. It retries transient dependency-resolution failures such as Maven Central HTTP 429 responses.

The test task name `testReleaseUnitTest` runs the release JVM/Robolectric test variant; it does not build or publish a debug APK. No debug APK is uploaded as a release artifact.

## 3. Current release validation gates

Do not merge the integrated PR into the release branch and do not call the build production-ready until all of these are green:

- [ ] Release APK compiled successfully.
- [ ] Release AAB compiled successfully.
- [ ] APK SHA-256 signing certificate matches `EXPECTED_CERT_SHA256`.
- [ ] AAB signing certificate matches `EXPECTED_CERT_SHA256`.
- [ ] Unit and database migration tests pass.
- [ ] App journey / screenshot tests pass.
- [ ] Lint passes.
- [ ] Only signed release APK and AAB artifacts are uploaded.
- [ ] No debug APK is delivered.
- [ ] Final package/version are `com.ghostgroup.freebills`, `2.2.4`, code `20204`.

## 4. Supabase and account isolation

The current app uses:
- Firebase Authentication email/password accounts.
- A private Supabase Storage bucket named `freebills-files`.
- Account-scoped object paths based on the Firebase UID, protected by Supabase Storage authorization policies.
- ZIP archives containing the Room database, invoice PDFs, logo and signature.
- Embedded account UID in new cloud archive manifests, checked before restore.
- A persistent pending-restore marker so an interrupted restore cannot cause a partially restored database to be uploaded as the latest backup.
- Separate hidden local account archives to preserve the previous account during account switching.
- Android Auto Backup rules that exclude the business database and account credentials; only non-account DataStore preferences are included.

Supabase verification performed against project `vhdrncmysdezqjgieiii`:
- Bucket `freebills-files` is private.
- Object access policies scope operations to the authenticated UID path.
- Per-object size limit is 50 MB.
- Existing object inventory was small (3 objects, approximately 2 MB total at the time of inspection).
- No critical Supabase security issue was returned. Performance advisories remain on unused public helper tables; they are not used for the current ZIP snapshot flow.

**Architecture limitation:** this is snapshot backup/restore, not real-time relational sync. It does not merge simultaneous edits from multiple devices. The cloud ZIP is not separately encrypted by FreeBills at the application layer. Do not describe it as end-to-end encrypted.

## 5. Real-device release checks

Run these on at least one physical Android device before public release:

1. Create an account and complete sign-in.
2. Create a business profile, customer, item, invoice, payment and expense.
3. Generate and share an invoice PDF; verify it appears in the cloud archive.
4. Add a logo and signature; verify both restore correctly.
5. Sign out and sign in to a second account; confirm the first account's business data and visible local backup list are not shown.
6. Sign back into the first account and verify its archive is restored.
7. With the same account already verified, go offline and confirm local records remain usable; reconnect and confirm backup retry.
8. Install on a fresh device with internet and verify that the selected account's archive restores.
9. Restore an older backup and verify the database, PDFs, logo and signature are consistent.
10. Print a bill on Bluetooth thermal printer, scan a barcode, and export a report.
11. Verify AdMob behavior and confirm a valid Play purchase disables ads. Subscription products must be active in Play Console before purchase testing.
12. Verify the app's privacy-policy, terms and account-deletion links open the current public pages.
13. Test UMP consent on an EEA test device, confirm no ad request occurs before `canRequestAds()` is true, and verify the Privacy choices entry appears when UMP requires it.
14. Test Settings → Account → Request account deletion and confirm the pre-filled email contains the signed-in account email and Firebase UID.

The cloud backup bucket currently has a 50 MB per-object limit. Keep an eye on ZIP archive size as the business database and invoice PDFs grow.

## 6. Subscription and advertising notes

Product IDs currently defined in the app:
- `freebills_monthly_69` — ₹69 fallback price.
- `freebills_quarterly_199` — ₹199 fallback price.
- `freebills_yearly_599` — ₹599 fallback price.

Play Console must contain the matching active subscription products and offers. The app currently has no one-month free-trial implementation and no server-side receipt/entitlement verification service. It queries Google Play Billing on-device and acknowledges purchased subscriptions. Do not advertise a free trial or server-verified entitlements.

The free version may show AdMob ads. Optional subscriptions, where available, provide an ad-free experience.

The app uses Google UMP to refresh consent information on each real app launch. AdMob initialization, banner requests and interstitial preloading are gated by UMP's `canRequestAds()` result. A visible **Settings → Legal → Privacy choices** entry is shown when UMP requires it. Configure GDPR and applicable US-state messages in AdMob Privacy & messaging before production; code integration alone does not create the messages.

## 7. Privacy, terms and Play Console

Updated repository files:
- `docs/legal/privacy-policy.html`
- `docs/privacy-policy.md`
- `docs/legal/terms-and-conditions.html`
- `docs/terms-and-conditions.md`
- `docs/legal/account-deletion.html`
- `docs/legal/account-deletion-procedure.md`
- `app/src/main/java/online/draran/billing/ui/FreeBillsConsentManager.kt`
- `fastlane/metadata/android/en-IN/images/featureGraphic.svg`
- `.github/workflows/deploy-legal-pages.yml`
- `fastlane/metadata/android/en-IN/full_description.txt`
- `fastlane/metadata/android/en-IN/short_description.txt`
- `fastlane/metadata/android/en-IN/changelogs/20204.txt`

The configured public URLs are:
- Privacy: `https://luckyorg04-bit.github.io/EasyBill/docs/legal/privacy-policy.html`
- Terms: `https://luckyorg04-bit.github.io/EasyBill/docs/legal/terms-and-conditions.html`
- Account deletion: `https://luckyorg04-bit.github.io/EasyBill/docs/legal/account-deletion.html`

The `.github/workflows/deploy-legal-pages.yml` workflow publishes these pages from `release/freebills-2.2.3` after the PR is merged. Verify all three URLs are publicly reachable after the Pages deployment. The Play feature graphic is supplied as a 1024×500 PNG separately; the old false-claim PNG was removed from the repository and the SVG source remains at `fastlane/metadata/android/en-IN/images/featureGraphic.svg`.

Update the Play Console Data safety form and app-access instructions to disclose Firebase account data, Supabase business backups, AdMob identifiers/diagnostics, UMP consent management, device-token registration and Google Play Billing. Publish the in-app and external account-deletion request paths and follow the support deletion runbook. Do not use the old offline-only “no account / no ads / no data transfer” declarations.

## 8. Build commands for local reproduction

From the repository root, with the existing release signing environment configured:

```bash
./gradlew --no-configuration-cache testReleaseUnitTest :core:model:test :core:common:test
./gradlew --no-configuration-cache lintRelease
./gradlew --no-configuration-cache assembleRelease bundleRelease
```

The local release outputs are:
- `app/build/outputs/apk/release/app-release.apk`
- `app/build/outputs/bundle/release/app-release.aab`

Verify the APK certificate with:

```bash
apksigner verify --print-certs app/build/outputs/apk/release/app-release.apk
```

Verify the AAB certificate with:

```bash
keytool -printcert -jarfile app/build/outputs/bundle/release/app-release.aab
```

Both SHA-256 digests must equal `EXPECTED_CERT_SHA256`. Do not distribute an artifact if the build, tests, lint or either signature check fails.

## 9. Release archive and records

For every successful release, retain:
- The exact signed APK and AAB from the same CI run.
- APK and AAB SHA-256 checks.
- The workflow run URL and commit SHA.
- The R8 mapping file, if generated.
- The release notes from `fastlane/metadata/android/en-IN/changelogs/`.
- Confirmation of the Play upload certificate and app-signing certificate.

Never deliver a debug APK as the production build.
