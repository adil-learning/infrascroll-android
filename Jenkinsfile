pipeline {
    agent any

    environment {
        ANDROID_HOME = 'C:/Users/admin/AppData/Local/Android/Sdk'
        ANDROID_SDK_ROOT = 'C:/Users/admin/AppData/Local/Android/Sdk'
    }

    stages {
        stage('Checkout Code') {
            steps {
                checkout scm
            }
        }

        stage('Verify Android SDK') {
            steps {
                bat '''
                    java -version
                    dir "%ANDROID_HOME%\\platform-tools"
                '''
            }
        }

        stage('Run Unit Tests') {
            steps {
                bat 'gradlew.bat testDebugUnitTest --no-daemon --stacktrace'
            }
            post {
                always {
                    junit allowEmptyResults: true, testResults: 'app/build/test-results/testDebugUnitTest/*.xml'
                }
            }
        }

        stage('Build Debug APK') {
            steps {
                bat 'gradlew.bat assembleDebug --no-daemon --stacktrace'
            }
        }

        stage('Archive APK') {
            steps {
                archiveArtifacts artifacts: 'app/build/outputs/apk/debug/*.apk', fingerprint: true
            }
        }
    }

    post {
        success {
            echo "Debug APK built and archived successfully."
        }
        failure {
            echo "Build failed. Inspect Console Output for SDK or Gradle errors."
        }
    }
}
