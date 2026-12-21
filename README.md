# Jenkins Shared Library — QualiBytesShop

Reusable pipeline steps for the [QualiBytesShop](https://github.com/Satyams-git/Qualibytes-Ecommerce) CI/CD pipeline.

> Originally based on the Jenkins shared library by **Shubham Londhe** ([TrainWithShubham](https://github.com/LondheShubham153)), extended and rewritten for this project.

A shared library keeps pipeline logic in one place. Many Jenkinsfiles can call the same tested steps (`docker_build(...)`, `trivy_scan(...)`) instead of each one copying the same shell commands.

## Steps

Every step lives in `vars/<name>.groovy`, and its usage is documented at the top of that file.

| Step | What it does |
|---|---|
| `clean_ws()` | Deletes the workspace so every build starts clean |
| `clone(url, branch)` | Clones a repository. Prefer `checkout scm` when the Jenkinsfile comes from Git |
| `skip_ci_commit()` | Returns `true` when the last commit came from Jenkins itself or contains `[ci skip]`, which stops the webhook build loop |
| `run_tests()` | Runs `npm ci && npm test` inside a `node:22-alpine` container. Marks the build UNSTABLE if there is no test script |
| `docker_build(imageName:, imageTag:, dockerfile:, context:)` | Builds an image |
| `trivy_scan(image: \| path:, severity:, failOnVulnerabilities:)` | Scans an image or a folder for CVEs and secrets, and archives the report |
| `docker_push(imageName:, imageTag:, credentials:, pushLatest:)` | Logs in, pushes and logs out |
| `update_k8s_manifests(imageTag:, images:, branch:, ...)` | GitOps: writes the new tag into the manifests and pushes the commit for Argo CD |
| `generate_reports(projectName:, imageName:, imageTag:)` | Archives a short build summary |

## Setup in Jenkins

1. **Manage Jenkins → System → Global Trusted Pipeline Libraries → Add**
   - Name: `Shared`
   - Default version: `main`
   - Retrieval method: Modern SCM → Git → your fork of this repository
2. Required plugins: *Pipeline*, *Git*, *Credentials Binding*, *Workspace Cleanup* (the Docker steps call the `docker` CLI directly).
3. Credentials (**Manage Jenkins → Credentials → Global**):

   | ID | Kind | Value |
   |---|---|---|
   | `docker-hub-credentials` | Username with password | Docker Hub username + [access token](https://docs.docker.com/security/for-developers/access-tokens/) |
   | `github-credentials` | Username with password | GitHub username + [personal access token](https://github.com/settings/tokens) with write access to the app repository |

## Pin a version

Load a fixed release (a Git tag) in the Jenkinsfile, not the moving `main` branch:

```groovy
@Library('Shared@v2.0.0') _
```

With `@Library('Shared') _`, every build uses whatever is on `main` at that moment. A breaking change here would then break every pipeline at once. With a pinned tag, each project upgrades when it is ready.

To release a new version:

```bash
git tag -a v2.1.0 -m "Describe the change"
git push origin v2.1.0
```

## Security notes

- Secrets are always passed to `sh` inside **single-quoted** strings (`sh '...$PASSWORD...'`). The shell expands them, not Groovy, so Jenkins masks them and they never show up in the build log or in the process list.
- `update_k8s_manifests` hands the GitHub token to Git through `GIT_ASKPASS`. The token is never saved in `.git/config`.
- `docker_push` runs `docker logout` when it finishes, so the Docker Hub login is not left on the agent.

## Versions

| Tag | Notes |
|---|---|
| `v2.0.0` | Parameterised steps (no hard-coded user, repository or file names), `skip_ci_commit`, real test runner, Trivy image scan with quality gate, no secret leaks |
