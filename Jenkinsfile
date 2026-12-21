pipeline {
    agent any

    environment {        
        SPRING_PROFILES_ACTIVE="prod"

        API_HOST_PORT=8150
        API_CONTAINER_PORT=8150
        
        CLIENT_HOST_PORT=8151
        CLIENT_CONTAINER_PORT=80

        POSTGRESQL_CRED = credentials('postgres-id')
        DATABASE_URL="jdbc:postgresql://postgresql:5432/od46s_test_labs"
        DATABASE_USERNAME="${POSTGRESQL_CRED_USR}"
        DATABASE_PASSWORD="${POSTGRESQL_CRED_PSW}"
        
        EMAIL_CRED = credentials('UTFPRAPPSEmailAndPassword')
        MAIL_USERNAME="${EMAIL_CRED_USR}"
        MAIL_PASSWORD="${EMAIL_CRED_PSW}"
        MAIL_HOST="smtp.utfpr.edu.br"
        MAIL_PORT=587

        // Imagens no RustFS compartilhado (server-config/minio/docker-compose-rustfs.yml), pela rede docker "web".
        // Credencial = access key/secret key do usuário RustFS com acesso só a este bucket.
        RUSTFS_CRED = credentials('od46s-test-labs-rustfs-id')
        RUSTFS_URL="http://rustfs:9000"
        RUSTFS_BUCKET="od46s-test-labs"
        RUSTFS_ACCESS_KEY="${RUSTFS_CRED_USR}"
        RUSTFS_SECRET_KEY="${RUSTFS_CRED_PSW}"

        API_HOST_URL="od46s-test-labs-api.app.pb.utfpr.edu.br"
        API_URL="https://od46s-test-labs-api.app.pb.utfpr.edu.br/api"
        CLIENT_HOST_URL="od46s-test-labs.app.pb.utfpr.edu.br"
        CLIENT_URL="https://od46s-test-labs.app.pb.utfpr.edu.br"
        BASE_URL="https://od46s-test-labs.app.pb.utfpr.edu.br"
    }

    stages {   
        stage('Build via Docker Compose') {
            steps {
                sh 'docker compose --profile app up -d --build'
            }
        }
    }
}
