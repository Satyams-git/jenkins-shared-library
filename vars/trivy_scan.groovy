/**
 * Scans for known vulnerabilities (CVEs) and leaked secrets with Trivy.
 *
 * Usage:
 *   // Scan a built image (recommended: this is what actually runs)
 *   trivy_scan(image: "myuser/qbshop-app:${env.BUILD_NUMBER}")
 *
 *   // Scan the source folder
 *   trivy_scan(path: '.')
 *
 * Options:
 *   severity             default 'HIGH,CRITICAL'
 *   ignoreUnfixed        default true  (hide CVEs that have no fix yet)
 *   failOnVulnerabilities
 *        true  -> the build FAILS when something is found
 *        false -> the build is marked UNSTABLE (yellow) and continues
 *        default: true for image scans, false for path scans
 *
 * The full report is archived with the build as trivy-<name>.txt.
 */
def call(Map config = [:]) {
    def image    = config.image
    def path     = config.path ?: (image ? null : '.')
    def severity = config.severity ?: 'HIGH,CRITICAL'
    def ignoreUnfixed = config.containsKey('ignoreUnfixed') ? config.ignoreUnfixed : true
    def failOnVulns = config.containsKey('failOnVulnerabilities') ?
        config.failOnVulnerabilities : (image != null)

    def target = image ?: path
    def mode   = image ? 'image' : 'fs'
    def report = "trivy-" + target.replaceAll('[^A-Za-z0-9._-]', '_') + ".txt"

    echo "Trivy ${mode} scan of ${target} (severity: ${severity})"

    def status
    withEnv([
        "TRIVY_MODE=${mode}",
        "TRIVY_TARGET=${target}",
        "TRIVY_SEVERITY=${severity}",
        "TRIVY_REPORT=${report}",
        "TRIVY_IGNORE_UNFIXED=${ignoreUnfixed}",
    ]) {
        status = sh(returnStatus: true, script: '''
            trivy "$TRIVY_MODE" \
              --scanners vuln,secret \
              --severity "$TRIVY_SEVERITY" \
              --ignore-unfixed="$TRIVY_IGNORE_UNFIXED" \
              --exit-code 1 \
              --format table \
              --output "$TRIVY_REPORT" \
              "$TRIVY_TARGET"
        ''')
    }

    archiveArtifacts artifacts: report, allowEmptyArchive: true

    if (status == 0) {
        echo "Trivy: no ${severity} findings in ${target}"
        return
    }

    sh "cat '${report}' || true"
    def message = "Trivy found ${severity} issues in ${target} - see ${report}"
    if (failOnVulns) {
        error(message)
    }
    unstable(message)
}
