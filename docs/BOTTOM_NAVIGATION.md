# Optional home navigation and personal News

Enable **Bottom navigation** in Settings → Themes. It is off by default.
Choose two to six shortcuts, replace or swap them, reorder, remove, or restore
the defaults. Translucent glass can be disabled independently. Long-press a tab
to open its menu; Profile also opens the existing account switcher.

Destinations are News, Chats, Contacts, Settings, Profile, Calls, Saved Messages,
and Archive. They use the existing navigation stack. Switching root destinations
retains the original Chats controller and replaces the second controller. Detail
pages, search, selection, and the keyboard hide the bar.

News sources are saved separately for each Telegram user. Include followed
channels, add public channels without joining them, or add personal HTTP(S)
RSS/Atom URLs. Up to 20 explicit sources can be edited, renamed, disabled, or
deleted. External feeds are fetched directly when News refreshes, without
Telegram credentials or browser cookies. HTTP availability follows Android's
cleartext policy. Feed requests run outside the UI thread with timeouts and a
2 MiB decompressed response limit. The timeline opens original messages/articles.

This is a personal timeline, not Telegram's recommended News service. The bar
adapts the original dimensions and artwork to TGX; bitmap blur and highlight
rendering do not reproduce Telegram's complete refraction/animation pipeline.

Rounded clipping uses a software layer on API 16–17; later releases keep the
normal rendering pipeline. Android's native layout direction orders tabs on
API 17+, with manual mirroring for API 16. Tabs expose button roles, selection
state and full labels to accessibility services. Drawing objects are reused;
size-dependent paths and highlights update when the bar changes size.

## Artwork attribution

The four `tgx_nav_*.json` assets are unmodified `tab_chats.json`,
`tab_contacts.json`, `tab_settings.json`, and `tab_news.json` from
[Telegram Android, commit f816ca5](https://github.com/DrKLO/Telegram/tree/f816ca5b092c3c0a6dd91532685c43e1c621f4be/TMessagesProj/src/main/res/raw).
Copyright belongs to the Telegram contributors; these assets are distributed
under that project's GPL-2.0-or-later license and incorporated into this GPL-3.0
project. TGX's existing native Lottie decoder renders outline and selected states.
