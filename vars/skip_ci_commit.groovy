/**
 * Returns true when the latest commit was made by Jenkins itself
 * (the image-tag commit from update_k8s_manifests) or contains [ci skip].
 *
 * Why: update_k8s_manifests pushes a commit, the GitHub webhook starts a
 * new build, that build pushes another commit, and so on forever.
 * Jenkins does not understand "[ci skip]" on its own, so the pipeline
 * checks for it and stops early.
 *
 * Usage (first stage of the Jenkinsfile):
 *   if (skip_ci_commit()) { ... mark the build NOT_BUILT and skip the rest ... }
 *
 *   skip_ci_commit(authorEmail: 'jenkins@ci.local')   // default shown
 */
def call(Map config = [:]) {
    def authorEmail = config.authorEmail ?: 'jenkins@ci.local'

    def lastAuthor  = sh(returnStdout: true, script: 'git log -1 --pretty=%ae').trim()
    def lastMessage = sh(returnStdout: true, script: 'git log -1 --pretty=%B').trim()

    if (lastAuthor == authorEmail || lastMessage.contains('[ci skip]')) {
        echo "Latest commit was made by CI (${lastAuthor}): \"${lastMessage}\" - skipping this build"
        return true
    }
    return false
}
