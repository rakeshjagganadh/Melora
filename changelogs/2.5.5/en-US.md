# MELORA 2.5.5

## Improved
- The Wrapped and listening-receipt launch promos now show MELORA's own branding instead of the upstream artwork. ([#12](https://github.com/rakeshjagganadh/Melora/pull/12))
- A short gratitude dialog now appears occasionally — once every 25 launches — thanking the original SimpMusic creators and everyone who uses MELORA. ([#11](https://github.com/rakeshjagganadh/Melora/pull/11))

## Fixed
- Playback no longer fails when YouTube refuses the player request (for example an expired session or a distrusted visitor id): the app retries anonymously and falls back to independently resolved streams. ([#12](https://github.com/rakeshjagganadh/Melora/pull/12)) ([#4](https://github.com/rakeshjagganadh/Melora-Core/pull/4))
- Player error messages now distinguish connection failures from unavailable or restricted tracks instead of blaming the connection for every failure. ([#12](https://github.com/rakeshjagganadh/Melora/pull/12)) ([#4](https://github.com/rakeshjagganadh/Melora-Core/pull/4))
