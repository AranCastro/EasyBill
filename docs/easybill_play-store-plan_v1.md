# FreeBills — Google Play release checklist (2.2.4)

**Last reviewed:** 1 December 2026  
**Package:** `com.ghostgroup.freebills`  
**Version:** `2.2.4` · **versionCode:** `20204`  
**Publisher:** Ghost Group of Industries

This document replaces the original offline-only Play release plan. FreeBills now uses Firebase Authentication, private Supabase Storage backups, AdMob and Google Play Billing. Do not submit the old Data safety answers or old store description.

## 1. Release build and signing

The GitHub Actions workflow builds the **release APK and release AAB only**. It runs unit/database/app journey tests and lint, verifies the APK and AAB certificate SHA-256 against `EXPECTED_CERT_SHA256`, and uploads signed artifacts only when all checks pass. CI does not publish a debug APK.

Use the existing Play upload keystore already configured for this app. Do not generate, replace or rotate it.

GitHub Actions secrets:
- `RELEASE_KEYSTORE_BASE64`
- `RELEASE_KEY_ALIAS`
- `RELEASE_STORE_PASSWORD`
- `RELEASE_KEY_PASSWORD`

GitHub Actions repository variable:
- `EXPECTED_CERT_SHA256` — existing upload certificate fingerprint, hexadecimal without colons.

**Important — Play App Signing:** the upload certificate used to sign the AAB is not necessarily the same as the Play app-signing certificate used by Google to sign APKs delivered to users. Check both fingerprints in Play Console. A directly distributed GitHub APK signed with the upload key may not update in place to a Play-installed app if Play uses a different app-signing key. Do not change either key to try to make them match without a migration plan.

## 2. Store listing files

The current listing content is in `fastlane/metadata/android/en-IN/`:
- `title.txt`
- `short_description.txt`
- `full_description.txt`
- `changelogs/20204.txt`

Review the screenshots and graphics before upload. The current text discloses account sign-in, private cloud backups, ads and optional subscriptions. Do not restore the old wording that claimed there was no account, no advertising or no network transfer.

**Public legal URLs deployed by the GitHub Pages workflow:**

- Privacy policy: `https://luckyorg04-bit.github.io/EasyBill/docs/legal/privacy-policy.html`
- Account deletion: `https://luckyorg04-bit.github.io/EasyBill/docs/legal/account-deletion.html`
- Terms: `https://luckyorg04-bit.github.io/EasyBill/docs/legal/terms-and-conditions.html`

Verify all three URLs after the Pages workflow deploys from `release/freebills-2.2.3`. The source files are under `docs/legal/`; the Markdown policy copy is `docs/privacy-policy.md`. The in-app Settings links use these deployed `docs/legal` URLs.

## 3. App content and Data safety

Complete the Play Console forms using the current shipped SDKs and behavior. The following is an inventory to help complete the form; it is not a substitute for reviewing Google's current definitions.

| Area | Current behavior to disclose |
|---|---|
| Account | Firebase Authentication email/password sign-in; email and Firebase account identifier |
| Business and financial records | Invoices, payments, expenses, stock, customers/suppliers and related business records are stored locally and included in account-scoped ZIP backups uploaded to Supabase Storage |
| Images and documents | Business logo, signature and generated invoice PDFs may be included in backups |
| Cloud provider | Supabase Storage; private bucket with account-UID-scoped access policies |
| Authentication / device tokens | Firebase Authentication; Firebase Firestore stores the signed-in account's FCM device token |
| Advertising and consent | Google AdMob may collect advertising/device identifiers, IP/network information, app/ad interactions and diagnostics. Google UMP collects and stores privacy choices where required; ad requests are gated on UMP's `canRequestAds()` result |
| Purchases | Google Play Billing processes subscription purchases; FreeBills reads purchase status to control ads |
| Data in transit | App backup/auth requests use HTTPS |
| Deletion | In-app Settings → Account → Request account deletion and the external account-deletion page provide request paths. Support manually deletes the Firebase account, UID-scoped Supabase backup objects and Firestore device tokens; local device data and manual exports are deleted by the user. |

**Do not declare “no data collected”, “no data shared”, “no account”, or “no ads”.** The app's backup ZIP is not separately password-protected or end-to-end encrypted by FreeBills. Do not claim end-to-end encryption. Check the cloud provider's current documentation before making any at-rest encryption statement.

Other declarations to review:
- **Ads:** Yes. The free version may display AdMob ads.
- **App access:** Sign-in is required. Provide Play reviewers with working test-account credentials through the Play Console app-access instructions; do not put credentials in this repository.
- **Target audience:** Business utility intended for adults; not designed for children.
- **Financial features:** Record-keeping only. FreeBills does not lend money, arrange loans, hold funds or process payments.
- **Government/news/health:** Not a government or news app and not a health service.
- **Data deletion:** In-app Settings → Account → Request account deletion and the public account-deletion page provide request paths. The public URL is `https://luckyorg04-bit.github.io/EasyBill/docs/legal/account-deletion.html`. Support must process Firebase, Supabase and Firestore deletion using the internal runbook.

## 4. Subscription products

The app currently defines these Google Play subscription product IDs:
- `freebills_monthly_69` — Monthly, fallback display ₹69
- `freebills_quarterly_199` — Quarterly, fallback display ₹199
- `freebills_yearly_599` — Yearly, fallback display ₹599

The app only enables purchase when the corresponding product is returned by Google Play. Confirm that the exact product IDs, base plans, prices, regions and subscription status are published and active in Play Console. The app currently has **no one-month free-trial implementation** and no server-side purchase/entitlement verification service; do not advertise a free trial or server-verified entitlement.

## 5. Consent and account deletion

The app integrates Google UMP. It refreshes consent information on each app launch, shows any required consent form, checks `canRequestAds()` before initializing AdMob or requesting ads, and exposes **Settings → Legal → Privacy choices** when UMP requires that entry point.

Before production, configure the required GDPR and applicable US-state privacy messages in **AdMob → Privacy & messaging** for the correct FreeBills app. UMP can only display messages configured in the AdMob account. Test the consent form and privacy-options entry point using UMP test-device settings and an EEA test geography.

Account deletion is request-based:
- In-app: **Settings → Account → Request account deletion** opens a pre-filled email with the signed-in account email and Firebase UID.
- Outside the app: `https://luckyorg04-bit.github.io/EasyBill/docs/legal/account-deletion.html`
- Support verifies the request and deletes the Firebase Authentication account, every Supabase Storage object under that UID, and the user's Firestore device-token records. Follow `docs/legal/account-deletion-procedure.md`.
- Users must separately clear local app data on each device and delete manual backup exports. Active Google Play subscriptions must be cancelled separately.

## 6. Pre-release checklist

- [ ] CI run for the final PR head is green.
- [ ] Download the signed release APK and AAB from the same successful run.
- [ ] Verify both signatures against `EXPECTED_CERT_SHA256`.
- [ ] Confirm the AAB's upload certificate and Play App Signing certificate in Play Console.
- [ ] Confirm package name `com.ghostgroup.freebills`, version `2.2.4`, versionCode `20204`.
- [ ] Verify the privacy-policy and account-deletion URLs are publicly reachable.
- [ ] Configure GDPR and applicable US-state privacy messages in AdMob Privacy & messaging; test UMP consent and the privacy-options entry point.
- [ ] Update the Play Console Data safety form and app-access instructions.
- [ ] Upload the new 1024×500 PNG feature graphic; do not reuse the removed “No sign-up · No ads” image.
- [ ] Test Settings → Account → Request account deletion and verify the pre-filled email includes the correct account email and Firebase UID.
- [ ] Verify the three subscription products in Play Console; do not claim they are purchasable until active.
- [ ] Test sign-up, sign-in, sign-out, account switching, cloud restore, offline use, invoice PDF generation, logo/signature restore, manual backup, Bluetooth printing and barcode scanning on a real Android device.
- [ ] Test with a second account and confirm no previous account's invoices, PDFs, logo or local backup list are exposed.
- [ ] Test a fresh installation on another device with internet access and restore the correct account archive.

## 7. Cloud backup behavior and limits

The app stores operational records in its local Room database. It creates compressed ZIP snapshots containing the database, invoice PDFs, logo and signature, then uploads them to the private `freebills-files` Supabase Storage bucket under the signed-in Firebase UID.

This is **snapshot backup and restore, not live row-by-row multi-device synchronisation**. Sync is attempted after database changes, periodically while the app is running, and when the app is opened or the user signs in. If the app is offline, a same-account verified local copy can still be used; pending account transitions remain blocked until the correct archive can be verified. The next online launch retries.

The current Supabase bucket has a 50 MB per-object limit. Backup archives are not encrypted by FreeBills at the application layer. The privacy policy and terms disclose these limitations.

## 8. Test and production rollout

If the Play Console account requires a closed test, follow the current Play Console requirement shown for that account; do not rely on an old tester-count or duration estimate in an earlier plan. Upload the signed AAB, test the release from Play, then apply for production access when Play Console allows it.

For every later release:
1. Increment `versionName` and `versionCode`.
2. Update the matching Fastlane changelog.
3. Run the complete CI workflow.
4. Upload the signed AAB to the appropriate Play track.
5. Retain the exact APK/AAB, SHA-256 fingerprints, mapping file and CI run details for that version.
