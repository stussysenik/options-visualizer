# Options / Derivatives Visualizer

## Problem Statement

Build an **options visualizer** for Jane Street front-end interview preparation. The application computes and displays Black-Scholes option pricing and Greeks for European-style options. It demonstrates:

- **Pure functional computation** of financial math (BSM, Greeks)
- **Reactive state management** with re-frame's event-driven signal graph
- **Schema-based validation** with malli at every boundary
- **Minimalist UI design** (iA Writer aesthetic) with precise typographic layout
- **SVG payoff chart** showing profit/loss at expiration

## Architecture Decisions

| Decision | Choice | Rationale |
|----------|--------|-----------|
| State management | re-frame | Event-driven signal graph; when underlying price changes, all Greeks recompute reactively |
| Data validation | malli | Schema-validate user inputs at boundaries; no invalid state enters app-db |
| View layer | uix (React) | Modern React hooks; `defui` components; interop with vanilla DOM for SVG |
| Math | Pure CLJS functions | Black-Scholes and Greeks as side-effect-free functions; testable in isolation |
| Styling | Pure CSS | Direct control over every pixel; iA Writer-inspired spacing and typography |
| Testing | cljs.test | Built-in; no extra dependencies |
| Chart | Raw SVG | No charting library; hand-rolled SVG for full layout control |

## Data Model

### Option Parameters (malli schema)

```clojure
[:map {:closed true}
 [:stock      pos-double?]   ;; spot price, > 0
 [:strike     pos-double?]   ;; strike price, > 0
 [:time       pos-double?]   ;; time to expiry in years, > 0
 [:volatility pos-double?]   ;; implied volatility (0.2 = 20%), > 0
 [:rate       [:double {:min 0.0}]]  ;; risk-free rate
 [:type       [:enum :call :put]]]
```

### Option Result (malli schema)

```clojure
[:map {:closed true}
 [:price       :double]
 [:delta       :double]
 [:gamma       :double]
 [:theta       :double]
 [:vega        :double]
 [:rho         :double]
 [:break-even  :double]
 [:max-profit  :double]
 [:max-loss    :double]]
```

### re-frame App DB

```clojure
{:params option-params
 :result (maybe option-result)}
```

## Component Tree

```
App
├── PageHeader        "Options Visualizer"
├── MainLayout        (CSS Grid: inputs | results)
│   ├── InputPanel
│   │   ├── ParamField :stock
│   │   ├── ParamField :strike
│   │   ├── ParamField :time
│   │   ├── ParamField :volatility
│   │   ├── ParamField :rate
│   │   └── TypeToggle   :call | :put
│   └── ResultsPanel
│       ├── PriceCard
│       ├── GreeksGrid
│       │   ├── GreekTile :delta
│       │   ├── GreekTile :gamma
│       │   ├── GreekTile :theta
│       │   ├── GreekTile :vega
│       │   └── GreekTile :rho
│       └── MetricsRow   (break-even, max profit/loss)
└── PayoffChart          (SVG payoff curve)
```

## Test Plan

### Math Module (highest priority — pure functions)
- `cdf-normal` correctness at known points (0 → 0.5, ±∞ → 0/1)
- `pdf-normal` correctness
- Black-Scholes call/put price parity (`C - P = S - K*e^(-rT)`)
- Greeks numeric stability at extreme values
- Boundary conditions (σ → 0, T → 0)

### Schema Module
- Valid option params accepted
- Invalid params (negative, zero, wrong type) rejected

### Events Module
- `:initialize-db` sets defaults
- `:update-param` merges into :params, triggers recompute
- `:toggle-type` flips :call/:put

## Implementation Order (TDD Vertical Slices)

1. **math.cljs** — Core computation layer (test first)
2. **schema.cljs** — malli schemas
3. **db.cljs** — Default app-db
4. **events.cljs** — Update params, validate, trigger recompute
5. **subs.cljs** — Derived subscriptions for Greeks, P&L
6. **views.cljs** — UI components (InputPanel, ResultsGrid, PayoffChart)
7. **core.cljs** — Mount point
8. **style.css** — iA Writer-inspired typography and layout
