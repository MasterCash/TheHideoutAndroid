# Currency Converter

Convert between RUB, USD, and EUR using in-game trader exchange rates (not real-world FX).

## Entry point

Drawer: "Currency Converter" (id 402, route `currency_converter`).

## Screen — `CurrenyConverterScreen` (sic — typo in filename and route comment)

Three input fields stacked: RUB, USD, EUR.

Behavior:
- Typing in any field updates the other two reactively.
- Conversion rates:
  - 1 USD = ~140 RUB (Peacekeeper rate)
  - 1 EUR = ~155 RUB (Skier rate)
  - Rates pulled from the corresponding currency items' trader prices (item ids for Roubles `5449016a4bdc2d6f028b456f`, Dollars `5696686a4bdc2da3298b456a`, Euros `569668774bdc2da2298b4568`) via `tarkovRepo`.

Helper functions: `euroToRouble(eur)`, `dollarToRouble(usd)`, etc. — defined in `features/currency/`.

## Data sources

- `tarkovRepo.getItemByID(currencyId)` — for each of the three currencies, gets their `pricing.sellFor` against Peacekeeper / Skier for the rate.

## Edge cases

- Currency items missing pricing (offline / first launch before sync) — fall back to hardcoded values.
- Negative or non-numeric input — silently coerce.
- Decimal entry: USD and EUR allow decimals; RUB is integer.

## Premium gating

None.

## Acceptance criteria

- [ ] Three reactive input fields.
- [ ] Live rate from in-game prices.
- [ ] Decimal precision sensible (USD/EUR 2dp; RUB whole).
- [ ] Handles offline gracefully.
