# News

Aggregated developer-tracker feed: BSG dev/community-manager posts from Reddit, Twitter, and the official forums.

## Entry point

Drawer: "News" (id 601, route `news`).

## Screen — `NewsScreen`

`LazyColumn` of news items.

Each card:
- Author avatar
- Author name + role (Dev, CM, Tester)
- Source icon (Reddit, Twitter, Forum)
- Timestamp (relative — "2h ago")
- Post body — markdown rendered (`compose-markdown`)
- Links open in Chrome Custom Tab

Tap → opens source URL in Chrome Custom Tab.

## Data source

- `NewsAPIService` (Retrofit) → `https://api.developertracker.com/escape-from-tarkov/posts`
- Response: `NewsItem` (model in `news/models/`)
- Fetched on screen open; no caching (every visit re-fetches)

## Premium gating

None.

## Edge cases

- API down → empty list + retry button.
- Long posts truncated with "Read more".
- Rich media (images, embeds) — currently text/markdown only.

## Acceptance criteria

- [ ] List of dev posts from external API.
- [ ] Author/source/timestamp visible.
- [ ] Markdown body.
- [ ] Tap opens source link.

## Rewrite notes

- Add caching (Room-backed news cache; refresh hourly).
- Pull-to-refresh.
- Filter by source.
- The third-party API may go away — consider proxying via your own backend.
