# Patterns

Short guides for the screens an app builds again and again. Every page has the
same shape: when to use it, a small sketch, the Weave pieces, one sample that
compiles, do/don't, and the template and recipe that go with it.

Start with [Using Weave in an app](../using-weave.md) and
[Choosing the right Weave piece](../choosing.md). To find one component by
keyword, open the [Weave index](../index.md).

## Start an app

- [App shell](app-shell.md) — the frame every screen sits in: top bar, content, bottom bar or rail.

## Show something and move

- [Choosing an overlay](choosing-an-overlay.md) — dialog, sheet, full-screen sheet, menu, picker.
- [Choosing a transition](choosing-a-transition.md) — push, tab, step, fade, modal.
- [Loading, content, empty, error](loading-content-empty-error.md) — the four faces of a screen that loads.

## Work with a list

- [Paging](paging.md) — load more at the end without losing the scroll.
- [Search](search.md) — a field, scopes, suggestions and results.
- [Filter and sort](filter-and-sort.md) — active filters visible, one order at a time.
- [Selection mode](selection-mode.md) — pick many, then act once.
- [Date-grouped history](date-grouped-history.md) — a ledger by day with totals.
- [Pull to refresh and stale data](pull-to-refresh-and-stale-data.md) — keep the old rows while the new ones load.

## Change data

- [Create, edit and delete, with undo](create-edit-delete-with-undo.md) — one task at a time, and a way back.
- [Validation](validation.md) — errors next to the field and at the top.
- [Offline](offline.md) — work on what is saved, say what is waiting.

## People

- [Auth and entry](auth-and-entry.md) — sign in, sign up, code, reset.
- [Lock](lock.md) — PIN, passphrase, fingerprint.

## Make it yours

- [Settings](settings.md) — grouped rows that apply at once.
- [Notifications](notifications.md) — channels, the small icon, the copy voice.

## Whole journeys

Small apps with made-up data that run in the catalog's Flows tab:

- [Records](flows/RecordsCrudFlow.md) — list, detail, edit, delete with Undo, archive many.
- [Entry](flows/EntryFlow.md) — launch, onboarding, sign-up, code, permission.
- [Settings and safety](flows/SettingsSafetyFlow.md) — settings, theme, app lock, about.
- [Offline and sync](flows/OfflineSyncFlow.md) — work offline, a failed sync, a retry.

## Templates

Every template is a whole screen with a recipe. Copy the closest one:

| Template | For |
|---|---|
| [WeaveListScreen](templates/WeaveListScreen.md) | any collection: search, filters, paging, selection |
| [WeaveDatedListScreen](templates/WeaveDatedListScreen.md) | a list grouped by day with totals |
| [WeaveSearchScreen](templates/WeaveSearchScreen.md) | a search page: recents, suggestions, scopes, results |
| [WeaveDetailScreen](templates/WeaveDetailScreen.md) | one record: hero, details, actions |
| [WeaveProfileScreen](templates/WeaveProfileScreen.md) | a person or account with tabs |
| [WeaveFormScreen](templates/WeaveFormScreen.md) | create or edit with save and discard |
| [WeaveSettingsScreen](templates/WeaveSettingsScreen.md) | preferences with search |
| [WeaveAboutScreen](templates/WeaveAboutScreen.md) | app info, links and licences |
| [WeaveChangelogScreen](templates/WeaveChangelogScreen.md) | "What's new" |
| [WeaveAuthScreen](templates/WeaveAuthScreen.md) | sign in, sign up, forgot password |
| [WeaveCodeVerifyScreen](templates/WeaveCodeVerifyScreen.md) | a one-time code |
| [WeaveLaunchScreen](templates/WeaveLaunchScreen.md) | the branded start before the first screen |
| [WeaveOnboardingFlow](templates/WeaveOnboardingFlow.md) | a first-run walkthrough |
| [WeavePermissionScreen](templates/WeavePermissionScreen.md) | one permission with its reason |
| [WeaveLockScreen](templates/WeaveLockScreen.md) | PIN or passphrase |
| [WeaveStatusScreen](templates/WeaveStatusScreen.md) | empty, error, offline, success, maintenance |
