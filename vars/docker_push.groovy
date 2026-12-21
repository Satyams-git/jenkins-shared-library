/**
 * Pushes a Docker image to Docker Hub.
 *
 * Usage:
 *   docker_push(
 *     imageName:   'myuser/qbshop-app',       // required
 *     imageTag:    env.BUILD_NUMBER,          // default: 'latest'
 *     credentials: 'docker-hub-credentials',  // Jenkins credential ID (username + access token)
 *     pushLatest:  false                      // also push the ":latest" tag
 *   )
 *
 * GitOps deployments always use the numbered tag, so ":latest" is not
 * pushed unless you ask for it.
 */
def call(Map config = [:]) {
    def imageName   = config.imageName   ?: error("docker_push: imageName is required")
    def imageTag    = config.imageTag    ?: 'latest'
    def credentials = config.credentials ?: 'docker-hub-credentials'
    def pushLatest  = config.pushLatest  ?: false

    echo "Pushing Docker image ${imageName}:${imageTag}"

    withCredentials([usernamePassword(
        credentialsId: credentials,
        usernameVariable: 'DOCKER_USERNAME',
        passwordVariable: 'DOCKER_PASSWORD'
    )]) {
        withEnv([
            "IMAGE_NAME=${imageName}",
            "IMAGE_TAG=${imageTag}",
            "PUSH_LATEST=${pushLatest}",
        ]) {
            // Single quotes: the shell (not Groovy) expands the variables,
            // so the password never appears in the build log or in "ps".
            // logout at the end removes the saved login from the agent.
            sh '''
                echo "$DOCKER_PASSWORD" | docker login -u "$DOCKER_USERNAME" --password-stdin
                trap 'docker logout' EXIT
                docker push "$IMAGE_NAME:$IMAGE_TAG"
                if [ "$PUSH_LATEST" = "true" ]; then
                    docker tag "$IMAGE_NAME:$IMAGE_TAG" "$IMAGE_NAME:latest"
                    docker push "$IMAGE_NAME:latest"
                fi
            '''
        }
    }
}
