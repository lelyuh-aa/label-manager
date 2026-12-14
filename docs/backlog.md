# Backlog

Agreed ideas and follow-ups that are out of scope of the work they came from.

| Item | Origin | Notes |
|---|---|---|
| List rows at the largest font | Favorites feature | At font scale 2.0, artist rows break in Roster, Market and Favorites: the genre badge on the avatar overflows and names shrink to a few letters. It happens on `main` too, so it was kept out of the feature. |
| Listing price editing | Favorite listed alert | Let a seller change the asking price of an open listing: an endpoint, an edit screen and rival labels doing it too. Labels that starred the artist get a "price changed" activity event and a system notification. Until then a new price takes a withdrawal and a new listing. **In progress**: the backend is in `feature/listing-price-backend`, the app follows in `feature/listing-price-app`. |
| Hint about blocked notifications | Favorite listed alert | When notifications are blocked in the system settings, the alert switches on the Profile tab look on but nothing arrives. Show a hint there with a link to the system notification settings. |
| Newest alerts at the notification limit | Favorite listed alert | Android limits how many notifications an app can show at once (about 50). Alerts are posted oldest first, so after a long time offline the newest ones may be dropped; every event is still in Activity. Keep the newest alerts instead, favorites before sales. |
| Anti-fraud system | Ratings | Detect labels that trade with each other only to gain. The ratings already ignore an artist who returns to a label within 30 days, but every deal still raises the artist's value: ten deals at $1 between two accounts took one label's net worth from $13.9M to $77.4M. To prove that it works, let some rival labels cheat on purpose, with configurable behaviour. |
| Deal fees that depend on the rating | Ratings | The platform earns a fee from each deal, and the label's rating affects its amount. Needs the anti-fraud system first, because net worth can be inflated, and probably a history of the ratings to explain a fee. |
| Rating rewards and seasons | Ratings | Rewards for the best labels, and seasons after which the ratings start anew. |
| Overtaken alert | Ratings | An activity event and a system notification when another label overtakes yours. |
| Market slows down over time | Ratings | Every deal raises an artist's value while the total money stays almost the same, so fewer labels can afford them. On a server that runs all the time, about 220 deals a day fall to 20–45 within a month. By then a typical rival is worth about $170–205M and a new label about $15M. |
| Rival prices that follow demand | Listing price editing | Rivals raise the price of a listing that many labels have in their favorites. With one user, as in the app's `mock` flavor, starring an artist would then make it dearer at once and bring an alert about it, which punishes using favorites; it needs a threshold or several users. |
