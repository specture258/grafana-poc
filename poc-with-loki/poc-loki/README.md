# Prometheus + Grafana POC on Ubuntu EC2

## 디렉터리 구조

```
poc/
├── docker-compose.yml
├── prometheus/
│   └── prometheus.yml
├── grafana/
│   └── provisioning/
│       ├── datasources/
│       │   └── prometheus.yml
│       └── dashboards/
│           └── dashboards.yml
├── spring-boot-sample/
│   ├── Dockerfile
│   ├── build.gradle
│   ├── settings.gradle
│   └── src/main/
│       ├── java/com/example/demo/DemoApplication.java
│       └── resources/application.yml
└── fastapi-sample/
    ├── Dockerfile
    ├── requirements.txt
    └── main.py
```

---

## 1단계: Ubuntu EC2에 Docker 설치

```bash
sudo apt-get update
sudo apt-get install -y ca-certificates curl gnupg

sudo install -m 0755 -d /etc/apt/keyrings
curl -fsSL https://download.docker.com/linux/ubuntu/gpg | sudo gpg --dearmor -o /etc/apt/keyrings/docker.gpg
sudo chmod a+r /etc/apt/keyrings/docker.gpg

echo "deb [arch=$(dpkg --print-architecture) signed-by=/etc/apt/keyrings/docker.gpg] \
  https://download.docker.com/linux/ubuntu $(. /etc/os-release && echo "$VERSION_CODENAME") stable" | \
  sudo tee /etc/apt/sources.list.d/docker.list > /dev/null

sudo apt-get update
sudo apt-get install -y docker-ce docker-ce-cli containerd.io docker-buildx-plugin docker-compose-plugin

# sudo 없이 docker 사용
sudo usermod -aG docker $USER
newgrp docker
```

---

## 2단계: 파일 업로드

로컬에서 EC2로 파일 전송:
```bash
scp -r poc/ ubuntu@<EC2_PUBLIC_IP>:~/poc
```

또는 EC2에서 직접 clone:
```bash
git clone <your-repo-url> poc
```

---

## 3단계: EC2 보안 그룹 설정

AWS 콘솔 → EC2 → Security Groups → 인바운드 규칙 추가:

| 포트 | 용도 |
|------|------|
| 3000 | Grafana 대시보드 |
| 9090 | Prometheus (내부 확인용, 선택) |
| 8080 | Spring Boot (테스트용, 선택) |
| 8000 | FastAPI (테스트용, 선택) |

---

## 4단계: 실행

```bash
cd ~/poc

# 빌드 + 백그라운드 실행
docker compose up -d --build

# 로그 확인
docker compose logs -f

# 각 컨테이너 상태 확인
docker compose ps
```

---

## 5단계: 접속 확인

| 서비스 | URL |
|--------|-----|
| Grafana | http://<EC2_IP>:3000  (admin / admin123) |
| Prometheus | http://<EC2_IP>:9090 |
| Spring Boot 헬스 | http://<EC2_IP>:8080/hello |
| Spring Boot 메트릭 | http://<EC2_IP>:8080/actuator/prometheus |
| FastAPI 헬스 | http://<EC2_IP>:8000/hello |
| FastAPI 메트릭 | http://<EC2_IP>:8000/metrics |
| Node Exporter | http://<EC2_IP>:9100/metrics |

---

## 6단계: Grafana 대시보드 추가

### 방법 A – 커뮤니티 대시보드 import (권장)

Grafana → Dashboards → Import → 아래 ID 입력:

| 대시보드 | ID |
|----------|-----|
| Spring Boot 통계 | `12900` |
| FastAPI 통계 | `17819` |
| Node Exporter (서버 전체) | `1860` |

### 방법 B – Prometheus에서 직접 쿼리

Grafana → Explore → Prometheus 선택 후 예시 쿼리:

```promql
# HTTP 요청 수 (Spring Boot)
http_server_requests_seconds_count{job="spring-boot-app"}

# FastAPI 요청 수
http_requests_total{job="fastapi-app"}

# CPU 사용률
100 - (avg by(instance)(rate(node_cpu_seconds_total{mode="idle"}[5m])) * 100)

# 메모리 사용량
(node_memory_MemTotal_bytes - node_memory_MemAvailable_bytes) / node_memory_MemTotal_bytes * 100
```

---

---

## Loki 로그 조회 (Grafana Explore)

Grafana → Explore → 데이터소스를 **Loki** 로 선택 후 LogQL 쿼리 예시:

```logql
# Spring Boot 전체 로그
{service="spring-boot-app"}

# ERROR 레벨만 필터
{service="spring-boot-app"} |= "ERROR"

# FastAPI 로그
{service="fastapi-app"}

# 모든 컨테이너 로그 (레벨별)
{container=~".+"} | logfmt | level="ERROR"

# 특정 키워드 포함 로그
{service="spring-boot-app"} |~ "Exception"
```

> Prometheus 메트릭과 Loki 로그를 **같은 Grafana 화면**에서 함께 볼 수 있습니다.
> 대시보드 패널에서 메트릭 그래프 옆에 로그 패널을 나란히 배치하면 장애 원인 분석이 편해집니다.

---

## 종료

```bash
docker compose down          # 컨테이너 종료 (데이터 유지)
docker compose down -v       # 컨테이너 + 볼륨 전체 삭제
```

---

## 트러블슈팅

```bash
# Prometheus 타겟 상태 확인
# http://<EC2_IP>:9090/targets  →  모두 "UP" 인지 확인

# 특정 컨테이너 로그
docker compose logs spring-boot-app
docker compose logs fastapi-app
docker compose logs prometheus

# 컨테이너 재시작
docker compose restart spring-boot-app
```
