pipeline {
    agent any

    parameters {
        choice(name: 'SERVICE', choices: ['all', 'config-server', 'discovery-server', 'api-gateway', 'user-service', 'account-service', 'order-service', 'engine-service', 'stock-service', 'bot-service', 'console'], description: '배포할 서비스')
    }

    options {
        disableConcurrentBuilds()
        timeout(time: 30, unit: 'MINUTES')
    }

    stages {
        stage('Kafka Topics') {
            steps {
                sh 'bash infra/kafka/create-topics.sh'
            }
        }

        stage('Deploy') {
            steps {
                withCredentials([file(credentialsId: 'trading-server-env', variable: 'ENV_FILE')]) {
                    sh '''
                        set -e
                        TARGET=""
                        [ "$SERVICE" = "all" ] || TARGET="$SERVICE"
                        docker compose -f deploy/docker-compose.yml --env-file "$ENV_FILE" build $TARGET
                        docker compose -f deploy/docker-compose.yml --env-file "$ENV_FILE" up -d $TARGET
                    '''
                }
            }
        }
    }
}
