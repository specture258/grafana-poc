from fastapi import FastAPI
from prometheus_fastapi_instrumentator import Instrumentator
from prometheus_client import Counter
import uvicorn

app = FastAPI(title="FastAPI POC")

# 커스텀 메트릭 예시
hello_counter = Counter(
    "api_hello_requests_total",
    "Total number of /hello requests",
    ["method"]
)

# Prometheus 자동 계측 활성화
Instrumentator().instrument(app).expose(app)


@app.get("/hello")
def hello():
    hello_counter.labels(method="GET").inc()
    return {"message": "Hello from FastAPI! (check /metrics)"}


@app.get("/health-check")
def health_check():
    return {"status": "ok"}


if __name__ == "__main__":
    uvicorn.run("main:app", host="0.0.0.0", port=8000, reload=False)
