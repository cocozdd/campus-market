# 遇到的问题与解决方案

## 目录

1. [GitHub Actions 环境变量问题](https://www.doubao.com/chat/29168688240577282#1-github-actions-环境变量问题)
2. [Kafka 镜像拉取失败](https://www.doubao.com/chat/29168688240577282#2-kafka-镜像拉取失败)
3. [部署网络配置错误](https://www.doubao.com/chat/29168688240577282#3-部署网络配置错误)
4. [数据库连接问题](https://www.doubao.com/chat/29168688240577282#4-数据库连接问题)
5. Kafka 启动失败问题
   - [权限问题](https://www.doubao.com/chat/29168688240577282#权限问题)
   - [残留目录问题](https://www.doubao.com/chat/29168688240577282#残留目录问题)
6. [健康检查问题](https://www.doubao.com/chat/29168688240577282#6-健康检查问题)
7. 外部访问问题
   - [401 错误](https://www.doubao.com/chat/29168688240577282#401-错误)
   - [500 错误](https://www.doubao.com/chat/29168688240577282#500-错误)
8. [Kafka 连接断开问题](https://www.doubao.com/chat/29168688240577282#8-kafka-连接断开问题)

------

## 1. GitHub Actions 环境变量问题

- 问题：Workflow env 不支持 ${{env.KAFKA_IMAGE}}，报 "Unrecognized named-value"
- 解决：在 service 内直接写 image 和端口

------

## 2. Kafka 镜像拉取失败

- 问题：bitnami/kafka:3.7.0 在 Docker Hub 下架，CI 多次 Docker pull failed
- 解决：切换到 apache/kafka:3.7.0，更新 jobs.test.services.kafka 及 compose 文件

------

## 3. 部署网络配置错误

- 问题：deploy job 通过 docker run --network campus-network 启动，但 Kafka 等在 compose 的 my_network 内，导致 kafka DNS 解析失败
- 解决：改为 SSH 后用 docker compose 统一启动，后端自动进入同一网络

------

## 4. 数据库连接问题

- 问题：容器运行时未注入 SPRING_DATASOURCE_URL，回退到 [localhost:15432](https://localhost:15432/)，连接不到宿主数据库
- 解决：通过 compose environment 固定为 jdbc:postgresql://postgres:5432/...，要求生产环境仅用 compose

------

## 5. Kafka 启动失败问题

### 权限问题

- 问题：卷 kafka-data 属主不为 UID 1000，Kafka 无法写 meta.properties
- 解决：停止容器 → docker compose rm kafka → docker volume rm 或 chown -R 1000:1000 后重启

### 残留目录问题

- 问题：出现 Found directory ... 'config' is not in the form of topic-partition
- 解决：删除卷重新初始化

------

## 6. 健康检查问题

- 问题：/actuator/health 受 Spring Security 保护，直接 curl 返回 401
- 解决：Workflow 脚本接受 200/401；容器自检可在 compose healthcheck 中写判断逻辑

------

## 7. 外部访问问题

### 401 错误

- 问题：未登录
- 解决：需按业务流程获取 token/cookie

### 500 错误

- 问题：服务内部异常
- 解决：查看 docker compose logs backend | grep -i ERROR，定位真实堆栈

------

## 8. Kafka 连接断开问题

- 问题：日志中出现 DisconnectException
- 解决：确认 kafka-topics.sh --bootstrap-server kafka:9092 --list 正常后，调高客户端 session.timeout.ms/heartbeat.interval.ms，观察 docker stats

# 部署与排障总结

## 项目整体架构
- `docker-compose.yml` 管理 backend、frontend、PostgreSQL、Redis、MinIO、Kafka，全部加入 `my_network`。
- Backend 通过环境变量连接依赖：`postgres:5432`、`redis:6379`、`kafka:9092`、`minio:9000`。
- GitHub Actions (`.github/workflows/ci-backend.yml`) 流程：
  1. **test**：临时 Kafka + `./mvnw verify`。
  2. **build-and-push**：Docker Buildx 推送镜像到 ACR。
  3. **deploy**：SSH 至 `/srv/campus-market`，`git fetch/reset` 后用 `docker compose -f docker-compose.yml -f docker-compose.server.yml up -d backend`。健康检查对 `http://ECS_IP:8080/actuator/health` 轮询 20 次，200/401 均视为成功。
- `docker-compose.server.yml` 只覆盖 backend，使用环境变量 `BACKEND_IMAGE` 和 `pull_policy: always` 以确保部署拉到最新镜像。

## 关键问题与解决方案

| 问题                              | 原因                                                         | 解决                                                         |
| --------------------------------- | ------------------------------------------------------------ | ------------------------------------------------------------ |
| Workflow `env` 未识别             | `jobs.test.services` 不支持 `${{ env.* }}`                   | 在 service 内直接写 `image`、端口等配置                      |
| `bitnami/kafka:3.7.0` 拉取失败    | 镜像下架或受限                                               | 改用 `apache/kafka:3.7.0`                                    |
| 部署后端无法解析 Kafka            | deploy job 使用 `docker run` + `campus-network`，与 compose `my_network` 不一致 | 部署流程改为 `docker compose up -d backend`，统一网络与配置  |
| 后端连接 `localhost:15432` 被拒绝 | 容器内未覆写 `SPRING_DATASOURCE_URL`                         | compose `environment` 写死 `jdbc:postgresql://postgres:5432/...`，生产环境也只用 compose |
| Kafka 启动失败（权限/脏数据）     | 卷属主非 UID 1000、或残留非法目录                            | `docker compose rm kafka` + `docker volume rm campus-market_kafka-data`（或 `chown -R 1000:1000`），再重新启动 |
| 健康检查 401                      | `/actuator/health` 受 Spring Security 保护                   | 在 CI 中接受 401，或在后端配置放行该端点                     |
| 外部访问 401/500                  | 401：未登录；500：依赖未就绪/业务异常                        | 401 需按登录流程获取令牌；500 使用 `docker compose logs backend | grep -i error` 找堆栈并针对性修复 |
| Kafka `DisconnectException`       | 容器短暂重连/资源不足                                        | 确认 Kafka 容器稳定 (`docker compose logs kafka`)、资源充足 (`docker stats`)，必要时调大客户端超时和重试参数 |

## 运维建议
- ECS 上保持 `postgres/redis/minio/kafka/frontend` 长期运行，后端由 CI 自动滚动。
- `docker compose up -d backend` 后，若 `curl http://ECS_IP:8080/actuator/health` 返回 401 仍视为成功；访问业务接口需先登录。
- Kafka/数据库再次异常时，优先检查容器状态、卷权限和日志，必要时重新初始化数据卷。
- 若前端需通过 80/443 暴露，可加 Nginx/SLB 做反向代理，并确保前端 API 地址指向 `http://ECS_IP:8080` 且携带认证信息。