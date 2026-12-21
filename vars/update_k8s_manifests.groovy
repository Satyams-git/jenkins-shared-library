/**
 * GitOps step: writes the new image tag into the Kubernetes manifests and
 * pushes the change to Git. Argo CD sees the commit and deploys it.
 * Jenkins itself never needs access to the cluster.
 *
 * Usage:
 *   update_k8s_manifests(
 *     imageTag:       env.BUILD_NUMBER,                    // required
 *     images:         ['myuser/qbshop-app', 'myuser/qbshop-migration'],
 *     manifestsPath:  'kubernetes',                        // default
 *     branch:         'main',                              // branch to push to
 *     gitCredentials: 'github-credentials',                // username + personal access token
 *     gitUserName:    'Jenkins CI',
 *     gitUserEmail:   'jenkins@ci.local'
 *   )
 *
 * Nothing project-specific is hard-coded: every "image: <name>:<tag>" line
 * for the listed images, in any YAML file under manifestsPath, is updated,
 * and the repository URL is read from the checked-out workspace.
 *
 * The commit is made by gitUserName / gitUserEmail and its message contains
 * "[ci skip]", so the next build can recognise it and stop
 * (see skip_ci_commit) instead of looping forever.
 */
def call(Map config = [:]) {
    def imageTag       = config.imageTag ?: error("update_k8s_manifests: imageTag is required")
    def manifestsPath  = config.manifestsPath  ?: 'kubernetes'
    def gitCredentials = config.gitCredentials ?: 'github-credentials'
    def gitUserName    = config.gitUserName    ?: 'Jenkins CI'
    def gitUserEmail   = config.gitUserEmail   ?: 'jenkins@ci.local'

    // Older Jenkinsfiles did not pass "images": fall back to the image
    // names they define in their environment block.
    def images = config.images ?:
        [env.DOCKER_IMAGE_NAME, env.DOCKER_MIGRATION_IMAGE_NAME].findAll { it }
    if (!images) {
        error("update_k8s_manifests: pass images: ['<dockerhub-user>/<image>', ...]")
    }

    // GIT_BRANCH from the Git plugin looks like "origin/main"
    def branch = (config.branch ?: env.GIT_BRANCH ?: 'main').replaceFirst('^origin/', '')

    echo "Updating ${images.join(', ')} to tag ${imageTag} in ${manifestsPath}/ on branch ${branch}"

    withCredentials([usernamePassword(
        credentialsId: gitCredentials,
        usernameVariable: 'GIT_USERNAME',
        passwordVariable: 'GIT_PASSWORD'
    )]) {
        withEnv([
            "IMAGE_TAG=${imageTag}",
            "IMAGES=${images.join(' ')}",
            "MANIFESTS_PATH=${manifestsPath}",
            "TARGET_BRANCH=${branch}",
            "GIT_AUTHOR_NAME=${gitUserName}",
            "GIT_AUTHOR_EMAIL=${gitUserEmail}",
            "GIT_COMMITTER_NAME=${gitUserName}",
            "GIT_COMMITTER_EMAIL=${gitUserEmail}",
        ]) {
            // Single quotes: the token is expanded by the shell only.
            // It is handed to git through GIT_ASKPASS, so it is never
            // written to .git/config, the build log or the command line.
            sh '''
                set -eu

                ASKPASS_FILE="$(mktemp)"
                trap 'rm -f "$ASKPASS_FILE"' EXIT
                cat > "$ASKPASS_FILE" <<'ASKPASS'
#!/bin/sh
case "$1" in
  Username*) echo "$GIT_USERNAME" ;;
  *)         echo "$GIT_PASSWORD" ;;
esac
ASKPASS
                chmod 700 "$ASKPASS_FILE"
                export GIT_ASKPASS="$ASKPASS_FILE" GIT_TERMINAL_PROMPT=0

                # Start from the latest commit of the branch, in case someone
                # pushed while this build was running
                git fetch origin "$TARGET_BRANCH"
                git checkout -B "$TARGET_BRANCH" "origin/$TARGET_BRANCH"

                for IMAGE in $IMAGES; do
                    find "$MANIFESTS_PATH" -type f \\( -name '*.yaml' -o -name '*.yml' \\) \
                      -exec sed -i -E "s#(image:[[:space:]]*)${IMAGE}:[^[:space:]\\"']+#\\1${IMAGE}:${IMAGE_TAG}#g" {} +
                done

                if git diff --quiet -- "$MANIFESTS_PATH"; then
                    echo "Manifests already use tag $IMAGE_TAG - nothing to commit"
                    exit 0
                fi

                git diff -- "$MANIFESTS_PATH"
                git add "$MANIFESTS_PATH"
                git commit -m "ci: deploy image tag $IMAGE_TAG [ci skip]"
                git push origin "HEAD:$TARGET_BRANCH"
            '''
        }
    }
}
