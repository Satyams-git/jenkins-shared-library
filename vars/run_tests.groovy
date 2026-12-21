/**
 * Runs the project's unit tests inside a Node.js container, so the Jenkins
 * server does not need Node.js installed.
 *
 * Usage:
 *   run_tests()                                    // npm ci && npm test in node:22-alpine
 *   run_tests(image: 'node:22-alpine', command: 'npm ci && npm test -- --ci')
 *
 * If package.json has no "test" script, the build is marked UNSTABLE
 * (yellow) instead of pretending that tests passed.
 */
def call(Map config = [:]) {
    def image   = config.image   ?: 'node:22-alpine'
    def command = config.command ?: 'npm ci --no-audit --no-fund && npm test'

    def hasTestScript = fileExists('package.json') &&
        readFile('package.json').contains('"test"')

    if (!hasTestScript) {
        unstable("run_tests: no \"test\" script in package.json - no tests were run")
        return
    }

    echo "Running unit tests in ${image}"

    withEnv(["TEST_IMAGE=${image}", "TEST_COMMAND=${command}"]) {
        // --user: files created in the workspace (node_modules) belong to the
        // jenkins user, so the next clean_ws() can delete them.
        sh '''
            docker run --rm \
              --user "$(id -u):$(id -g)" \
              -e HOME=/tmp \
              -e CI=true \
              -v "$WORKSPACE":/app \
              -w /app \
              "$TEST_IMAGE" sh -c "$TEST_COMMAND"
        '''
    }
}
