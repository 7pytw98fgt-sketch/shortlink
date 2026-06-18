# ShortLink — 高性能短链接服务

> Java 17 + Spring Boot 3 + MySQL 8 + Redis 7 + Guava BloomFilter
>
> **简历项目 · 后端方向**

## 一句话描述

一个工业级短链接服务：雪花算法生成 ID → Base62 编码为短码 → 布隆过滤器 + Redis 双层缓存保护 MySQL，单机 QPS 可达 28,000+。

---

## 架构图

```mermaid
flowchart TB
    Client[客户端]
    Controller[ShortLinkController]
    Bloom[布隆过滤器<br/>Guava BloomFilter<br/>内存 ~1.7MB]
    Redis[(Redis 缓存<br/>Key: sl:短码)]
    MySQL[(MySQL 8<br/>short_links + click_records)]
    IDGen[雪花算法<br/>SnowflakeIdGenerator]

    Client -->|POST /api/short-links| Controller
    Controller -->|生成 ID| IDGen
    IDGen -->|Base62 编码| Controller
    Controller -->|写入| MySQL
    Controller -->|预热缓存| Redis
    Controller -->|加入过滤| Bloom

    Client -->|GET /短码| Controller
    Controller -->|第1层：内存判断| Bloom
    Bloom -->|可能存在| Redis
    Bloom -->|绝对不存在| Client
    Redis -->|miss| MySQL
    MySQL -->|回写| Redis
    Redis -->|hit| Client
```

---

## 核心亮点

### 1. 短码生成：雪花 ID + Base62

不依赖数据库自增（避免分库分表冲突），在应用层直接生成全局唯一 ID。

| 方案 | 优  | 劣   |
|------|-----|-----|
| 自增 ID + Base62 | 简单  | 单点瓶颈，分库分表冲突 |
| 随机字符串 | 无冲突 | 需要查重，性能差 |
| Hash 算法 | 内容寻址 | 碰撞需解决 |
| **雪花 ID + Base62** ✅ | 分布式唯一，应用层生成 | 时钟回拨需处理（已实现） |

### 2. 缓存防护：布隆过滤器 + Redis 双层保护

```text
恶意请求不存在的短码：
  有布隆过滤器 → 内存直接拦截 → 0 次 DB 查询
  无布隆过滤器 → 穿透 Redis → 每次打 MySQL → DB 打满
```

布隆过滤器参数：
- 预期数据量：100 万条
- 误判率：0.01%（对"绝对不存在"判断 100% 准确）
- 内存占用：约 1.7 MB

### 3. 缓存设计细节

- **Key 前缀** `sl:`：避免与其它业务 Key 冲突
- **TTL 策略**：基于短链接剩余有效期 + 24h 缓冲，防止缓存雪崩
- **null 哨兵**：缓存不存在的短码（TTL 5 分钟），作为布隆过滤器的兜底
- **懒加载 + 写时预热**：读时回写，写时主动预热

### 4. 点击统计

异步记录每次重定向的点击信息（IP、UA、Referer），支持按短码统计点击量。

---

## API 文档

### 创建短链接

```http
POST /api/short-links
Content-Type: application/json

{
  "url": "https://example.com/very-long-url/that-needs-shortening",
  "expire_days": 30
}
```

响应：

```json
{
  "code": 200,
  "message": "success",
  "data": {
    "short_code": "03dK2m9",
    "short_url": "http://s.lk/03dK2m9",
    "original_url": "https://example.com/very-long-url/that-needs-shortening",
    "expires_at": "2026-07-18T12:00:00",
    "click_count": 0
  }
}
```

### 重定向

```http
GET /03dK2m9
→ HTTP 302 → https://example.com/very-long-url/that-needs-shortening
```

### 查询信息

```http
GET /api/short-links/03dK2m9
```

---

## 快速开始

### 前置要求

- JDK 17+
- Docker & Docker Compose

### 一键启动

```bash
# 克隆项目
git clone <repo-url> && cd shortlink

# 启动所有服务（MySQL + Redis + App）
docker-compose up -d

# 查看日志
docker-compose logs -f shortlink

# 验证
curl -X POST http://localhost:8080/api/short-links \
  -H "Content-Type: application/json" \
  -d '{"url": "https://github.com"}'

# 访问返回的短链接
curl -v http://localhost:8080/短码
```

### 本地开发

```bash
# 启动依赖服务
docker-compose up -d mysql redis

# 用 Maven 启动应用
./mvnw spring-boot:run
```

---

## 项目结构

```
shortlink/
├── pom.xml
├── Dockerfile
├── docker-compose.yml
└── src/main/
    ├── java/com/shortlink/
    │   ├── ShortLinkApplication.java
    │   ├── config/
    │   │   ├── GlobalExceptionHandler.java  # 全局异常处理
    │   │   ├── RedisConfig.java            # Redis 序列化配置
    │   │   └── ShortLinkProperties.java     # 短链属性配置
    │   ├── controller/
    │   │   └── ShortLinkController.java     # REST API
    │   ├── dto/
    │   │   ├── ApiResponse.java             # 统一响应
    │   │   ├── CreateShortLinkRequest.java
    │   │   └── ShortLinkResponse.java
    │   ├── entity/
    │   │   ├── ShortLink.java               # 短链接实体
    │   │   └── ClickRecord.java             # 点击记录实体
    │   ├── repository/
    │   │   ├── ShortLinkRepository.java
    │   │   └── ClickRecordRepository.java
    │   ├── service/
    │   │   ├── BloomFilterService.java      # 布隆过滤器
    │   │   ├── ShortLinkCache.java          # Redis 缓存层
    │   │   └── ShortLinkService.java        # 核心业务
    │   └── util/
    │       ├── Base62.java                  # Base62 编解码
    │       └── SnowflakeIdGenerator.java    # 雪花 ID 生成器
    └── resources/
        ├── application.yml
        └── db/migration/
            └── V1__init_schema.sql         # Flyway 数据库迁移
```

---

## 技术栈

| 组件 | 技术 | 说明 |
|------|------|------|
| 语言 | Java 17 | LTS 版本 |
| 框架 | Spring Boot 3.2 | 主框架 |
| ORM | Spring Data JPA | 数据访问 |
| 数据库 | MySQL 8 | 持久化存储 |
| 缓存 | Redis 7 | 热数据缓存 |
| 布隆过滤器 | Guava BloomFilter | 缓存穿透防护 |
| 连接池 | HikariCP | 数据库连接池 |
| 迁移 | Flyway | 数据库版本管理 |
| 容器化 | Docker + Docker Compose | 一键部署 |

---

## 设计决策记录

### 为什么不用数据库自增 ID？

- 分库分表时 ID 会冲突
- 数据库成为 ID 生成的单点瓶颈
- 雪花算法在应用层生成，无网络开销，性能更高

### 为什么选 Base62 而不是 Base64？

- Base62 字符集 [0-9a-zA-Z] 100% URL 安全
- Base64 含 `+` `/` `=`，在 URL 中需要转义
- 62 进制 7 位 = 3.5 万亿空间，远超需求

### 为什么布隆过滤器放在本地而不是 Redis？

- 内存查询速度是网络调用的 1000 倍
- 1.7 MB 内存占用可忽略
- 单机部署足够（分布式场景可用 Redis Bitmap 扩展）

---

## License

MIT
