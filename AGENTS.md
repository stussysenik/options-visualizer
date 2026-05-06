# AGENTS.md — Options Visualizer

## Build & Test

```bash
npm install       # Install dependencies
npm run dev       # Start dev server (http://localhost:8700)
npm test          # Run cljs.test suite
npm run release   # Production build
```

## Tech Stack

- **shadow-cljs** — Build tool, HMR
- **re-frame** — State management (events → db → subscriptions)
- **malli** — Schema validation
- **uix** — React wrapper (defui, hooks)
- **cljs.test** — Built-in test framework

## Code Style

- Pure computation in `math.cljs` — no side effects, testable
- malli schemas at every boundary in `schema.cljs`
- re-frame events dispatched from views, never direct mutation
- CSS in `resources/public/css/style.css` — single file, no preprocessor
- Follow iA Writer aesthetic: generous whitespace, flat design, monospace for numbers

## Testing (TDD)

Follow vertical-slice TDD: one test → one implementation → refactor.

```bash
npm test          # Runs all tests via shadow-cljs :test build
```

Test files live in `src/test/` mirroring `src/main/`.

## Project Structure

```
src/main/calc/
├── core.cljs       # Entry point, re-frame init, mount
├── math.cljs       # Pure functions: Black-Scholes, Greeks, CDF
├── schema.cljs     # malli schemas for option params and results
├── db.cljs         # Default re-frame app-db
├── events.cljs     # re-frame event handlers
├── subs.cljs       # re-frame subscriptions (reactive derived data)
└── views.cljs      # UI components (uix defui)

src/test/calc/
└── math_test.cljs  # Tests for pure math functions

resources/public/
├── index.html
└── css/style.css

openspec/
├── AGENTS.md
└── specs/options-visualizer.md
```
