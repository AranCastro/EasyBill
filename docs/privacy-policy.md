# FreeBills Privacy Policy

**Effective date:** 1 December 2026  
**App:** FreeBills for Android  
**Package:** `com.ghostgroup.freebills`  
**Publisher:** Ghost Group of Industries  
**Privacy contact:** lucky.org04@gmail.com

FreeBills is an offline-first billing and business-record app. It uses Firebase Authentication for account sign-in, Supabase Storage for private account-scoped cloud backups, Google AdMob for advertising in the free version, and Google Play Billing for optional ad-free subscriptions. Business records are stored locally on your device and may also be included in cloud backup archives when internet access is available.

## 1. Information you provide

- **Account information:** Firebase Authentication processes your email address, account identifier and authentication credentials. FreeBills does not store your account password in its business database.
- **Business records:** The app stores the business profile, customers and suppliers, products, invoices, estimates, purchases, returns, payments, expenses, cash/bank entries, stock records, reports, logo, signature and related files that you enter or create.
- **Device token:** If Firebase Cloud Messaging is enabled, the app may register a device token under your signed-in account to support account-scoped notifications.

## 2. Local storage and cloud backups

The working business database is stored in Android app-private storage. FreeBills creates ZIP backup archives containing the business database and associated invoice PDFs, logo and signature files. When internet access is available, the app uploads these archives to a private Supabase Storage bucket under the signed-in Firebase account identifier. Access is restricted by account-scoped authorization policies.

The app may refresh the archive after business data changes, during periodic checks while the app is running, and when you sign in or reopen the app. Cloud backup and restore require internet access. Local records remain available for offline use after sign-in, subject to local storage and account-verification safeguards.

Cloud backup is a snapshot/restore service; it is not a live, row-by-row multi-device database synchronisation service.

Backup archives are transmitted over HTTPS and stored in private account-scoped storage. They are **not separately password-protected or end-to-end encrypted by FreeBills**. Protect your device, account credentials and exported backup files.

You can also create manual backup files and choose a destination such as Google Drive, Downloads, removable storage or another document provider. Manual backup files are not password-protected or encrypted by FreeBills.

## 3. Contacts, images and sharing

- If you choose a contact through Android's system picker, the selected name and phone number are made available to save in FreeBills.
- If you choose a logo or signature through Android's photo picker, the selected image is stored locally and may be included in a cloud backup.
- Documents are sent to the share target, printer or app you select.

## 4. Advertising and Google AdMob

FreeBills uses the Google Mobile Ads SDK (AdMob) to request and display ads in the free version. The Google User Messaging Platform (UMP) SDK requests and stores consent choices where required. FreeBills checks UMP's `canRequestAds()` result before initializing the ads SDK or requesting banner and interstitial ads. When UMP says a privacy-options entry point is required, the app shows **Settings → Legal → Privacy choices** so you can review or change your choices.

Google and its advertising partners may automatically collect or receive information such as advertising/device identifiers, IP address, app and ad interactions, approximate device or network information and diagnostics to deliver, measure, limit and prevent invalid advertising. The exact information and processing may depend on device settings, consent choices, region and Google services.

See [Google advertising technologies](https://policies.google.com/technologies/ads) and the [Google Privacy Policy](https://policies.google.com/privacy).

## 5. Subscriptions and Google Play Billing

Where available, optional subscriptions through Google Play provide an ad-free experience. Google Play processes payment details and subscription renewals under its own terms. FreeBills receives purchase-status information needed to determine whether ads should be disabled. FreeBills does not receive your full payment card details. Manage or cancel subscriptions through Google Play.

## 6. Third-party services

FreeBills uses:
- **Firebase Authentication** for account sign-in and authentication.
- **Firebase Cloud Messaging and Firestore** for device-token registration under the signed-in account.
- **Supabase Storage** for private storage and retrieval of account-scoped backup archives.
- **Google AdMob and UMP** for advertising in the free version and consent/privacy-choice management where required.
- **Google Play Billing** for subscription purchase and status processing.
- **Google Play services code scanning** for barcode scanning components and related technical diagnostics.

These providers process information under their own privacy terms and service policies. See the [Google Privacy Policy](https://policies.google.com/privacy) and [Supabase Privacy Policy](https://www.supabase.com/privacy).

## 7. Permissions and device features

Internet is used for account authentication, cloud backup, advertising, billing status and external links. Bluetooth/Nearby devices supports printing. Android's contact and photo pickers are used only when selected. Android verifies device credentials for optional app lock; FreeBills does not receive biometric templates or PINs. The app does not require camera, microphone, location, SMS or broad contacts access for core billing functions.

## 8. Retention and account deletion

Local records remain on your device until cleared or the app is uninstalled. Cloud backup archives remain in private storage associated with your account until removed. You can initiate an account-deletion request from **FreeBills → Settings → Account → Request account deletion**. This opens a pre-filled email containing your account email and Firebase user ID. You can also submit a request without the app at the [FreeBills account deletion page](legal/account-deletion.html).

After verifying a request, Ghost Group of Industries deletes the Firebase Authentication account, the account's Supabase cloud backup objects and its Firestore device-token records. We aim to complete verified requests within 30 days. Information required to be retained for legitimate legal, security or fraud-prevention reasons may be retained for the required period; the reason will be explained to the requester.

Account deletion does not remotely erase local business data on every device or manual backup files saved to Google Drive, Downloads, removable storage, email or another provider. Clear FreeBills app storage or uninstall the app on each device and delete those exported copies separately. Active Google Play subscriptions must be cancelled separately in Google Play.

## 9. Children and security

FreeBills is a business tool intended for adults, not children. Protect your device, account credentials and exported backup files. No storage or transmission method is completely risk-free.

## 10. Changes to this policy

This policy may be updated when app functionality, third-party components or legal requirements change. The effective date above will be updated. The current policy is also available at [docs/legal/privacy-policy.html](legal/privacy-policy.html).

## 11. Contact

**Ghost Group of Industries**  
Email: [lucky.org04@gmail.com](mailto:lucky.org04@gmail.com)

This policy is an informational disclosure and is not legal advice.
