pipeline {
    agent any

    parameters {
        string(name: 'SERVICE', defaultValue: 'changed', description: 'changed(지난 배포 DEPLOYED_COMMIT 뒤로 바뀐 것만) | all | 쉼표 목록 (예: user-service,console). 대상 이름은 deploy/README.md')
    }

    options {
        disableConcurrentBuilds()
        timeout(time: 60, unit: 'MINUTES')
    }

    stages {
        stage('Deploy') {
            steps {
                withCredentials([file(credentialsId: 'trading-server-env', variable: 'ENV_FILE')]) {
                    sh 'bash deploy/deploy.sh --env-file "$ENV_FILE" "$SERVICE"'
                }
            }
        }
    }
}
