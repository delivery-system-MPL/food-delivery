# Food Delivery System

REST API backend for a food delivery system: customers browse
establishments and menus, place orders, and couriers deliver them.
Team university project — see [AGENTS.md](AGENTS.md) for conventions and
build commands.

## Architecture

Feature-first packages under `ru.fooddelivery`. Modules marked
**planned** are required by the course technical specification but not
yet implemented; do not assume they exist.

```text
FoodDeliverySystemApplication.java
│
├── auth                                  implemented
│   ├── controller
│   ├── dto
│   ├── entity
│   ├── exception
│   ├── handlers
│   ├── mapper
│   ├── repository
│   └── service
│
├── error                                 implemented
│   └── entity                            RFC 9457 problem type URNs
│
├── shared                                implemented
│   └── entity                            BaseEntity (id, createdAt, updatedAt)
│
├── admin                                 planned
│   ├── controller
│   ├── dto
│   └── service
│
├── delivery                              planned
│   ├── controller
│   ├── dto
│   ├── entity
│   ├── repository
│   └── service
│
├── establishment                         planned
│   ├── controller
│   ├── dto
│   ├── entity
│   ├── repository
│   └── service
│
├── order                                 planned
│   ├── controller
│   ├── dto
│   ├── entity
│   ├── repository
│   └── service
│
└── user                                  planned
    ├── controller
    ├── dto
    ├── entity
    ├── repository
    └── service
```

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