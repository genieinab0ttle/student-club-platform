# Open and review the final platform

This is a separate review copy. Keep your existing project folder unchanged.

1. Extract this ZIP. Open the `winx-final-review` folder in VS Code.
2. Open VS Code's terminal. Run:

```bash
bash scripts/start-demo.sh
```

Choose any local demo password of at least eight characters. It will not appear while typing. Wait until the backend has started.

3. Open a second terminal in the same folder:

```bash
cd frontend
npm ci
npm run dev
```

4. Open http://localhost:5173. Sign in as `head@sdu.edu.kz` with the password you chose. The other demo emails are `member@sdu.edu.kz`, `coordinator@sdu.edu.kz`, `candidate@sdu.edu.kz`, and `finance@sdu.edu.kz`.

The demo contains example data in a temporary database. Restarting resets it. Your existing PostgreSQL database is not touched. Use [persistent setup](docs/final-local-demo.md) when you want saved PostgreSQL records.

## Check and share the branch

The ZIP includes the original Git history plus new AI-assisted review commits. It opens on `feature/final-platform`; `main` is unchanged. The connected GitHub integration could read the repository but could not create a remote branch (HTTP 403), so these commits have not been pushed.

To publish just this branch from your Mac, after reviewing it:

```bash
git status
git branch --show-current
git push -u origin feature/final-platform
```

Expected branch: `feature/final-platform`. Expected status: clean. This push does not merge anything into main. You may need to sign in to GitHub with an account that has write access. If the branch already exists remotely, stop and check it rather than force-pushing.

Send teammates the branch link after a successful push:
https://github.com/genieinab0ttle/student-club-platform/tree/feature/final-platform

## What changed

- New forest-green dashboard and responsive role navigation.
- Candidate and finance roles added to the existing three roles.
- Own-club announcements.
- Interview creation, one-candidate reservation, cancellation and duplicate/concurrency protection.
- Club allocation, expense records and exact remaining balance in KZT.
- Existing meeting management and room approval workflow retained.
- Tests, current architecture diagrams, ADRs, security/observability notes and launch instructions.

## Verified here

- Clean backend package: 33 tests, 0 failures/errors/skips; BUILD SUCCESS.
- Frontend production build and ESLint: passed.
- Running demo API: all five logins, role restrictions, announcement reads, interview reserve/release, financial summary and room approval passed.
- Visual browser verification could not run in this environment. Review the actual screens on your Mac before the defense.
- PostgreSQL concurrency behavior still needs checking on the demonstration computer; automated tests use H2.

Read [functions and rules](docs/final-review.md) before presenting. This is a review implementation, not a claim that every production concern is solved. Contribution records should describe what each person actually did.
