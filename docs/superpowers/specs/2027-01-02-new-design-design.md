# New design

**Why:** make Masroof look and feel like a banking app the user likes (a video they shared), and make adding cash quicker.

**Approach:** restyle the existing Compose screens. A new UI library or a rewrite would add size and risk for the same result.
Delivered as two PRs so each can be tried on a phone first.

## PR 1: look, adding cash, categories
- Always dark, with white sheets, instead of following the phone's theme.
- **Home:** left today, amount until payday, Add cash, spending bar with top categories, draggable transactions sheet with search and filter.
- **Add cash:** keypad with + − × ÷, swipe to add, green confirmation. The app and the widget open the same screen.
- **Categories:** period budget, forecast, and spending against limits.
- Floating tab bar; pages can also be swiped.

## PR 2: cards
- Store the card's last four digits, which the parser already finds, and fill them in for past messages from their saved text.
- **Cards:** spending this period per card, by bank name when a message has no number, plus cash.
- A coloured dot on each transaction shows its card.

## Not included
- Balances, freezing or ordering cards: Masroof isn't connected to a bank.
- Shop logos: they need internet, and the app has no internet permission.
- A page for people you lend to or owe.
