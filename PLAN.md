# Expense tracker: plan

Version 2. This describes the app as it is built.

A personal Android app that reads bank SMS, logs each transaction and shows recent ones in a home-screen widget. Not for the Play Store.

## What it does
- Reads past and new bank SMS and saves amount, date, merchant, money in or out, bank, last digits and payment type (UPI, debit card, credit card, other, or unknown).
- Opens on a dashboard: month total against last month, category and payment type bars, top merchants, biggest expenses, uncategorized count, recent payments and a link to the full list.
- Months start on the 1st or the 8th. Arrows go to earlier months.
- Filters by account and payment type. Either can be corrected by hand for one payment.
- Exports to CSV for a month, all time or custom dates, following the filters.
- Lists the bank messages it skipped, and why. Nothing from that list is saved.
- Auto-categorizes by merchant. Unknown ones are marked Uncategorized.
- Tap any transaction (app or widget) to open a bottom sheet and pick or change its category. You can add new categories and pick their icon.
- Remembers your choice for that merchant, past and future, including spellings that only add Ltd, Pvt, Limited, Private, LLP or India. If the SMS names nobody, a choice covers that one payment.
- Scrollable home-screen widget with recent transactions. The total and every amount show as ₹••••.
- Opens with fingerprint, PIN or pattern, locks on leaving, and is hidden in recent apps.
- Dark mode only, in the Nothing style.

## Choices
| Area | Choice |
|---|---|
| Language | Kotlin |
| App screens | Jetpack Compose |
| Widget | Jetpack Glance |
| Storage | Room, on the phone only |
| Privacy | No internet permission, cloud backup off |
| Permissions | READ_SMS, RECEIVE_SMS, and fingerprint use for the lock |

## Look
Nothing-inspired. Nothing's own fonts are proprietary, so use free substitutes.
- Background #000000, surfaces #111111, borders #222222
- Text #FFFFFF, secondary #999999, accent red #D71921 (used sparingly)
- Instrument Serif for totals, titles and merchant names, Space Mono for labels, amounts and the ₹ sign
- Major third type scale: 13, 16, 20, 25, 31, 39, 49 sp
- Material Symbols for category icons
- Uppercase labels, 6-8 dp corners, thin borders, no shadows

## Rules for reading SMS
- Skip senders that are plain phone numbers.
- Skip OTPs, payment requests, due reminders, declined or failed payments, and offers.
- Skip "payment received towards your credit card", so a bill isn't counted twice.
- Don't mistake the available balance or card limit for the amount.
- Don't store the same message twice.

## Categories
Food, Groceries, Transport, Shopping, Bills, Entertainment, Health, Travel, Transfers, Other, plus your own.

## Keeping data safe
- Change the database only with a migration that keeps every row, and test it from every earlier version.
- Reading the inbox again never deletes a payment or changes a correction made by hand.

## Steps
Version 1 (setup, SMS reader, storage, list, categories, widget) and version 2 (payment details, look, dashboard, filters and export, lock) are built. Still to do: fix messages that were read wrongly, until a week of use has no misses.

## Watch out for
- On Android 13 and later, a sideloaded app may be blocked from SMS access. Open App info, tap the three-dot menu, choose "Allow restricted settings", then grant the permission.
- Use the same signing key for every build, or updates won't install over the old app. Keep the repo private and never commit real SMS.
- On Android 12 and earlier, hiding the app in recent apps also blocks screenshots of it.
- Exported CSV files are not protected by the app lock.
