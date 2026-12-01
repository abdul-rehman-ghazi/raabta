# Data safety form answers

For the developer filling in Play Console → Policy and programs → App content → Data safety.

Play's rule: "collect" means transmitting data from the app off the user's device. Raabta has no INTERNET permission, so it cannot transmit anything. Data that stays on the phone does not have to be disclosed. Source: [Play Data safety help](https://support.google.com/googleplay/android-developer/answer/10787469).

The form must still be completed and submitted, even with nothing to declare.

## Answers

| Question | Answer | Why |
|---|---|---|
| Does your app collect or share any of the required user data types? | **No** | No INTERNET permission. Nothing leaves the phone. |
| Is all of the user data collected by your app encrypted in transit? | Not asked, or "not applicable" | No data is transmitted. Check in Play Console which of the two the form shows. |
| Do you provide a way for users to request that their data is deleted? | Check in Play Console | Not asked when no data is collected. If it is asked: data lives only on the phone, and uninstalling or Settings → Apps → Raabta → Storage → Clear storage deletes it. |
| Data types (location, contacts, phone number, notifications, call data) | Leave all **unselected** | They are read on the phone only and never transmitted. |
| Data shared with third parties | **None** | No SDKs that collect data, no network access. |
| Ads | **No ads** | Raabta contains no ads. |
| Privacy policy URL | `https://abdul-rehman-ghazi.github.io/raabta/privacy/` | Required for every app. Enable GitHub Pages first (see the [console checklist](console-checklist.md)). |

## Keep these true

The "No data collected" answer holds only while the app stays offline. If a later version adds INTERNET, analytics, crash reporting or any SDK that sends data, redo this form before releasing it.

## Where the facts come from

- The policy text is in [docs/privacy/index.md](../privacy/index.md). This form must agree with it.
- Permissions the app declares: VIBRATE, MODIFY_AUDIO_SETTINGS, ACCESS_NOTIFICATION_POLICY, READ_PHONE_STATE, READ_CONTACTS, POST_NOTIFICATIONS, RECEIVE_BOOT_COMPLETED, SCHEDULE_EXACT_ALARM, ACCESS_COARSE_LOCATION. None is INTERNET.
