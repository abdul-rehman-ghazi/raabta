# Google Play Compliance Implementation Plan (v1.3.0)

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking. Per ~/.claude/CLAUDE.md, implementers run on Sonnet.

**Goal:** Make Raabta publishable on Google Play without losing any feature except automatic phone-call ring-through for people who decline the Caller ID role, and ship the same build to GitHub as v1.3.0 (code 10).

**Architecture:** The incoming number comes from a `CallScreeningService` (role `android.app.role.CALL_SCREENING`) instead of `READ_CALL_LOG`; ringing-stopped still comes from the phone-state broadcast. `call_record` moves to its own Room file that backup excludes. Each sensitive grant is preceded by an in-app disclosure dialog with an explicit Continue/Not now.

**Tech Stack:** Kotlin 2.4, Compose Material 3, Hilt, Room, Robolectric (`@Config(sdk = [35])`), compileSdk 37.1.

**Spec:** the task brief in the 2026-12-01 session (decisions A–G, policy items 1–6). Policy re-check results are summarised under "Policy re-check" below.

## Policy re-check (2026-12-01, live pages)

| Item | Result |
|---|---|
| READ_CALL_LOG (answer/10208820) | Confirmed not allowed: only default Phone/SMS/Assistant handlers plus listed exceptions; "SMS or phone notification enhancement and alerts" is listed as invalid. The policy says nothing about the call-screening role. |
| CallScreeningService (SDK source, verbatim) | "only calls which are not in the user's contacts are passed for screening, unless the CallScreeningService has been granted READ_CONTACTS". Responding within 5 s is required, and the phone doesn't ring until Raabta responds. |
| USE_EXACT_ALARM (answer/13161072) | Confirmed: alarm/timer/calendar apps only. SCHEDULE_EXACT_ALARM needs no declaration. |
| Battery | Play bans a direct exemption request unless Doze breaks the core function. Opening `ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS` is unrestricted. |
| Contacts (answer/16935362) | Apps targeting 37 may request READ_CONTACTS only if the Contact Picker is not enough. Declaration form asks for (1) feature category and (2) why the picker is insufficient. "Call Screening" = "Service designed to identify, block or filter incoming calls". Mandatory 27 Jan 2027 (+30-day self-extension). On API 37 `ACTION_PICK` is auto-upgraded to the system picker. |
| Prominent disclosure (answer/10144311) | Must be in-app, shown in normal use (not in settings), say what data and how it's used, be separate from unrelated disclosures, and come immediately before the request. Consent needs an affirmative tap; back/tap-away is not consent. |
| Privacy policy | Required for every app, both in Console **and in the app**. Must be public, non-geofenced, not a PDF, and include developer info + a privacy contact + a retention/deletion policy. |
| Data safety (answer/10787469) | "'Collect' means transmitting data from your app off a user's device." On-device-only processing need not be disclosed. The form must still be completed. |
| New personal accounts (answer/14151465) | Accounts created after 13 Nov 2023 need a closed test with ≥12 testers opted in continuously for 14 days before production access. |
| Play App Signing (answer/9842756) | An existing key can be uploaded with PEPK. The choice locks once a release reaches open testing or production. Upload key: RSA ≥2048, should differ from the signing key. |
| Target API (answer/11926878) | New apps must target ≥36. 37 is fine. |
| Developer verification | Sideload verification starts 30 Sep 2026 in BR/ID/SG/TH, then globally in 2027. Pakistan is not yet listed. Apps distributed outside Play can be registered in Play Console. |
| Android 17 background audio (emulator spike) | With USE_EXACT_ALARM removed and SCHEDULE_EXACT_ALARM **denied**, ring-through still played from the background (track active, unmuted). The process is BFGS because the system binds the notification listener. |

## Global Constraints

- minSdk 29, targetSdk 37, versionName "1.3.0", versionCode 10.
- Manifest must not request READ_CALL_LOG, USE_EXACT_ALARM or REQUEST_IGNORE_BATTERY_OPTIMIZATIONS. No INTERNET.
- The screening service must call `respondToCall` with a default (allow) `CallResponse` before any other work, and never set disallow/reject/silence/skip flags.
- Privacy policy URL `https://abdul-rehman-ghazi.github.io/raabta/privacy/`; privacy contact `arehmananis@hotmail.com`.
- User-visible times use ClockStyle. Docs and release notes use AM/PM.
- `./gradlew :app:testDebugUnitTest :app:assembleRelease` passes after every task.
- Code style: ~/.claude/CLAUDE.md (≤3 params, no boolean flag params, guard clauses, test names describe behavior, AAA).

## Review Focus

1. **Upgrade from v1.2.6**: READ_CALL_LOG disappears and SCHEDULE_EXACT_ALARM is probably denied. Phone-call ring-through must show as off and Alarms & reminders as missing, with no crash and no silent failure. Covered by RequiredItemsTest (Task 4) and the emulator upgrade run (Task 9).
2. **Saved-contact calls without READ_CONTACTS**: the screener never sees them, so "phone calls ring through" must require role + phone state + contacts. Covered by a test in Task 4.
3. **Outgoing calls and hidden numbers**: the screener sees outgoing calls too, so it must ignore them and anything that isn't a `tel:` number. Covered by tests in Task 2.
4. **Ring with no stop signal** (call screened but RINGING→IDLE never broadcast, or notification access off): the 60 s cap ends it, and the 2-minute call lifetime clears the call id. Covered by the existing IncomingCallHandler tests plus an emulator check in Task 9.
5. **Disclosure dismissed by back/tap-outside** must not launch the grant. Covered by a test in Task 5.

---

### Task 1: minSdk 29 and permission cleanup

**User-visible effect:** Android 8–9 phones can no longer install or update. Nothing else changes yet.

**Files:** Modify `app/build.gradle.kts` (minSdk 29), `app/src/main/AndroidManifest.xml`. Remove `Build.VERSION.SDK_INT` checks that are now always true (`< Q`) wherever lint flags them. Test: `app/src/test/.../system/ManifestPermissionsTest.kt` (Robolectric, reads `PackageManager.getPackageInfo(GET_PERMISSIONS).requestedPermissions`).

- [ ] Tests: `manifest_does_not_request_call_log`, `manifest_does_not_request_use_exact_alarm`, `manifest_does_not_request_battery_exemption`, `manifest_does_not_request_internet`, `schedule_exact_alarm_is_requested_on_every_api` (no maxSdkVersion: check `requestedPermissions` contains it under `@Config(sdk=[35])`).
- [ ] Run them and see them fail. Edit the manifest. Run again: PASS.
- [ ] `PhoneStateWatcher` loses its number source here, so do this task together with Task 2 in one commit if the build breaks in between. Commit `feat: drop call-log, use-exact-alarm and battery-exemption permissions`.

### Task 2: Phone-call ring-through via call screening

**User-visible effect:** Once Raabta holds the Caller ID & spam role, phone calls ring through as before. Calls are never blocked or silenced.

**Files:**
- Create `calls/RingThroughScreeningService.kt`: `@AndroidEntryPoint class RingThroughScreeningService : CallScreeningService()`. `onScreenCall(details)` calls `respondToCall(details, allowUnchanged())` first, then `screenedNumber(...)?.let { scope.launch { handler.onRinging(NETWORK_CALL_ID, CallerKeys.networkCaller(it, lookup.namesFor(it))) } }`.
- Create `calls/ScreenedCall.kt` with pure functions:
  - `fun screenedNumber(direction: Int, handle: Uri?): String?` returns `handle.schemeSpecificPart` only for `Call.Details.DIRECTION_INCOMING` and scheme `tel`, otherwise null (null means "not ours"; this is a lookup miss, not an error).
  - `fun allowUnchanged(): CallScreeningService.CallResponse = CallResponse.Builder().build()`.
- Modify `calls/PhoneStateWatcher.kt`: drop the number and `ContactLookup`. RINGING is ignored and any other state calls `handler.onStopped(NETWORK_CALL_ID)`. Make `NETWORK_CALL_ID` `internal` so the service shares it.
- Manifest: `<service android:name=".calls.RingThroughScreeningService" android:exported="true" android:permission="android.permission.BIND_SCREENING_SERVICE"><intent-filter><action android:name="android.telecom.CallScreeningService"/></intent-filter></service>`.
- Test: `calls/ScreenedCallTest.kt` (Robolectric for `Uri`).

- [ ] Tests: `incoming_tel_call_yields_its_number`, `outgoing_call_is_ignored`, `non_tel_handle_is_ignored`, `missing_handle_is_ignored`, `allow_response_changes_nothing` (all five getters false: disallow, reject, silence, skipCallLog, skipNotification).
- [ ] Fail → implement → pass. Build release. Commit `feat: phone-call ring-through via call screening instead of the call log`.

### Task 3: call_record in its own database, excluded from backup

**User-visible effect:** None, apart from backup: settings, contacts and learned slots still move to a new phone, and recent-call numbers no longer do.

**Files:**
- `storage/Database.kt`: `RaabtaDatabase` version 3 with entities `[SilenceObservationEntity]` only, plus `val MIGRATION_2_3` running `DROP TABLE IF EXISTS call_record`. New `@Database(entities = [CallRecordEntity::class], version = 1) abstract class CallsDatabase` with `callRecordDao()`.
- `di/StorageModule.kt`: `Room.databaseBuilder(context, CallsDatabase::class.java, CALLS_DATABASE_NAME)` where `const val CALLS_DATABASE_NAME = "calls.db"` (in `storage/`). `callHistory` takes `CallsDatabase`. Main DB adds `MIGRATION_2_3`.
- Create `res/xml/data_extraction_rules.xml` (`<cloud-backup>` and `<device-transfer>` each exclude `domain="database"` paths `calls.db`, `calls.db-wal`, `calls.db-shm`, `calls.db-journal`) and `res/xml/backup_rules.xml` (`<full-backup-content>` with the same excludes). Manifest: `android:dataExtractionRules="@xml/data_extraction_rules"` and `android:fullBackupContent="@xml/backup_rules"`.
- Tests: extend `storage/RaabtaDatabaseMigrationTest.kt` (build a v2 file with raw SQLite, as the v1 helper does). Create `storage/BackupRulesTest.kt` (parse both XMLs via `context.resources.getXml`).

- [ ] Tests: `migration_2_3_keeps_every_observation_row`, `migration_2_3_drops_call_record`, `calls_database_returns_saved_calls` (CallHistoryRepository round trip on an in-memory CallsDatabase), `cloud_backup_excludes_calls_database`, `device_transfer_excludes_calls_database`, `full_backup_excludes_calls_database`, `backup_keeps_main_database` (no exclude for raabta.db).
- [ ] Fail → implement → pass. Commit `feat: keep recent calls out of backups`.

### Task 4: Setup items and status for Caller ID, exact alarms, battery

**User-visible effect:** Setup shows "Caller ID & spam app" instead of "Phone and call log", and "Alarms & reminders" now has a real switch to grant. The battery step opens the system list with "Find Raabta and choose Don't optimise". When phone-call ring-through is off, the home status card says so.

**Files:**
- `system/SetupItems.kt`: rename `PHONE_AND_CALL_LOG` → `CALLER_ID`. Add `fun phoneCallsRingThrough(granted: Set<SetupItem>): Boolean = CALLER_ID in granted && CONTACTS in granted`. `CALLER_ID` and `CONTACTS` become optional (declining is a supported state), so they never count toward "N setup items need attention". Their state is shown by the status line instead.
- `system/PermissionAudit.kt`: CALLER_ID is granted when `RoleManager.isRoleHeld(ROLE_CALL_SCREENING)` and READ_PHONE_STATE is granted. Add `phoneCallsRingThrough: Boolean` to `SetupStatus`. Remove READ_CALL_LOG.
- `system/SetupIntents.kt`: `battery()` → `listOf(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS), appDetails(context))`. Add `callerIdApp()` → `listOf(Intent(Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS), appDetails(context))`, the fallback when the role dialog no longer appears.
- `ui/home/HomeViewModel.kt` + `StatusCard.kt`: when `!phoneCallsRingThrough`, show the line "Phone calls won't ring through · WhatsApp still does" with a "Set up" action opening setup.
- Tests: `system/RequiredItemsTest.kt`, `system/SetupIntentsTest.kt`.

- [ ] Tests: `caller_id_is_never_required`, `contacts_is_never_required`, `phone_calls_ring_through_needs_caller_id_and_contacts`, `phone_calls_do_not_ring_through_without_contacts`, `exact_alarms_stay_required`, `battery_opens_the_optimisation_list_without_a_package`, `caller_id_fallback_opens_default_apps`.
- [ ] Fail → implement → pass. Commit `feat: caller ID role setup step and phone ring-through status`.

### Task 5: Prominent disclosure before each sensitive grant

**User-visible effect:** Tapping Allow on notification access, Caller ID, Contacts or "Use my location" first shows a dialog: what Raabta reads, why, and that it stays on the phone. Continue proceeds and Not now does nothing. The Caller ID dialog states the Truecaller trade-off up front.

**Files:**
- Create `system/Disclosures.kt`: `data class Disclosure(val title: String, val body: String)` and `fun disclosureFor(item: SetupItem): Disclosure?` (null for non-sensitive items). The final copy is below; implementers use it verbatim.
- Create `ui/setup/DisclosureDialog.kt`: `AlertDialog` with `DialogProperties(dismissOnClickOutside = false)`. Back = `onDecline`. Buttons "Continue" (calls `onAccept`) and "Not now".
- `ui/setup/SetupScreen.kt`: Allow → dialog → grant. CALLER_ID grant = `RoleManager.createRequestRoleIntent(ROLE_CALL_SCREENING)` via `StartActivityForResult`, then on return `RequestPermission(READ_PHONE_STATE)`. If the role is still not held after the dialog, the row shows "Open Default apps" (`SetupIntents.callerIdApp`). Setup rows get one-line explanations (Explanation composable) for every item.
- `ui/namaz/NamazTimesScreen.kt`: the location button shows the location disclosure first.
- Test: `system/DisclosuresTest.kt`.

Copy (final, also used in docs/play):
- **Notification access:** "Raabta reads notifications only to notice incoming WhatsApp calls: the caller's name and whether the call is still ringing. Every other notification is ignored. Nothing is stored or sent anywhere. Raabta has no internet access."
- **Caller ID & spam app:** "To ring through for phone calls, Raabta needs to be your Caller ID & spam app. Android then shows Raabta each incoming number so it can check for a chosen contact or a repeat caller. Raabta also reads the phone state to know when a call stops ringing. It never blocks, silences or rejects a call. Numbers are kept on this phone for 15 minutes to spot repeat callers, then deleted.\n\nOnly one app can hold this role. If you use Truecaller or another caller ID app, choosing Raabta replaces it.\n\nYou can say no. WhatsApp ring-through, namaz unmute, learning and sleep hours all still work; only phone calls won't ring through."
- **Contacts:** "Android only lets Raabta see calls from your saved contacts if it can read your contacts. Raabta uses names and numbers to recognise a chosen contact calling, and to match their phone and WhatsApp calls. Your contacts stay on this phone."
- **Location:** "Raabta uses your approximate location once, to find your city's prayer times. Only the result is saved, on this phone. You can pick your city from the list instead."

- [ ] Tests: `sensitive_items_have_a_disclosure` (NOTIFICATION_ACCESS, CALLER_ID, CONTACTS, LOCATION), `other_items_have_none`, `caller_id_disclosure_names_the_trade_off` (contains "Truecaller" and "WhatsApp ring-through"), `declining_does_not_grant` (state-holder test: a `DisclosureGate` class whose `decline()` leaves `pendingGrant` unlaunched; this pins Review Focus #5 without Compose UI tests).
- [ ] Fail → implement → pass. Commit `feat: explain each sensitive permission before asking`.

### Task 6: Picking contacts without READ_CONTACTS on Android 17.1+

**User-visible effect:** On Android 17 the system contact picker returns names and numbers directly, so picking works even if Contacts was declined. On Android 10–16, picking without Contacts saves names only, which is enough for WhatsApp matching. A note says numbers need Contacts.

**Files:** `ui/contacts/PickContacts.kt`, `ui/contacts/ContactsScreen.kt`, test `ui/contacts/PickContactsTest.kt`.

- [ ] **Spike first (emulator, 37.1):** launch `ContactsPickerSessionContract.ACTION_PICK_CONTACTS` with `EXTRA_PICK_CONTACTS_REQUESTED_DATA_FIELDS = arrayListOf(Phone.CONTENT_ITEM_TYPE)` and `EXTRA_PICK_CONTACTS_SELECTION_LIMIT`. Record what the result Intent/session URI returns and which columns the session query exposes without READ_CONTACTS. If it doesn't return numbers, stop this task, keep the current flow, and note it in the Contacts declaration text.
- [ ] Tests (shape depends on the spike): `android_17_picker_requests_phone_numbers`, `older_picker_uses_action_pick`, `picked_contact_without_numbers_keeps_its_name`.
- [ ] Implement behind `Build.VERSION.SDK_INT_FULL >= Build.VERSION_CODES_FULL.BAKLAVA_1`-style check for 37.1 (use the real constant from the SDK). Commit `feat: pick contacts through Android 17's picker`.

### Task 7: Privacy policy page and Settings link

**User-visible effect:** Settings gets an "About" card with a "Privacy policy" link that opens the hosted page in the browser.

**Files:** policy source `docs/privacy/index.md` (GitHub Pages serves `docs/` on main at `https://abdul-rehman-ghazi.github.io/raabta/privacy/`; enabling Pages is a repo setting, ask the user before changing it), `ui/settings/SettingsScreen.kt` (`PRIVACY_POLICY_URL = "https://abdul-rehman-ghazi.github.io/raabta/privacy/"` constant, `Intent.ACTION_VIEW` via existing `launchOrExplain`). Policy contents: what is accessed (the four disclosures), on-device only, no internet permission, retention (call numbers 15 min; silence observations 28 days; settings until uninstall), deletion (clear data / uninstall), backup behaviour, children, contact email `arehmananis@hotmail.com`, effective date 2026-12-01.

- [ ] Test: `SettingsLauncherTest`-style check that the privacy intent is ACTION_VIEW on the exact URL. Commit `feat: privacy policy link in settings`.

### Task 8: docs/play and README

**Files:** `data-safety.md`, `permission-declarations.md` (Contacts: category Call Screening + justification quoting the CallScreeningService READ_CONTACTS rule; notes for READ_PHONE_STATE, notification listener, SCHEDULE_EXACT_ALARM, coarse location), `reviewer-notes.md` (demo steps: set phone silent, make Raabta the Caller ID app, add a contact, call from it; how to test without a SIM; WhatsApp steps; statement that the screener never blocks), `signing.md` (decision F: generate upload key, Play Console → "Use a different key" → "Export and upload a key from Java keystore", PEPK download + the exact command shown in Console, register the upload certificate, verify the app-signing SHA-256 equals `6578512c6e6129c387daf0c55cbb7ffb9fdc0f6d1f69a1b3b014a36df40178d0`, sign the AAB with the upload key via `jarsigner`, register the GitHub package for developer verification), `console-checklist.md` (account type and the 12×14 closed test, content rating questionnaire, target audience 18+/13+, ads: none, store listing text and graphics sizes, Data safety, Contacts declaration deadline 27 Jan 2027, privacy URL, app access instructions). README: badge "Android 10+ · built for 17", Stack "minSdk 29", Install section with Play path + GitHub path, and a "Why setup asks to be your Caller ID app" paragraph.

- [ ] Commit `docs: Play Store listing, policy and signing notes`.

### Task 9: Emulator verification (release build, R8)

- [ ] **Upgrade:** confirm the emulator's v1.2.6 has chosen contacts, settings and (if any) learned slots, and screenshot them. `adb install -r` the 1.3.0 release APK. Same screens show the same data, no crash (`adb logcat -b crash`), and `call_record` is gone from raabta.db (checked on a debug-to-debug upgrade with `run-as`, since release isn't debuggable). Record the SCHEDULE_EXACT_ALARM state after upgrade.
- [ ] **Call screening survives R8:** grant the role via the setup flow (UI, not adb), silence the phone, background the app, `adb emu gsm call <saved chosen contact's number>`. Raabta's USAGE_ALARM player starts (`dumpsys audio`), stops on `gsm cancel`, and the call itself rang normally (not blocked).
- [ ] Outgoing call (dial from the emulator): no ring-through. Role declined: the status line shows and nothing crashes on an incoming call. Contacts revoked: a call from a saved contact does not reach the screener (expected) and the status line shows.
- [ ] Notification access off + role on + exact alarms denied: does the screened ring still play? (This is the one configuration where the listener's BFGS state doesn't apply.) Report the result. If silent, add exact alarms to `phoneCallsRingThrough`.
- [ ] WhatsApp ring-through regression (needs the user to place a call; see the session notes).
- [ ] Disclosures appear before each grant, and back/tap-outside grants nothing.
- [ ] `./gradlew :app:testDebugUnitTest :app:assembleRelease :app:bundleRelease`.

### Task 10: Release v1.3.0 (ask before push and before `gh release create`)

- [ ] `build: version 1.3.0 (code 10)`. Notes in the v1.2.6 style: what's new (Caller ID step and why, Android 10+ now required, two new setup steps after updating), Install (GitHub APK installs over earlier versions; Play link once live), the Play Protect section, and the SHA-256.
