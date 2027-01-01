# Expense tracker: build plan

A personal Android app that reads bank SMS, logs each transaction and shows recent ones in a home-screen widget. Not for the Play Store.

## What it does
- Reads past and new bank SMS and saves amount, date, merchant and money in or out.
- Auto-categorizes by merchant. Unknown ones are marked Uncategorized.
- Tap any transaction (app or widget) to open a bottom sheet and pick or change its category. You can add new categories.
- Remembers your choice for that merchant, past and future.
- Scrollable home-screen widget with the month's spend and recent transactions.
- Dark mode only, in the Nothing style.

## Choices
| Area | Choice |
|---|---|
| Language | Kotlin |
| App screens | Jetpack Compose |
| Widget | Jetpack Glance |
| Storage | Room, on the phone only |
| Privacy | No internet permission, cloud backup off |
| Permissions | READ_SMS, RECEIVE_SMS |

## Look
Nothing-inspired. Nothing's own fonts are proprietary, so use free substitutes.
- Background #000000, surfaces #111111, borders #222222
- Text #FFFFFF, secondary #999999, accent red #D71921 (used sparingly)
- Doto for the big total, Space Mono for labels and amounts
- Uppercase labels, 6-8 dp corners, thin borders, no shadows

## Rules for reading SMS
- Skip senders that are plain phone numbers.
- Skip OTPs, payment requests, due reminders, declined or failed payments, and offers.
- Skip "payment received towards your credit card", so a bill isn't counted twice.
- Don't mistake the available balance or card limit for the amount.
- Don't store the same message twice.

## Categories
Food, Groceries, Transport, Shopping, Bills, Entertainment, Health, Travel, Transfers, Other, plus your own.

## Steps
Each step ends with a commit and something you can check.

| Step | Build | Done when |
|---|---|---|
| 1 | Project setup, dark theme, GitHub Actions that builds the APK | The APK installs and opens |
| 2 | SMS reader logic with unit tests | Tests pass on sample messages |
| 3 | Database, permissions, inbox import, new-SMS listener | Your real transactions appear |
| 4 | Transaction list and month total | Totals match your bank |
| 5 | Categories, picker sheet, merchant memory | A change sticks for the next payment |
| 6 | Widget | It scrolls, updates and opens the picker |
| 7 | Fix messages that were read wrongly | A week of use with no misses |

## Watch out for
- On Android 13 and later, a sideloaded app may be blocked from SMS access. Open App info, tap the three-dot menu, choose "Allow restricted settings", then grant the permission.
- Use the same signing key for every build, or updates won't install over the old app. Keep the repo private and never commit real SMS.
