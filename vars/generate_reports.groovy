/**
 * Writes a short build summary to reports/build-report.txt and archives it
 * with the build. Call it from the Jenkinsfile's post { always { } } block.
 *
 * Usage:
 *   generate_reports(
 *     projectName: 'QBShop',
 *     imageName:   'myuser/qbshop-app',
 *     imageTag:    env.BUILD_NUMBER
 *   )
 */
def call(Map config = [:]) {
    def lines = [
        "===== ${config.projectName ?: 'Project'} Build Report =====",
        "Generated:    ${new Date()}",
        "Build number: ${env.BUILD_NUMBER}",
        "Build URL:    ${env.BUILD_URL}",
        "Commit:       ${env.GIT_COMMIT ?: 'unknown'}",
        "Image:        ${config.imageName ?: '-'}:${config.imageTag ?: '-'}",
        "Result:       ${currentBuild.currentResult}",
    ]

    writeFile file: 'reports/build-report.txt', text: lines.join('\n') + '\n'
    archiveArtifacts artifacts: 'reports/*', allowEmptyArchive: true
}
