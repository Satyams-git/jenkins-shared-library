/**
 * Builds a Docker image.
 *
 * Usage:
 *   docker_build(
 *     imageName:  'myuser/qbshop-app',   // required
 *     imageTag:   env.BUILD_NUMBER,      // default: 'latest'
 *     dockerfile: 'Dockerfile',          // default: 'Dockerfile'
 *     context:    '.'                    // default: '.'
 *   )
 */
def call(Map config = [:]) {
    def imageName  = config.imageName  ?: error("docker_build: imageName is required")
    def imageTag   = config.imageTag   ?: 'latest'
    def dockerfile = config.dockerfile ?: 'Dockerfile'
    def context    = config.context    ?: '.'

    echo "Building Docker image ${imageName}:${imageTag} from ${dockerfile}"

    withEnv([
        "IMAGE=${imageName}:${imageTag}",
        "DOCKERFILE=${dockerfile}",
        "BUILD_CONTEXT=${context}",
    ]) {
        sh 'docker build --pull -t "$IMAGE" -f "$DOCKERFILE" "$BUILD_CONTEXT"'
    }
}
