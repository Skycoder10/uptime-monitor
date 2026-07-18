# AI Collaboration Log

## AI Tech Stack

- **Claude Code (CLI)**, running **Claude Sonnet 5**, as my main pair-programmer for this
  assignment — I used it directly in the repo (file edits, running builds/tests, Docker)
  rather than copy-pasting between a chat window and my editor.
- **Angular CLI** (`ng new`, `ng add @angular/material`) to scaffold the frontend instead
  of asking the model to hand-write `angular.json`/`tsconfig.json` — those have strict
  schemas and I'd rather trust the official generator for that part and let the AI focus
  on actual application code.

I don't have much day-to-day frontend experience, so my approach was to lean on Claude for
the Angular side almost entirely, while reviewing the Spring Boot side more critically
since that's closer to my own background.

## The Prompts That Shipped It

I gave Claude the assignment PDF and asked it to hold off on writing any code until it had
asked me everything it needed to know, since the spec leaves a lot of implementation
choices open ("any language or framework of your choice"). It came back with a round of
clarifying questions before touching the keyboard, e.g.:

> "How should the check interval be fixed or configurable — fixed at 60s via env var, or
> configurable per URL at registration time?"

I picked **per-URL configurable**, which is why the scheduler isn't a naive
`@Scheduled(fixedRate = 60000)` job — it's a single tick every 5s that checks which
monitors are actually due based on their own interval. That one answer shaped
`MonitorScheduler` more than anything else I told it.

Other calls I made in that same round: Postgres over SQLite, polling over
WebSockets/SSE for the live dashboard (simpler, and the check cadence is measured in
seconds/minutes anyway so true push isn't needed), and "non-2xx or timeout counts as
down" with a 5s timeout as the up/down rule.

After that, I had it build backend and frontend module by module (entities → repositories
→ services → scheduler → controller, then models → service → components on the Angular
side), reviewing each piece before moving to the next rather than asking for the whole
app in one shot.

## The Course Corrections

**1. Angular Material CLI flag rejected by its own schema.**
Claude's first attempt to add Angular Material passed `--typography=true`, which the
schematic rejected (`Data path "/typography" must be boolean`) — it needed a bare
`--typography` flag instead of `--typography=true`. Small thing, but a good reminder that
generated CLI invocations still need to actually be run, not just eyeballed.

**2. A real compile bug that only showed up in a production build.**
The "add monitor" dialog component initially looked like this:

```ts
export class AddMonitorDialogComponent {
  readonly form = this.fb.group({ ... });

  constructor(
    private readonly fb: FormBuilder,
    private readonly dialogRef: MatDialogRef<AddMonitorDialogComponent>
  ) {}
}
```

This compiles fine in the dev server but fails `ng build --configuration production` with
`TS2729: Property 'fb' is used before its initialization` — Angular's production build
target uses `useDefineForClassFields`, so the `form` field initializer runs *before* the
constructor body assigns `fb`. I only caught this because I insisted on actually running
`npm run build` locally instead of taking the generated code at face value. The fix was to
switch both dependencies to Angular's `inject()` function as ordinary class fields
(declared before `form`), which sidesteps the ordering problem entirely:

```ts
export class AddMonitorDialogComponent {
  private readonly fb = inject(FormBuilder);
  private readonly dialogRef = inject(MatDialogRef<AddMonitorDialogComponent>);

  readonly form = this.fb.group({ ... });
}
```

**3. Docker wouldn't start at first — and then choked my RAM once it did.**
Docker Desktop refused to start initially (turned out hardware virtualization was off in
BIOS, unrelated to the project). While waiting on that, I had Claude verify the app
without Docker: a portable JDK 21 + Maven run of the backend test suite (`mvn test`,
16/16 passing) and an Angular production build + unit tests (`ng build`, `ng test`, 8/8
passing) directly on the host, so the code was actually exercised rather than just
reviewed. After I enabled virtualization and Docker came up, the `docker compose build`
then immediately maxed out RAM on this 8GB machine and the laptop stopped responding.
Claude ran `wsl --shutdown` to reclaim the memory WSL2 was holding, added a `.wslconfig`
capping the WSL2 VM to 4GB/2 CPUs so it can't repeat that, and rebuilt the two images
sequentially instead of in parallel to keep the peak lower.

**4. A genuinely unhelpful error message, only caught by actually running it.**
Once the stack was up, I had it register `https://example.com` and a deliberately
unreachable URL. The healthy one correctly showed **UP** with a 200 and a response time.
The broken one showed **DOWN**, but the error detail read `"Unreachable: null"` — on this
JVM, `ConnectException` for a refused connection carries a null message, so string
concatenation silently produced garbage. Not something a code review would likely have
flagged, and not something the unit tests caught either, since the tests use JDK 21's own
`HttpClient` against a real (if never-listening) socket, which behaves slightly
differently depending on the platform. Fixed by falling back to the exception's class name
when `getMessage()` is null — after the fix, the same broken URL now correctly shows
`"Unreachable: ConnectException"`. This one only surfaced because I insisted on the actual
end-to-end run described in the README's testing steps, not just the unit tests passing.
