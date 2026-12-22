# Contributing to ComiXed

Thank you for contributing to ComiXed! Please follow these guidelines when setting up your development environment and submitting pull requests.

## Prerequisites

* **Java 25** (Eclipse Temurin recommended)
* **Maven** (use the included `./mvnw` wrapper)
* **Node.js & pnpm** (automatically managed by `frontend-maven-plugin` during Maven builds, or install `pnpm` locally for standalone Angular development in `comixed-webui/`)

## Building Locally

To build the entire multi-module project (backend + Angular frontend):

```bash
./mvnw clean package
```

To run only frontend development tasks inside `comixed-webui/`:

```bash
cd comixed-webui
pnpm install
pnpm test
```

## Commit & Pull Request Guidelines

ComiXed uses **semantic-release** to automatically calculate version numbers, generate `CHANGELOG.md`, and publish GitHub Releases and Docker images.

### Conventional Commits

All pull requests are **squash-merged** into `main`, using the **Pull Request Title** as the final commit message. Your PR title **must** follow the [Conventional Commits](https://conventionalcommits.org) specification:

```text
<type>(<optional-scope>): <description starting with lowercase>
```

| Prefix | Release Impact | Example |
| :--- | :--- | :--- |
| `fix:` | Patch release (`5.0.0` → `5.0.1`) | `fix(rest): handle missing comic metadata gracefully` |
| `feat:` | Minor release (`5.0.0` → `5.1.0`) | `feat(opds): add reading list feed support` |
| `feat!:` / `fix!:` | Major release (`5.0.0` → `6.0.0`) | `feat(api)!: remove deprecated v1 comic endpoints` |
| `docs:`, `chore:`, `refactor:`, `test:`, `ci:` | No release triggered | `chore(deps): bump spring boot version` |

### Branch & Release Model

* **`main` (Next-Major Development):** Development for the next major version happens on `main`. When a new major release branch is created, manually advance the Maven revision and Angular package version on `main` to the next major snapshot (for example, `6.0-SNAPSHOT` after creating `v5`).
* **`vMAJOR` (Stable Releases):** Each major version has a release branch named with its major version, such as `v5`. Commits on that branch determine the minor and patch release numbers:
  * `fix:` produces a patch release (for example, `5.0.0` → `5.0.1`).
  * `feat:` produces a minor release (for example, `5.0.0` → `5.1.0`).
  * Breaking changes that require a new major version belong on `main`, not on an existing `vMAJOR` branch.
  * Release automation publishes the matching `vMAJOR.MINOR.PATCH` tag and updates the `:latest` Docker image.
* **Nightly Releases:** The scheduled release workflow publishes nightly prereleases from `main`.
* **Epic Branches:** Branches named `epic/issue-N` continue to publish issue-specific prereleases.
* **Version Bumps:** After a stable release, automation creates a pull request to update the Maven revision and Angular package version on that release branch. When creating a new major release branch, advancing `main` to the next major snapshot is a separate manual change.
