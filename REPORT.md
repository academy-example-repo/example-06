# Kubernetes 컨테이너 오케스트레이션 실습 보고서

## 1. Docker Compose 멀티 서비스 구성

### 구현 내용

- `docker-compose.yml`에 PostgreSQL, Spring Boot 애플리케이션, Nginx 3개 서비스를 정의했습니다.
- 세 서비스는 `exam-network`라는 동일한 bridge 네트워크에 연결했습니다.
- Spring Boot 애플리케이션은 `SPRING_DATASOURCE_URL=jdbc:postgresql://postgres:5432/examdb`를 사용해 Compose 서비스명 `postgres`로 DB에 접속합니다.
- PostgreSQL에는 `pg_isready` 기반 healthcheck를 설정했고, Spring Boot 서비스는 PostgreSQL이 healthy 상태가 된 뒤 시작되도록 `depends_on.condition: service_healthy`를 사용했습니다.
- Nginx는 `nginx/default.conf`에서 `http://app:8080`으로 프록시하여 Spring Boot 서버와 연동됩니다.

### 실행 명령

```powershell
docker compose up -d --build
docker ps
curl http://localhost/
```

### docker ps 제출 예시

아래 명령 결과를 스크린샷 또는 텍스트로 제출합니다.

```powershell
docker ps --filter "name=exam-"
```

세 컨테이너 `exam-postgres`, `exam-spring-app`, `exam-nginx`가 모두 `Up` 상태이면 정상입니다.

### 실행 결과

```text
NAMES             IMAGE                STATUS                    PORTS
exam-nginx        nginx:1.27-alpine    Up 30 seconds             0.0.0.0:80->80/tcp, [::]:80->80/tcp
exam-spring-app   k8s_example-app      Up 30 seconds             0.0.0.0:8080->8080/tcp, [::]:8080->8080/tcp
exam-postgres     postgres:16-alpine   Up 40 seconds (healthy)   0.0.0.0:5432->5432/tcp, [::]:5432->5432/tcp
```

Nginx를 통해 Spring Boot 애플리케이션에 접속한 결과 PostgreSQL 쿼리도 정상 수행되었습니다.

```text
Spring Boot connected to PostgreSQL. queryResult=1
```

## 2. Kubernetes Deployment & Rolling Update

### 구현 내용

- `k8s/nginx-deployment.yaml`에 `nginx:1.27-alpine` 이미지를 사용하는 Deployment를 작성했습니다.
- `replicas: 3`으로 Pod 3개가 유지되도록 설정했습니다.
- Rolling Update 전략은 `maxSurge: 1`, `maxUnavailable: 0`으로 명시했습니다.
- `maxSurge: 1`은 업데이트 중 원하는 replica 수보다 최대 1개 Pod를 추가로 만들 수 있음을 의미합니다.
- `maxUnavailable: 0`은 업데이트 중 사용 불가 상태의 Pod를 허용하지 않아 가용성을 유지하는 설정입니다.

### 실행 명령

```powershell
kubectl apply -f k8s/nginx-deployment.yaml
kubectl rollout status deployment/nginx-rolling-update
kubectl get deployment nginx-rolling-update
kubectl get pods -l app=nginx-rolling-update
```

### 제출 자료

- GitHub 레포지토리 링크
- `docker ps --filter "name=exam-"` 결과 스크린샷
- `kubectl rollout status deployment/nginx-rolling-update` 결과 스크린샷
- 필요 시 `kubectl get pods -l app=nginx-rolling-update` 결과 스크린샷

### 실행 결과

```text
deployment.apps/nginx-rolling-update created
deployment "nginx-rolling-update" successfully rolled out
```

```text
NAME                   READY   UP-TO-DATE   AVAILABLE   AGE
nginx-rolling-update   3/3     3            3           25s
```

```text
NAME                                   READY   STATUS    RESTARTS   AGE
nginx-rolling-update-f5f4548d8-92xds   1/1     Running   0          25s
nginx-rolling-update-f5f4548d8-qwg5q   1/1     Running   0          25s
nginx-rolling-update-f5f4548d8-t4lcl   1/1     Running   0          25s
```
