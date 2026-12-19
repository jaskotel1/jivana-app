# Context & Token Efficiency

Apply these rules alongside [Risk-Based Testing](testing-strategy.md). Preserve
functional requirements, architecture, security and story acceptance criteria.
Efficiency determines the scope and timing of investigation, not the strength of
verification.

## Read and search with a purpose

- Start with AGENTS.md, the current story and its directly relevant contracts and files.
  Follow dependencies when they affect a decision. A complete repository audit requires
  a task-specific reason.
- Reuse findings from unchanged files during the same task. Read them again when their
  content changes, evidence conflicts, context is missing or a decision needs verification.
- Use targeted searches such as rg with a path, symbol or relevant phrase. Read bounded
  sections of large files. Expand only when the initial result cannot answer the question.
- Request only fields needed from GitHub or Linear. Summarize statuses and IDs instead
  of returning full issue descriptions, PR payloads or tool catalogs repeatedly.
- Historical reports and screenshots need a stated connection to the current behavior,
  defect or acceptance criterion before investigation.

## Keep tool output bounded

- Select output limits appropriate to the decision. Filter or summarize large results
  before returning them to context. Increase a limit deliberately when useful evidence
  was truncated.
- Save full Gradle and test logs under an ignored local build directory. Initially read
  the final result and executed test counts. On failure, inspect the failing task,
  assertion and relevant stack frames. Retain the full log for deeper diagnosis.
- Batch independent related reads and searches. Group coherent corrections before
  compiling and running the risk-selected tests.
- Avoid repeatedly reading a log that has not changed. For a running command, use its
  session completion notification where available. Otherwise wait about 30–60 seconds
  between checks, increasing the interval for longer operations.
- Poll CI at meaningful intervals, normally 60 seconds or longer once its job is running.
  Check sooner only for a known imminent completion, failure investigation or user request.
  A status check needs the head SHA, state, conclusion and relevant failed step.
- After an interrupted tool call or uncertain mutation, verify the resulting state
  before retrying. Output limits must not conceal failures.

## Produce only required evidence

Create reports, screenshots and documentation required by the task, acceptance criteria
or a concrete verification need. Reuse an existing report or PR description when it is
the appropriate home for an update. Capture changed screens and relevant configurations.
Do not regenerate an unchanged screenshot set solely to attach a newer timestamp.

Summaries should state the result, changes, evidence, remaining risks and next action.
Link the story or contract instead of repeating its full requirements. Report tests,
omissions and reasons according to Risk-Based Testing. Mark omitted tests NOT RUN
with the reason and record any blocker that prevents a required check.

For documentation-only changes, validate the edited content, local links, examples and
diff scope, and use git diff --check. JVM tests, APK builds, emulator runs and full
regression are needed only if executable behavior, build configuration or specific
acceptance criteria are affected. Existing CI continues to run its configured checks.

## Handoff for a large context

When accumulated context makes continuation inefficient, write one short handoff in
the chat, or update an existing task note if one is needed. Include only:

- Objective and current scope, including accepted decisions and user constraints.
- Checkout path, branch, current commit, PR/Linear status and uncommitted changes.
- Completed work and exact verification results with paths to local logs or evidence.
- Open failures or blockers and the next concrete steps.
- Essential file paths and commands that avoid rediscovering the same information.

Keep it compact and current. Exclude transcripts, full tool output, repeated story
requirements, secrets and unrelated history. In a new session verify live branch/worktree
and external status where needed, then continue from the handoff.
