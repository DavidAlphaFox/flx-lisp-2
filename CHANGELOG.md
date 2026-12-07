# Changelog

All notable changes to the FLX Lisp library are documented in this file. The project follows
[Semantic Versioning](https://semver.org/).

## [2.0.4] - 2026-12-07

### Added

- Support for recovering a `FlxVM` session after script cancellation: calling `vm.start()` on a
  stopped VM transitions it back to `STARTED` while preserving existing session bindings, without
  recreating the interpreter.
- Complete FLX Lisp language and standard library reference documentation
  (`docs/reference/flx-reference.md`) and a script cancellation and recovery example in `README.md`.

### Fixed

- `FlxRepl` now checks `vm.canContinue()` between top-level forms so remaining forms do not run
  after `vm.stop()`.
- Tail-recursive `recur` calls in `DefinedFunction` now check `vm.canContinue()` so infinite
  tail-recursive functions stop cleanly on `vm.stop()`.
- Synchronized `FlxVM` state transitions on `pauseLock` and snapshotted observers before notifying.

## [2.0.3] - 2026-11-11

### Fixed

- A function or parameter that a program defines with the name of a built-in function, such as
  `(fun sum [a b] (+ a b))` or a parameter called `min`, is now called instead of the built-in.
  Calls written before the definition reach it too, and a parameter shadows the built-in only
  inside its own function. Built-ins work as before when nothing shadows them.

## [2.0.2] - 2026-11-11

First public release on Maven Central as `org.fuusio.flx:flx`.

- FLX Lisp parser, evaluator and virtual machine (`FlxVM`) for Kotlin and Android.
- About 350 built-in functions and 44 macros: arithmetic and math, strings, collections and
  sequences, maps, JSON, dates, random numbers, logging, timers and observables.
- Functions, closures, `loop`/`recur`, threading macros, `try`/`catch` and objects.
- No reflection: FLX programs cannot load classes or call Java methods that FLX does not define.

[2.0.4]: https://github.com/Fuusio/flx-lisp-2/releases/tag/v2.0.4
[2.0.3]: https://github.com/Fuusio/flx-lisp-2/releases/tag/v2.0.3
[2.0.2]: https://github.com/Fuusio/flx-lisp-2/releases/tag/v2.0.2
