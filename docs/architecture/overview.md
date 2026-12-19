# Architecture overview

Jivana currently uses a single Android `app` module. Code inside the module is
organized into package-level layers so that responsibilities remain clear as
the application grows.

## Layers

- `core` contains shared elements that are not owned by a specific feature.
  The application uses one shared Material 3 theme located under
  `core/ui/theme`. It defines the fixed application color scheme, typography,
  and shapes used by all Compose UI.
- `data` is the place for data sources, mapping, and implementations of
  repository contracts. Room stores habit definitions, dated history, cycle policy snapshots,
  period revisions, cycle points and recovery effects.
- `domain` is reserved for framework-independent business models, repository
  contracts, and use cases. It must not depend on Android, Compose, Room,
  `data`, or `presentation`.
- `presentation` contains Compose UI and application navigation. New UI
  functionality should be grouped by feature under `presentation/feature`
  instead of being organized only by technical type.
- `di` is the composition boundary for dependency injection. Hilt provides the database, repositories, use cases and policy inputs.

## Dependency direction

The primary dependency direction is:

```text
presentation -> domain
data         -> domain
```

UI code must access application behavior through domain contracts rather than
directly using Room or another concrete data source. The domain layer remains
independent of UI and infrastructure frameworks.

## Accepted extensions

- [ADR 0001](../decisions/0001-habit-capacity-and-cycle-identity.md) defines profile capacity, the migration from Room v9 and an explicit current cycle with historical cycles per habit.
- [ADR 0002](../decisions/0002-separate-points-coins-and-environments.md) defines isolated cycle points, separate profile currency and durable ownership, plus distinct residential room and vacation state.
- The [product contracts](../product/JIVANA_MVP_EXPANSION_SPEC.md) describe the observable behavior. Keep the existing single app module, domain rules in use cases and Room transactions in the data layer.
