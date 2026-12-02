# FreeBills account deletion procedure (support runbook)

**App:** FreeBills for Android  
**Package:** `com.ghostgroup.freebills`  
**Publisher:** Ghost Group of Industries  
**Support:** lucky.org04@gmail.com

This is the internal procedure for processing a request submitted through **Settings → Account → Request account deletion** or the public page `docs/legal/account-deletion.html`.

## 1. Verify the request

1. Confirm the requester controls the email address associated with the FreeBills account.
2. Match the Firebase UID included in the in-app email, if provided.
3. Never ask for or accept the user's password or payment-card details.
4. If the account cannot be uniquely identified, ask for the sign-in email and any additional account details needed to identify it.

## 2. Delete account-scoped cloud data

1. Open the Supabase project configured for FreeBills.
2. In the private `freebills-files` bucket, list every object under the exact Firebase UID prefix.
3. Delete all objects under that UID, including `latest.zip`, daily archives and any other account-scoped backup objects.
4. Verify that listing the UID prefix returns no objects.
5. Do not delete objects belonging to another UID.

The bucket is private and access is UID-scoped. Use the Supabase dashboard or an authorized admin workflow; never place service-role keys in the Android app or this repository.

## 3. Delete Firebase account and tokens

1. In Firebase Authentication, locate the exact UID and delete that user.
2. In Firestore, delete the user's device-token documents under the account's device collection, plus any other account-scoped records that exist for that UID.
3. Confirm no account-specific Firestore documents remain, except records that must legally be retained.

## 4. Local and exported copies

The publisher cannot remotely erase files from a user's physical devices or third-party storage accounts. The user is instructed to clear FreeBills app storage or uninstall the app on every device, and to delete manual backup ZIPs, exported reports and PDFs from Google Drive, Downloads, removable storage and other destinations.

## 5. Confirm completion

Reply to the requester when the Firebase account and associated cloud backup data have been deleted. If any data is retained for a legitimate legal, security or fraud-prevention reason, identify the category, reason and retention period.

The public deletion page states a target of completing verified requests within 30 days. Escalate any request that cannot meet that target. Do not close a request until the Firebase user, Supabase UID prefix and Firestore device tokens have been checked.

## 6. Never do these things

- Do not merely disable, freeze or sign out the account instead of deleting it.
- Do not delete another user's objects or records.
- Do not put Supabase service-role credentials, Firebase admin keys or passwords in source code, email drafts or public documentation.
- Do not promise that local device files or recipient copies are deleted by the cloud account deletion process.
