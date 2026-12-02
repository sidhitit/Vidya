# XD assets

Downloaded 2026-12-02 from the Vidya XD link (View Specs → Assets), one zip per screen.

- `raw/<screen>/` — the files exactly as XD exported them (generic names like `Group 5339.svg`).
- `icons/` — the unique icons, renamed. Colours are baked into the SVGs; in Compose we tint them.
- `logo/` — the small Vidya logo from the Home top bar (36 pt; @3x is 108 px).

| Icon | Used on |
|---|---|
| `ic_home`, `ic_explore`, `ic_bookmark`, `ic_crown`, `ic_profile` | Bottom bar / top bar |
| `ic_bookmark_filled` | Explore (saved state) |
| `ic_back_circle`, `ic_chevron_left`, `ic_chevron_right` | Back buttons, settings rows |
| `ic_play`, `ic_play_gold`, `ic_play_circle` | Player, Series page episode rows |
| `ic_rewind_30`, `ic_forward_30`, `ic_volume` | Player controls (XD skips 30 s, not 10 s) |
| `ic_benefit_unlimited`, `ic_benefit_ads_free`, `ic_benefit_hd`, `ic_benefit_multiple_logins` | Profile → Premium benefits |
| `ic_crown_outline` | Profile |

Not exportable from the link: the login/OTP background poster collage and the large login logo.
Posters and thumbnails in the mock-ups are sample content; the app loads them from the API.
