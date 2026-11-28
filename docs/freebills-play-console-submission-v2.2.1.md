# FreeBills 2.2.1 — Google Play Console submission sheet

Prepared: 29 November 2026  
Package: `com.ghostgroup.freebills`  
Publisher: Ghost Group of Industries  
Support/privacy email: `lucky.org04@gmail.com`  
Monetisation: Free; no ads, no subscriptions, no in-app purchases in this release.

> This is a preparation sheet, not a claim that declarations have been submitted or approved. Verify every answer against the final signed bundle and the current Play Console UI.

## A. Store listing

Use the files in `fastlane/metadata/android/en-IN/`:
- App name: FreeBills
- Default language: English (India) — en-IN
- Short description: Free GST billing, stock, payments and reports for Indian shops. Works offline.
- Full description: `full_description.txt`
- App category: Business
- Support email: lucky.org04@gmail.com
- App icon: `images/icon.png`
- Feature graphic: `images/featureGraphic.png`
- Phone screenshots: `images/phoneScreenshots/1.png` through `7.png`

Do not enter a website URL unless you control and maintain it. Use the public Privacy Policy URL after the legal pages have been hosted and verified.

## B. App content declarations

| Console section | Prepared answer / action |
|---|---|
| Privacy Policy | Required. Publish the policy as a public, HTTPS, non-editable webpage and add that URL to Play Console and in-app Settings. A repository Markdown file is not the final hosted URL. |
| Ads | **No** — this release contains no advertising SDK or ads. Re-answer if advertising is added in a later release. |
| App access | All core features work without an account or sign-in. No reviewer credentials are needed. |
| Target audience | Select adult/business users (18+) if that accurately reflects intended audience; do not select children. |
| Content rating | Complete the IARC questionnaire accurately. Business utility app; no user-generated public content, gambling or violence expected. Use the rating returned by IARC, not a guessed rating. |
| News app | No |
| Government app | No |
| Financial features | The app records the business owner's own sales, expenses, cash/bank entries and loan liabilities. It does not provide lending, banking, investment, payment processing or financial products. Answer the exact questionnaire based on these functions. |
| Data safety | Complete after auditing the final bundle and all included SDKs. See section C. Do not copy an unverified “no data collected” answer. |

## C. Data safety — evidence-based preparation

App-owned business records are stored locally. The app has no developer-operated account/server and no advertising SDK. However, the app uses Google's barcode scanning component through Google Play services and Android backup/system sharing features.

Before submitting Data safety:
1. Inspect the final dependency/SBOM and merged manifest for every SDK and permission.
2. Review Google's current ML Kit / Google Play services data disclosure for the exact scanner version included in the bundle.
3. Determine whether Google Play services collects diagnostics, app/device identifiers or performance information for that version, and declare those categories, purposes, encryption and sharing exactly as required by Play's current form.
4. Treat data the user intentionally exports or shares with another app separately; explain the destination and user action.
5. Keep the form consistent with the Privacy Policy and SDK disclosures.

Do not state “no data collected” until the SDK audit confirms that answer for the complete app binary.

## D. App integrity and release

- Application ID: `com.ghostgroup.freebills` (must not change).
- Existing release keystore and alias: preserve the configured GitHub Actions signing secrets.
- Version for this prepared update: 2.2.1 / versionCode 20201.
- Upload the signed `.aab`, not the APK, to the chosen Play testing/production track.
- Confirm Play App Signing certificate and upload-key configuration in Play Console before rollout.
- Keep the matching signed APK for direct installation/testing.
- Upload the R8 mapping file for the same release if Play requests it.

## E. Release notes (en-IN)

FreeBills 2.2.1: Updated privacy policy and terms, added links to legal information in Settings, and improved release and store compliance information. No ads or subscriptions.

## F. Before pressing “Send for review”

- [ ] Public HTTPS privacy-policy webpage works worldwide without login or download.
- [ ] Privacy policy link is visible inside the app.
- [ ] Terms page is publicly accessible (recommended; not a replacement for privacy policy).
- [ ] Store listing, contact email and screenshots reviewed.
- [ ] Ads declaration set to No.
- [ ] Target audience and IARC content rating completed.
- [ ] Data Safety completed from final SDK/binary audit.
- [ ] App access declaration accurately says no login required.
- [ ] App bundle versionCode is unused and package ID matches the existing app.
- [ ] Play App Signing/upload certificate configuration checked.
- [ ] Release notes and country availability reviewed.

## Official Google Play references

- Prepare app for review: https://support.google.com/googleplay/android-developer/answer/9859455
- Data safety: https://support.google.com/googleplay/android-developer/answer/10787469
- User data policy: https://support.google.com/googleplay/android-developer/answer/10144311
- Target API level: https://support.google.com/googleplay/android-developer/answer/11926878
