# Backlog

Agreed ideas and follow-ups that are out of scope of the work they came from.

| Item | Origin | Notes |
|---|---|---|
| List rows at the largest font | Favorites feature | At font scale 2.0, artist rows break in Roster, Market and Favorites: the genre badge on the avatar overflows and names shrink to a few letters. It happens on `main` too, so it was kept out of the feature. |
| Listing price editing | Favorite listed alert | Let a seller change the asking price of an open listing: an endpoint, an edit screen and rival labels doing it too. Labels that starred the artist get a "price changed" activity event and a system notification. Until then a new price takes a withdrawal and a new listing. |
| Hint about blocked notifications | Favorite listed alert | When notifications are blocked in the system settings, the alert switches on the Profile tab look on but nothing arrives. Show a hint there with a link to the system notification settings. |
| Newest alerts at the notification limit | Favorite listed alert | Android limits how many notifications an app can show at once (about 50). Alerts are posted oldest first, so after a long time offline the newest ones may be dropped; every event is still in Activity. Keep the newest alerts instead, favorites before sales. |
