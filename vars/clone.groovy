/**
 * Clones a Git repository into the workspace.
 *
 * Usage:
 *   clone('https://github.com/<user>/<repo>.git', 'main')
 *
 * Note: when the Jenkinsfile itself comes from Git ("Pipeline script from
 * SCM"), prefer the built-in `checkout scm`. It checks out exactly the
 * commit and branch that triggered the build, with nothing hard-coded.
 */
def call(String url, String branch = 'main') {
    git url: url, branch: branch
}
