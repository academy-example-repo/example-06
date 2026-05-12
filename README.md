# Kubernetes 컨테이너 오케스트레이션 실습

Docker Compose 기반 멀티 컨테이너 서비스 구성과 Kubernetes Deployment Rolling Update 전략을 실습하기 위한 예제입니다.

## 구성 개요

이 저장소는 두 가지 과제 요구사항을 포함합니다.

- Docker Compose로 PostgreSQL, Spring Boot, Nginx 3개 서비스를 같은 네트워크에 배치
- Kubernetes에서 `nginx` 이미지를 사용하는 Deployment를 `replicas: 3`, `maxSurge: 1`, `maxUnavailable: 0` Rolling Update 전략으로 배포

## 디렉터리 구조

```text
.
├── app/
│   ├── Dockerfile
│   ├── pom.xml
│   └── src/main/
│       ├── java/com/example/k8s/K8sExampleApplication.java
│       └── resources/application.yml
├── k8s/
│   └── nginx-deployment.yaml
├── nginx/
│   └── default.conf
├── docker-compose.yml
├── REPORT.md
└── README.md
```

## 아키텍처

### Docker Compose

```text
Client
  |
  | http://localhost:80
  v
Nginx (exam-nginx)
  |
  | proxy_pass http://app:8080
  v
Spring Boot (exam-spring-app)
  |
  | jdbc:postgresql://postgres:5432/examdb
  v
PostgreSQL (exam-postgres)
```

세 서비스는 `exam-network` bridge 네트워크에 연결됩니다. Compose 내부 DNS를 사용하므로 Spring Boot는 PostgreSQL 컨테이너 IP가 아니라 서비스명 `postgres`로 데이터베이스에 접근합니다.

Spring Boot 애플리케이션은 루트 경로(`/`) 요청 시 `select 1` 쿼리를 실행합니다. 응답에 `queryResult=1`이 포함되면 Spring Boot와 PostgreSQL 연결이 정상입니다.

### Kubernetes

`k8s/nginx-deployment.yaml`은 다음 설정을 사용합니다.

- 이미지: `nginx:1.27-alpine`
- Replica 수: `3`
- 배포 전략: `RollingUpdate`
- `maxSurge: 1`: 업데이트 중 기준 replica 수보다 Pod를 최대 1개 더 생성 가능
- `maxUnavailable: 0`: 업데이트 중 사용 불가 Pod를 허용하지 않아 가용성 유지

## 사전 준비

- Docker Desktop 또는 Docker Engine
- Docker Compose v2
- Kubernetes 클러스터
- `kubectl`

## Docker Compose 실행 방법

### 1. 서비스 빌드 및 실행

```powershell
docker compose up -d --build
```

실행되는 컨테이너는 다음과 같습니다.

- `exam-postgres`: PostgreSQL 데이터베이스
- `exam-spring-app`: Spring Boot 애플리케이션
- `exam-nginx`: Spring Boot로 프록시하는 Nginx 웹서버

### 2. 컨테이너 상태 확인

```powershell
docker ps --filter "name=exam-"
```

정상 실행 시 세 컨테이너가 모두 `Up` 상태여야 합니다. PostgreSQL은 healthcheck가 적용되어 `healthy` 상태가 표시됩니다.

### 3. 애플리케이션 연결 확인

```powershell
curl http://localhost/
```

정상 응답 예시는 다음과 같습니다.

```text
Spring Boot connected to PostgreSQL. queryResult=1
```

## Kubernetes 실행 방법

### 1. Deployment 적용

```powershell
kubectl apply -f k8s/nginx-deployment.yaml
```

### 2. Rollout 상태 확인

```powershell
kubectl rollout status deployment/nginx-rolling-update
```

정상 완료 시 다음과 같은 메시지가 출력됩니다.

```text
deployment "nginx-rolling-update" successfully rolled out
```

### 3. Deployment 및 Pod 확인

```powershell
kubectl get deployment nginx-rolling-update
kubectl get pods -l app=nginx-rolling-update
```

정상 상태에서는 Deployment가 `READY 3/3`으로 표시되고, Pod 3개가 `Running` 상태여야 합니다.

## 검증 결과 예시

### Docker Compose

```text
NAMES             IMAGE                STATUS                    PORTS
exam-nginx        nginx:1.27-alpine    Up 30 seconds             0.0.0.0:80->80/tcp, [::]:80->80/tcp
exam-spring-app   k8s_example-app      Up 30 seconds             0.0.0.0:8080->8080/tcp, [::]:8080->8080/tcp
exam-postgres     postgres:16-alpine   Up 40 seconds (healthy)   0.0.0.0:5432->5432/tcp, [::]:5432->5432/tcp
```

```text
Spring Boot connected to PostgreSQL. queryResult=1
```

### Kubernetes

```text
deployment.apps/nginx-rolling-update created
deployment "nginx-rolling-update" successfully rolled out
```

```text
NAME                   READY   UP-TO-DATE   AVAILABLE
nginx-rolling-update   3/3     3            3
```

## 정리 방법

Docker Compose 리소스를 정리하려면 다음 명령을 실행합니다.

```powershell
docker compose down
```

데이터 볼륨까지 함께 삭제하려면 다음 명령을 사용합니다.

```powershell
docker compose down -v
```

Kubernetes Deployment를 삭제하려면 다음 명령을 실행합니다.

```powershell
kubectl delete -f k8s/nginx-deployment.yaml
```

## 제출 자료

- GitHub 저장소 링크
- `docker ps --filter "name=exam-"` 실행 결과 스크린샷
- `kubectl rollout status deployment/nginx-rolling-update` 실행 결과 스크린샷
- 구현 설명과 실행 결과가 포함된 `REPORT.md`
