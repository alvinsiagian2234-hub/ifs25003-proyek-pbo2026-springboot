pipeline {
    agent any

    environment {
        MAVEN_OPTS = "-Dmaven.repo.local=${env.MAVEN_LOCAL_REPO ?: "${env.WORKSPACE}/.m2/repository"}"
        OPENAI_ENABLED = "false"
    }

    stages {
        stage('1. Checkout') {
            steps {
                checkout scm
            }
        }

        stage('2. Build & Test') {
            steps {
                sh 'chmod +x mvnw && ./mvnw -B clean verify'
            }
            post {
                always {
                    junit allowEmptyResults: true, testResults: 'target/surefire-reports/*.xml'
                    archiveArtifacts artifacts: 'target/site/jacoco/**', allowEmptyArchive: true
                }
            }
        }

        stage('3. Trivy') {
            steps {
                sh 'trivy fs --exit-code 1 --severity HIGH,CRITICAL --ignore-unfixed .'
            }
        }

        stage('4. SonarQube Analysis') {
            steps {
                withSonarQubeEnv('SonarQube') {
                    sh '''
                        ./mvnw -B org.sonarsource.scanner.maven:sonar-maven-plugin:sonar \
                          -Dsonar.projectKey=ifs25003-proyek-pbo2026-springboot-defectwise \
                          -Dsonar.projectName=DefectWise
                    '''
                }
            }
        }

        stage('5. Quality Gate') {
            steps {
                timeout(time: 10, unit: 'MINUTES') {
                    waitForQualityGate abortPipeline: true
                }
            }
        }

        stage('6. Package') {
            steps {
                sh '''
                    ./mvnw -B package -Pproduction -DskipTests
                    mkdir -p dist
                    cp target/app.jar dist/app.jar
                    cd dist && zip -r latest-app.zip app.jar
                '''
            }
        }

        stage('7. Publish') {
            steps {
                archiveArtifacts artifacts: 'dist/app.jar,dist/latest-app.zip', fingerprint: true
            }
        }

        stage('8. Deploy') {
            steps {
                withCredentials([string(credentialsId: 'DELCOM_DEPLOY_TOKEN', variable: 'DEPLOY_TOKEN')]) {
                    sh '''
                        set -e
                        ARTIFACT_URL="${BUILD_URL}artifact/dist/latest-app.zip"
                        curl -fsS -X POST "${URL_REDEPLOY}" \
                          -H "Authorization: Bearer ${DEPLOY_TOKEN}" \
                          -H "Content-Type: application/json" \
                          -d "{\\"websiteId\\":\\"${WEBSITE_ID}\\",\\"artifactUrl\\":\\"${ARTIFACT_URL}\\"}"

                        for i in $(seq 1 30); do
                            STATUS=$(curl -fsS -H "Authorization: Bearer ${DEPLOY_TOKEN}" "${URL_PROGRESS}")
                            echo "Deploy progress (${i}/30): ${STATUS}"
                            echo "${STATUS}" | grep -qiE "success|completed|done" && exit 0
                            echo "${STATUS}" | grep -qiE "failed|error" && exit 1
                            sleep 10
                        done
                        echo "Deployment timed out"
                        exit 1
                    '''
                }
            }
        }
    }
}
