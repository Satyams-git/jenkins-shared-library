/**
 * Deletes everything in the job's workspace, so every build starts clean.
 *
 * Usage:
 *   clean_ws()
 *
 * Needs the "Workspace Cleanup" plugin.
 */
def call() {
    echo "Cleaning up workspace..."
    cleanWs()
}
