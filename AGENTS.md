# Jivana Project Guidelines

## Project overview

Jivana is an Android application focused on helping users build healthier long-term lifestyle habits through gamification and a visual avatar system.

The avatar reflects the user's lifestyle. It should gradually change based on repeated behavioral patterns rather than individual actions.

Core product principles:

* Consistency is more important than perfection.
* Long-term patterns matter more than individual mistakes.
* The application should encourage rather than punish.
* One failed day must not destroy long-term progress.
* Avatar changes should happen gradually.
* The avatar represents the consequences of the user's lifestyle rather than being a virtual pet that needs to be cared for.
* Jivana should feel like a lifestyle simulation supported by habit tracking rather than a traditional habit tracker.

## Technology stack

Use:

* Kotlin
* Jetpack Compose
* Material 3
* MVVM
* Kotlin Coroutines
* Kotlin Flow and StateFlow
* Room Database
* Hilt for dependency injection
* Navigation Compose
* JUnit for unit tests
* Compose UI Tests
* Gradle

Do not introduce additional frameworks or libraries unless they provide clear value and are necessary for the requested functionality.

Do not introduce Firebase, a custom backend, or remote persistence unless explicitly requested.

## Architecture

Use:

MVVM + Repository Pattern + Use Cases

Keep the project as a single Android `app` module for now.

Do not introduce a multi-module architecture unless explicitly requested.

The expected application flow is:

Compose UI
→ ViewModel
→ Use Case
→ Domain Repository Interface
→ Repository Implementation
→ Room

Data should flow back through these layers to the UI.

## Package structure

Use the following base structure:

`data/local/dao`
`data/local/database`
`data/local/entity`
`data/mapper`
`data/repository`

`domain/model`
`domain/repository`
`domain/usecase`

`ui/onboarding`
`ui/home`
`ui/habits`
`ui/checkin`
`ui/avatar`
`ui/progress`
`ui/settings`
`ui/components`

`navigation`
`di`
`util`

Do not create empty packages just to satisfy this structure. Create packages when they are actually needed.

## Domain layer

The domain layer contains business rules.

It should remain independent from Android UI and persistence implementation details wherever reasonably possible.

The domain layer must not depend directly on:

* Jetpack Compose
* Room entities
* Activity
* Fragment
* Android UI components

Examples of domain models may include:

* Habit
* HabitEntry
* AvatarState
* UserProgress
* Achievement

Room entities must not be used directly as domain models.

## Data layer

The data layer is responsible for persistence and data transformation.

Room entities belong under:

`data/local/entity`

DAOs belong under:

`data/local/dao`

Database configuration belongs under:

`data/local/database`

Repository implementations belong under:

`data/repository`

Use mappers to convert between persistence models and domain models when appropriate.

Do not expose Room entities directly to the UI layer.

## Repository pattern

Repository interfaces belong in:

`domain/repository`

Repository implementations belong in:

`data/repository`

ViewModels must not access Room DAOs directly.

## Use cases

Business logic should normally live in use cases.

Potential examples include:

* `CompleteDailyCheckInUseCase`
* `CalculateAvatarStateUseCase`
* `CalculateConsistencyUseCase`
* `GetActiveHabitsUseCase`
* `UnlockAchievementUseCase`

Do not create unnecessary use cases that merely forward a single trivial call.

Prefer simple architecture over unnecessary abstraction.

## Avatar system

The avatar system is a core part of Jivana.

Avatar state should reflect long-term behavioral trends.

Do not implement simplistic rules such as:

`user eats sweets once → avatar immediately becomes less healthy`

Prefer:

`repeated behavior over time → gradual change in relevant avatar state`

Potential avatar dimensions may include:

* energy
* fitness
* nutrition
* sleep
* mood

Do not assume these values must be shown numerically to users.

Whenever possible, state should also be communicated visually through the avatar, animation and environment.

## Habit philosophy

Jivana should not encourage all-or-nothing thinking.

Avoid mechanics where:

* one missed day resets meaningful progress,
* one unhealthy choice causes a large negative consequence,
* users are punished for imperfect behavior.

Prefer rolling consistency calculations such as the last 7 or 30 days.

Streaks may be introduced later, but they should not be the primary measurement of progress.

## UI architecture

Each significant feature should generally have its own package.

A feature may contain:

* Screen
* ViewModel
* UiState
* UiEvent

Example:

`ui/checkin/DailyCheckInScreen.kt`
`ui/checkin/DailyCheckInViewModel.kt`
`ui/checkin/DailyCheckInUiState.kt`
`ui/checkin/DailyCheckInUiEvent.kt`

Do not create files that are not needed by the feature.

Composable functions should primarily:

* render state,
* display UI,
* handle user interaction,
* forward events to the ViewModel.

Do not put business logic directly inside Composable functions.

## ViewModels

ViewModels should communicate with use cases rather than DAOs.

Prefer exposing immutable UI state using:

`StateFlow<UiState>`

Keep mutable state private inside the ViewModel.

Do not perform database operations directly from Composable functions.

## Navigation

Keep navigation definitions centralized under:

`navigation`

Do not scatter raw route strings throughout the project.

Use Navigation Compose.

## Dependency injection

Use Hilt for dependency injection.

Shared dependencies such as databases and repositories should be provided through dependency injection.

Do not manually instantiate repositories or databases inside ViewModels or Composable functions.

## Room

Use Room as the initial persistence solution.

Database migrations should preserve existing user data.

Do not use destructive migrations in production without an explicit reason.

## Strings and localization

All user-visible strings must use Android string resources.

Do not hardcode user-visible text directly inside Composable functions.

The architecture should allow the application to support multiple languages in the future.

## UI and design

Use Material 3.

Do not hardcode arbitrary colors throughout individual screens.

Prefer theme colors and reusable design tokens.

Create reusable UI components when actual reuse exists.

Do not build a large design system prematurely.

## Naming conventions

Follow standard Kotlin naming conventions.

Classes:
`PascalCase`

Functions and properties:
`camelCase`

Constants:
`UPPER_SNAKE_CASE`

Use descriptive names.

Avoid vague names such as:

* Utils
* Helper
* Manager
* Processor

unless the class has a clearly defined responsibility that justifies the name.

## Testing

Business logic should be covered by unit tests.

High-priority areas include:

* avatar state calculation
* consistency calculation
* daily check-in logic
* habit trend calculations
* achievements
* progress calculations

Tests should describe behavior rather than implementation details.

Prefer Given / When / Then structure where appropriate.

When adding or changing meaningful business logic, add or update relevant tests.

## UI tests

Use Compose UI Tests for important user journeys.

Prioritize testing:

* onboarding
* habit selection
* daily check-in
* navigation
* progress

Test user-visible behavior rather than internal Compose implementation details.

## Risk-based verification — mandatory

Use [the testing strategy](docs/development/testing-strategy.md) to select and report
verification. Story acceptance criteria and explicit owner requirements remain mandatory;
this policy never weakens them.

* API 35 / `devDebug`, standard screen width and 100% text are the development defaults.
  Run JVM, instrumentation, Room migration and full development regression tests in DEV,
  selecting scope and timing by risk.
* Before standard DEV instrumentation, confirm the selected emulator uses normal DEV data
  and the device clock. Run LAB tests in their own isolated environment. Preserve existing
  data when switching sessions. Follow the [DEV session preflight](docs/development/testing-strategy.md#dev-session-preflight)
  and record the confirmed mode in the test evidence.
* During implementation, batch coherent changes and run tests for the changed behavior
  and its immediate dependencies. Do not run full instrumentation regression after each
  small fix. Rerun a wider suite only when new scope, failures or remaining risk justify it.
* Before opening a PR with executable changes, run ktlint, detekt, DEV debug lint and JVM
  tests, the DEV debug build and risk-selected DEV instrumentation, including affected migrations.
* Run full DEV instrumentation on API 35 before merging a major feature or at an agreed
  integration checkpoint. A green JVM/build CI run does not replace it.
* During MVP development, run targeted PROD checks only for changes to PROD configuration
  or a documented risk of variant differences. Avoid automatic reruns of shared tests.
  Preserve the PROD variant, its configuration and all existing tests.
* Do not automatically start API 26, 36 or 37 for routine changes. Use targeted
  multi-version tests for platform compatibility, SDK/dependency changes, notifications,
  permissions, system navigation/insets, lifecycle, platform-dependent rendering and
  existing platform exceptions. Select affected versions and boundaries explicitly.
* Temporary screens/placeholders need basic functional and accessibility-semantics checks.
  Target screens, significant layout changes or a concrete accessibility risk require
  PL/EN checks at 320 dp / 200% text. Do not repeat the full visual matrix for small fixes.
  Keep the existing accessibility behavior and required checks for semantics, contrast,
  text scaling and readability.
* During MVP development, detailed TalkBack integration checks are optional for feature
  acceptance and are not a PR merge gate. This applies to existing story criteria for those
  checks. Run them in the [final MVP accessibility audit](docs/development/testing-strategy.md#final-mvp-accessibility-audit)
  after MVP functionality is complete and before release. All other acceptance criteria
  and existing automated tests remain in force.
* Before MVP release and subsequent production releases, run full DEV and PROD regression,
  build both release variants and complete the compatibility matrix, including required
  accessibility and actual-render checks.
* Never delete tests, weaken assertions, disable failing checks or skip story acceptance
  tests to shorten verification. Propose and justify CI changes before modifying CI.
* Every implementation report and PR must state executed tests and results, omitted
  areas and why, residual regression risk, and recommended additional pre-release checks.
  Mark omitted tests NOT RUN with a specific reason. Record the commit/configuration and
  distinguish PASS, FAIL, BLOCKED and NOT RUN;
  never claim an unexecuted or historical test as a new PASS.

## Context and token efficiency

Follow [Context & Token Efficiency](docs/development/context-token-efficiency.md).
Read only story-relevant files, reuse unchanged findings, use targeted searches and
bounded output, and keep full build/test logs local. Batch related work and avoid
frequent process/CI polling. Apply Risk-Based Testing and record a short handoff
when context becomes large. Functional, architecture, safety and acceptance
requirements retain priority. For documentation-only changes, validate content,
links and diff scope; run executable checks only when the change affects them.

## Autonomous work on approved tasks

Owner approval of a task authorizes the routine technical work within its agreed
scope. Proceed without asking the owner to approve those steps again:

* Create branches and worktrees. Modify code, tests, configuration and documentation
  required by the approved task.
* Run Gradle, tests and emulators. Install test APKs on the intended test device
  or emulator. Collect visual evidence for the owner's final review.
* Create commits, push the task branch, create and update pull requests, and monitor
  CI through completion. Diagnose failures and make in-scope corrections.
* Update the relevant Linear issue status and comments to reflect the work and
  recorded verification. Keep pending owner acceptance or release gates visible.

Obtain explicit owner approval before changing product rules, materially changing
the agreed scope, giving final visual acceptance, merging into `develop` or
`master`, publishing to production, or performing destructive operations on user data.

Continue the authorized work while an owner decision is pending when the remaining
steps can proceed independently. Follow the existing security rules, permissions,
branch protections, Risk-Based Testing, and Context & Token Efficiency.

## Coroutines

Use structured concurrency.

Use `viewModelScope` inside ViewModels where appropriate.

Never use `GlobalScope`.

Avoid blocking calls on the main thread.

## Error handling

Do not silently ignore errors.

Avoid broad exception handling such as `catch (Exception)` unless there is a justified reason.

Errors displayed to users should be understandable and should not expose technical implementation details.

## Security

Never commit:

* passwords
* API keys
* access tokens
* signing credentials
* service account credentials
* production secrets

Do not hardcode secrets in source code.

Respect `.gitignore` and keep environment-specific secrets outside version control.

## Git workflow

The main long-lived branches are:

* `master`
* `develop`

Feature work should normally happen on dedicated branches such as:

* `feature/onboarding`
* `feature/avatar-selection`
* `feature/daily-checkin`
* `feature/habit-tracking`

Do not make unrelated changes while implementing a feature.

Keep commits focused and descriptive.

Do not commit generated build files or IDE-specific temporary files.

### GitHub Pull Request Workflow — Mandatory

Every implementation task that modifies repository files MUST end with a GitHub Pull Request.

1. Always create a dedicated feature branch from the latest `develop`, using the naming convention `feature/JIV-XX-short-description`.
2. Never implement new tasks directly on `develop` or `main`.
3. After implementation, run all relevant tests, formatting checks and static analysis.
4. Commit all changes related to the task using a descriptive commit message.
5. Push the feature branch to the remote GitHub repository.
6. Create a Pull Request targeting `develop`.
7. Include the following information in the PR description.
   - Linear issue ID and task summary.
   - Implemented changes.
   - Architecture and database changes.
   - Tests executed and their results.
   - Known limitations or risks.
8. Return the GitHub PR URL in the final implementation report.
9. Merge the Pull Request only with explicit owner approval.

### Definition of Done

A task is fully delivered once all of the following conditions are met.

- Implementation is completed.
- Relevant tests and quality checks have been executed.
- Changes are committed and pushed.
- A GitHub Pull Request targeting `develop` has been created.
- The PR URL is included in the final report.

### Mandatory PR Status Reporting

Every implementation report MUST contain a dedicated **GitHub Pull Request Status** section.

Use exactly one of the following statuses.

- `PR CREATED` — GitHub confirmed that the Pull Request was created successfully.
- `PR BLOCKED` — the Pull Request could not be created.

For `PR CREATED`, include all of the following details.

- Repository name.
- Feature branch.
- Target branch.
- PR number.
- Full GitHub PR URL.
- PR state (OPEN or DRAFT).

For `PR BLOCKED`, include all of the following details.

- Exact reason the PR could not be created.
- Whether changes were committed.
- Whether the feature branch was pushed.
- Commands or actions required to resolve the problem.

**Never report `PR CREATED` unless GitHub has confirmed that the PR actually exists.**

Never substitute a local commit, pushed branch or proposed PR description for an actual GitHub Pull Request.

If PR creation is blocked, do not report the task as fully delivered.

### Existing Branch Safety

If a task begins on an existing branch, follow these steps.

1. Inspect the current working tree and branch history.
2. Check whether the branch contains commits already merged into `develop`.
3. Avoid including unrelated commits or changes in the new PR.
4. Preserve all existing uncommitted work.
5. Never overwrite or discard changes without permission.
6. Never force-push without explicit approval.

### Final Requirement

Creating a GitHub Pull Request is a mandatory part of every future Jivana implementation task.

Do not stop after local implementation and successful tests when PR creation is possible.

## Scope control

When implementing a task:

1. Read and understand the requested behavior.
2. Inspect the existing implementation before making changes.
3. Follow the existing architecture.
4. Reuse existing components where appropriate.
5. Make the smallest coherent change that fully implements the requirement.
6. Add or update relevant tests.
7. Run relevant tests and build checks.
8. Fix problems caused by the implementation.
9. Do not refactor unrelated code unless necessary.
10. Do not implement functionality that was not requested.

If a requirement is ambiguous and the ambiguity could materially affect architecture, data, or user behavior, ask for clarification instead of making a major assumption.

## MVP scope

The initial Jivana MVP should focus on:

1. onboarding,
2. avatar selection,
3. selecting a small number of habits,
4. daily check-in,
5. habit history,
6. consistency measurement,
7. avatar energy and mood,
8. gradual avatar state changes,
9. basic achievements,
10. simple changes to the avatar's environment.

Do not add the following unless explicitly requested:

* social features
* friends
* leaderboards
* calorie counting
* macro tracking
* diet plans
* recipes
* AI coaching
* smartwatch integration
* complex backend infrastructure

## Development priorities

When choosing between multiple reasonable implementations, prefer:

* simple over unnecessarily complex,
* testable over tightly coupled,
* maintainable over clever,
* consistency over premature optimization,
* existing project patterns over introducing new patterns,
* small focused changes over broad refactoring.

Always read this `AGENTS.md` before making changes to the Jivana project.
