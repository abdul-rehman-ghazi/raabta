# Play Console checklist

For the developer. Work top to bottom. Do not submit for review until GitHub Pages is on (see Before submitting).

## Before you start

- [ ] **Account type.** A personal developer account created after November 13, 2023 must run a closed test with at least 12 testers, opted in continuously for at least 14 days, before it can apply for production access. A personal account created before that date does not. For an organization account, check in Play Console whether the rule applies. Source: [Play help](https://support.google.com/googleplay/android-developer/answer/14151465).
- [ ] If the test applies: line up 12 testers now and ask them to opt in on the closed test as soon as it exists. The 14 days start when they opt in, so this is the long pole.

## App setup

- [ ] **Create the app.** Package `com.hotmail.arehmananis.raabta`, name Raabta, free, app (not game).
- [ ] **Signing.** Follow [signing.md](signing.md) before the first upload. It cannot be changed after open testing or production.
- [ ] **Store listing.** Texts below. Assets: app icon 512 × 512 PNG, feature graphic 1024 × 500, at least 2 phone screenshots. Check sizes and formats in Play Console. Category suggestion: Tools (or Lifestyle).
- [ ] **Content rating.** Answer the questionnaire honestly. Raabta has no violence, sexual content, profanity, drugs, gambling, user-generated content, location sharing with others or purchases.
- [ ] **Target audience.** Choose 18 and over. Raabta is not designed for children.
- [ ] **Ads.** Declare that the app contains no ads.
- [ ] **Data safety.** Fill the form from [data-safety.md](data-safety.md).
- [ ] **Privacy policy URL.** `https://abdul-rehman-ghazi.github.io/raabta/privacy/`. The page source is [docs/privacy/index.md](../privacy/index.md).
- [ ] **Contacts declaration.** Use [permission-declarations.md](permission-declarations.md): Q1 Call Screening, Q2 the pasted justification. Compliance is mandatory from January 27, 2027, and Console offers a 30-day automatic self-extension. Check in Play Console where the declaration is requested and the exact deadline shown.
- [ ] **App access and reviewer notes.** Paste from [reviewer-notes.md](reviewer-notes.md). No login is needed.
- [ ] **Other declarations.** Check in Play Console whether anything else is requested for READ_PHONE_STATE, the notification listener or SCHEDULE_EXACT_ALARM. Short notes are ready in [permission-declarations.md](permission-declarations.md).

## Before submitting

- [ ] **Enable GitHub Pages.** Repo Settings → Pages → Deploy from a branch → branch `main`, folder `/docs`. Open the privacy URL in a browser and confirm it loads. `docs/_config.yml` keeps the internal plans and specs from being published.
- [ ] Confirm App integrity → App signing shows SHA-256 `6578512c6e6129c387daf0c55cbb7ffb9fdc0f6d1f69a1b3b014a36df40178d0` (see [signing.md](signing.md)).

## Release

- [ ] **Closed test.** Upload the AAB to a closed test track, add the testers, and wait for the 14 days if the rule applies.
- [ ] **Apply for production** when Console allows it. Review usually takes seven days or less.
- [ ] **Production release.** Roll out to production.

## Store listing text drafts

**Title** (Raabta)

```
Raabta
```

**Short description** (80 characters or fewer)

```
Namaz auto-unmute. Rings through for the people who matter.
```

**Full description** (limit 4,000 characters)

```
Raabta (Urdu for "connection") does two things.

1. It brings your phone's sound back after namaz.
Silence the phone near a prayer time, or tap Namaz now, and the sound returns after that prayer's minutes. Raabta never silences anything on its own.

2. It lets the right people ring through.
Chosen contacts, and anyone who calls twice within a few minutes, ring on the alarm stream even when the phone is silent. This works for phone calls and for WhatsApp calls.

More:
- Learns your jamaat time. After three similar silences for a prayer, Raabta knows your usual time.
- Sleep-aware. A night schedule decides who may wake you.
- One gentle reminder after a long ordinary silence. Raabta will not unmute a silence you chose.
- Prayer times for your location or a city you pick.
- Quick Settings tile and a home-screen widget.

Privacy:
- Raabta has no internet permission. Nothing leaves your phone.
- No ads, no analytics, no accounts.
- Raabta never blocks, silences or rejects a call.

Setup asks for a few permissions, and explains each one first:
- Notification access, to notice WhatsApp calls.
- Do Not Disturb access, to bring the sound back.
- Caller ID & spam app, so Android can show Raabta incoming phone numbers. Phone-call ring-through also needs Notification access, which stops the ring when the call ends. Only one app can hold this role. Declining it keeps WhatsApp ring-through, namaz unmute, learning and sleep working.
- Contacts, so Android shows Raabta calls from your saved contacts.
- Approximate location, once, for prayer times. Optional.

Privacy policy: https://abdul-rehman-ghazi.github.io/raabta/privacy/
```
