# Options Visualizer

A **ClojureScript single-page application** for visualizing European option pricing and Greeks using the Black-Scholes model. Built as preparation for a Jane Street front-end engineering interview.

![Options Visualizer Screenshot](screenshot.png)

---

## Purpose

This application answers a specific question: **given an option contract's parameters, what is its theoretical price, how sensitive is it to market movements, and what does the profit/loss curve look like?**

It serves as both a practical tool for understanding options math and a demonstration of functional UI architecture in ClojureScript — where pure computation, validated state, and reactive rendering compose cleanly without the incidental complexity common in JavaScript SPAs.

---

## Why This Repo Exists

Jane Street's front-end interviews focus on **collaborative problem-solving**, **clean architecture**, and **correctness over cleverness**. This project demonstrates those qualities by:

1. **Separating pure computation from UI** — Black-Scholes math is pure ClojureScript, fully testable without DOM
2. **Using re-frame's signal graph** — when one input changes, all derived values (price + 5 Greeks + P&L) reactively recompute
3. **Validating at boundaries** — malli schemas ensure no invalid data enters the application state
4. **Minimalist, precise UI** — iA Writer-inspired design with constraint-based spacing and typography

## Learning Objectives

By studying / extending this project, you'll understand:

| Concept | Where |
|---------|-------|
| **Event-driven state management** | [events.cljs](src/main/calc/events.cljs), [subs.cljs](src/main/calc/subs.cljs) |
| **Pure functional computation** | [math.cljs](src/main/calc/math.cljs) |
| **Schema-based validation** | [schema.cljs](src/main/calc/schema.cljs) |
| **React components in CLJS** | [views.cljs](src/main/calc/views.cljs) |
| **SVG chart rendering** | PayoffChart in [views.cljs](src/main/calc/views.cljs) |
| **TDD with cljs.test** | [math_test.cljs](src/test/calc/math_test.cljs) |

---

## Architecture

### Data Flow

```mermaid
graph LR
    subgraph User
        UI[Input Fields]
    end
    subgraph "re-frame Event Loop"
        E[events.cljs] -->|:update-param| DB[(app-db)]
        DB --> S[subs.cljs]
    end
    subgraph "Pure Functions"
        M[math.cljs<br/>Black-Scholes + Greeks]
        SC[schema.cljs<br/>malli validation]
    end
    UI -->|dispatches| E
    E --> SC
    SC --> M
    S --> M
    S -->|reactive subs| V[views.cljs]
    V --> UI
```

### Component Tree

```mermaid
graph TD
    A[App] --> H[PageHeader]
    A --> ML[MainLayout]
    ML --> IP[InputPanel]
    IP --> PF1[ParamField :stock]
    IP --> PF2[ParamField :strike]
    IP --> PF3[ParamField :time Yrs]
    IP --> PF4[ParamField :volatility %]
    IP --> PF5[ParamField :rate %]
    ML --> RP[ResultsPanel]
    RP --> PC[PriceCard]
    RP --> GG[GreeksGrid]
    GG --> G1[GreekTile :delta]
    GG --> G2[GreekTile :gamma]
    GG --> G3[GreekTile :theta]
    GG --> G4[GreekTile :vega]
    GG --> G5[GreekTile :rho]
    RP --> MR[MetricsRow]
    A --> PY[PayoffChart SVG]
```

### Calculation Pipeline

```mermaid
flowchart LR
    I[Option Params] --> V{malli<br/>valid?}
    V -->|yes| S[Stock Price S]
    V -->|yes| K[Strike K]
    V -->|yes| T[Time T]
    V -->|yes| σ[Volatility σ]
    V -->|yes| r[Rate r]
    S & K & T & σ & r --> d1[d1 formula]
    S & K & T & σ & r --> d2[d2 formula]
    d1 --> N1[cdf-normal]
    d2 --> N2[cdf-normal]
    N1 & N2 & S & K & T & r --> BS[Black-Scholes Price]
    d1 & d2 & S & K & T & σ & r --> GR[Greeks<br/>Δ Γ Θ ν ρ]
    V -->|no| E[Display Error]
```

---

## The Mathematics

### Black-Scholes Model

The Black-Scholes formula for European options:

#### d₁ and d₂

$$d_1 = \frac{\ln(S/K) + (r + \sigma^2/2)T}{\sigma\sqrt{T}}$$

$$d_2 = d_1 - \sigma\sqrt{T}$$

#### Call Price

$$C = S \cdot N(d_1) - K \cdot e^{-rT} \cdot N(d_2)$$

#### Put Price

$$P = K \cdot e^{-rT} \cdot N(-d_2) - S \cdot N(-d_1)$$

### The Greeks

| Greek | Symbol | Formula | Interpretation |
|-------|--------|---------|----------------|
| **Delta** | $\Delta$ | $N(d_1)$ for call, $N(d_1)-1$ for put | Price change per \$1 move in underlying |
| **Gamma** | $\Gamma$ | $\frac{N'(d_1)}{S\sigma\sqrt{T}}$ | Rate of delta change (curvature) |
| **Theta** | $\Theta$ | $-\frac{SN'(d_1)\sigma}{2\sqrt{T}} - rKe^{-rT}N(d_2)$ for call | Time decay (value lost per day) |
| **Vega** | $\nu$ | $SN'(d_1)\sqrt{T}$ | Price change per 1% change in volatility |
| **Rho** | $\rho$ | $KTe^{-rT}N(d_2)$ for call | Price change per 1% change in rate |

where $N(x)$ is the **cumulative normal distribution** and $N'(x) = \frac{1}{\sqrt{2\pi}}e^{-x^2/2}$ is the standard normal **probability density function**.

### Cumulative Normal Distribution

Implemented via the **Abramowitz & Stegun approximation** (error $|\epsilon| < 7.5 \times 10^{-8}$):

$$N(x) = 1 - N'(x) \cdot \sum_{i=1}^{5} b_i t^i \quad \text{for } x \geq 0$$

where $t = \frac{1}{1 + px}$, $p = 0.2316419$, and:

| $b_1$ | $b_2$ | $b_3$ | $b_4$ | $b_5$ |
|-------|-------|-------|-------|-------|
| 0.319381530 | -0.356563782 | 1.781477937 | -1.821255978 | 1.330274429 |

For $x < 0$, use symmetry: $N(x) = 1 - N(-x)$.

---

## Design Philosophy

### iA Writer Aesthetic

- **Generous whitespace** — constraint-based spacing; typographic scale
- **Flat, borderless cards** — content over chrome
- **Monospace for numbers** — precision and alignment
- **System sans-serif for labels** — readability
- **Single accent color** — muted blue; no gradients, no shadows
- **Light theme only** — `#fafafa` background, `#1a1a1a` text

### Layout Constraints

| Constraint | Value |
|------------|-------|
| Max content width | 720px |
| Card padding | 24px |
| Element gap | 16px |
| Font-size (body) | 14px system sans-serif |
| Font-size (numbers) | 16px monospace |
| Font-size (labels) | 11px uppercase sans-serif |

---

## Getting Started

```bash
npm install        # Install shadow-cljs + React
npm run dev        # Start dev server with HMR
# Open http://localhost:8700
```

### Running Tests

```bash
npm test           # Run cljs.test suite
```

---

## Tech Stack

| Tool | Role |
|------|------|
| [shadow-cljs](https://github.com/thheller/shadow-cljs) | Build tool, HMR, npm interop |
| [re-frame](https://github.com/day8/re-frame) | State management (events → db → subscriptions) |
| [malli](https://github.com/metosin/malli) | Data validation & schemas |
| [uix](https://github.com/pitch-io/uix) | React wrapper for ClojureScript |
| [cljs.test](https://clojurescript.org/tools/testing) | Built-in test framework |

---

## License

MIT
