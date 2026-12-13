## Git hooks (lefthook)

Commits and pushes run a set of checks via [lefthook](https://lefthook.dev).
Install it once per machine (see the [official installation
guide](https://lefthook.dev/#how-to-install-lefthook)), then create the local
`.git/hooks` shims:

> **Note:** The pre-commit hook runs `license-eye`, so the
> [license-eye](https://github.com/apache/skywalking-eyes) tool must also be
> installed and available on `PATH` for the hooks to work.

```bash
lefthook install
```
