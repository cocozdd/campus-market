# 部署与排障总结

## 项目整体架构
- `docker-compose.yml` 管理 backend、frontend、PostgreSQL、Redis、MinIO、Kafka，全部加入 `my_network`。
- Backend 通过环境变量连接依赖：`postgres:5432`、`redis:6379`、`kafka:9092`、`minio:9000`。
- GitHub Actions（`.github/workflows/ci-backend.yml`）流程：
  1. `test`：临时 Kafka + `./mvnw verify`。
  2. `build-and-push`：Docker Buildx 推送镜像到 ACR。
  3. `deploy`：SSH 至 `/srv/campus-market`，`git fetch/reset` 后用 `docker compose -f docker-compose.yml -f docker-compose.server.yml up -d backend`。健康检查对 `http://ECS_IP:8080/actuator/health` 轮询 20 次（200/401 视为成功）。
- `docker-compose.server.yml` 只覆盖 backend，使用环境变量 `BACKEND_IMAGE` 与 `pull_policy: always`，确保部署拉取 CI 推送的镜像。

## 关键问题与解决方案

| 问题 | 原因 | 解决 |
| --- | --- | --- |
| Workflow `env` 未识别 | `jobs.test.services` 不支持 `${{ env.* }}` | 在 service 内直接写 `image`、端口等配置 |
| `bitnami/kafka:3.7.0` 拉取失败 | 镜像下架或受限 | 改用 `apache/kafka:3.7.0` |
| 部署后端无法解析 Kafka | deploy job 使用 `docker run` + `campus-network`，与 compose `my_network` 不一致 | 部署流程改为 `docker compose up -d backend`，统一网络 |
| 后端连 `localhost:15432` 被拒绝 | 容器内未覆写 `SPRING_DATASOURCE_URL` | compose `environment` 写死 `jdbc:postgresql://postgres:5432/...`，生产也仅用 compose |
| Kafka 启动失败（权限/脏数据） | 卷属主非 UID 1000、或残留非法目录 | 停止并删除容器/数据卷（或 `chown -R 1000:1000`），再重建 |
| 健康检查 401 | `/actuator/health` 受 Spring Security 保护 | CI 中接受 401，或在代码中放行该端点 |
| 外部访问 401/500 | 401：未登录；500：依赖未就绪或业务异常 | 401 需按登录流程获取凭证；500 通过 `docker compose logs backend | grep -i error` 查堆栈修复 |
| Kafka `DisconnectException` | 短暂重连/资源不足 | 确认 Kafka 稳定、资源充足，可调高客户端超时与重试参数 |

## 运维建议
- ECS 上保持 `postgres/redis/minio/kafka/frontend` 常驻，后端由 CI 自动滚动。
- `docker compose up -d backend` 后，`curl http://ECS_IP:8080/actuator/health` 返回 401 仍视为成功；访问业务接口需先登录。
- Kafka/数据库异常时，优先检查容器状态、卷权限与日志，必要时重新初始化数据卷。
- 若前端需用 80/443 暴露，增加 Nginx/负载均衡；前端调用 API 时指向 `http://ECS_IP:8080` 并带上认证信息。
## Related
- [[docs/docker_compose_deploy_walkthrough|Docker Compose 运维手册]]
- [[docs/docker_k8s_plan|Docker & Kubernetes 学习速成与面试手册]]
- [[docs/interview_ci_cd_notes|面试准备清单（CI/CD 方案）]]
