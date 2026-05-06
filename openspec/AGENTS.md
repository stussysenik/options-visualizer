# OpenSpec — Options Visualizer

## AGENTS.md

This directory contains specifications for the Options Visualizer project.

### Structure

```
openspec/
├── AGENTS.md           ← you are here
└── specs/
    └── options-visualizer.md  ← project specification
```

### Workflow

1. **Propose** — Create a spec in `specs/` describing the problem, architecture, and plan
2. **Build** — Implement following TDD vertical slices per `tdd` skill
3. **Verify** — All tests pass (`npm test`), build compiles (`npm run release`)
4. **Archive** — Move completed specs to `specs/archive/`

### Spec Template

```markdown
# Title

## Problem Statement
## Architecture Decisions
## Data Model
## Component Tree
## Test Plan
## Implementation Order
```

### Principles

- Pure computation separated from UI (re-frame handler → subscription → view)
- malli schemas at every boundary
- TDD: test first, then implement
- Minimal, iA Writer aesthetic — constraint-based spacing, no visual artifacts
