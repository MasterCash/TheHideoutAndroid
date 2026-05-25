# Bitcoin

Live in-game bitcoin price + profit calculator for the Bitcoin Farm hideout module.

## Entry point

Drawer: "Bitcoin Price" (id 401, route `bitcoin`).

## Screen — `BitcoinPriceScreen`

Layout:
- Lottie bitcoin animation (`R.raw.bitcoin`) as background flourish
- Big "current price" — derived from the Physical Bitcoin item's flea price (`Item.id = "59faff1d86f7746c51718c9c"`, the Tarkov item id for "0.2BTC")
- "Last updated" timestamp
- Price chart — 7-day low price chart from Apollo `HistoricalItemPricesQuery("59faff1d86f7746c51718c9c")`
- **Bitcoin Farm calculator:**
  - Slider for GPU count (1-50)
  - Slider for level requirement (need Lv1 for 1-9 GPUs, Lv2 for 10-24, Lv3 for 25-50)
  - Calculated:
    - Production rate (`(0.05 + (cardCount - 1) * 0.041) / 24` BTC/hr)
    - BTC per day
    - Daily profit (BTC/day × current price)
    - Time to recoup GPU investment
    - Time to next bitcoin
- "Price moon" celebration — `R.raw.bitcoin_rocket` Lottie when price exceeds previous all-time high

## Data sources

- `tarkovRepo.getItemByID("59faff1d86f7746c51718c9c"): Flow<Item>` — current bitcoin price
- `apolloClient.query(HistoricalItemPricesQuery(...))` — 7-day chart
- GPU price — same lookup but for GPU item id (`5c0fa877d174af02a012e1cf`)

## Production formula

```
btcPerHour = (0.05 + (numGPUs - 1) * 0.04125) / 24
```

This is the wiki-known formula; verify against in-game tooltip if BSG tweaks.

## Edge cases

- Bitcoin Farm at 0 GPUs → no production, all profit values null
- Bitcoin price not yet synced → loading state
- GPU price unknown → recoup time blank

## Premium gating

None.

## Acceptance criteria

- [ ] Current bitcoin price prominently displayed.
- [ ] Production calculator with GPU slider.
- [ ] Daily profit calc using current flea price.
- [ ] Price chart.
- [ ] Pretty Lottie background.
- [ ] Recoup time calc using GPU prices.
