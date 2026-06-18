-- ============================================================
-- V1__init_schema.sql
-- 短链接服务初始表结构
-- ============================================================

CREATE TABLE IF NOT EXISTS short_links (
    id          BIGINT       NOT NULL COMMENT '主键（雪花算法 ID）',
    short_code  VARCHAR(16)  NOT NULL COMMENT '短码（Base62 编码结果）',
    original_url VARCHAR(2048) NOT NULL COMMENT '原始长链接',
    created_at  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    expires_at  DATETIME     NULL     DEFAULT NULL COMMENT '过期时间（NULL 表示永不过期）',
    is_deleted  TINYINT(1)   NOT NULL DEFAULT 0 COMMENT '逻辑删除标记',
    PRIMARY KEY (id),
    UNIQUE KEY uk_short_code (short_code),
    KEY idx_original_url (original_url(255)),
    KEY idx_created_at (created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='短链接映射表';


CREATE TABLE IF NOT EXISTS click_records (
    id          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    short_code  VARCHAR(16)  NOT NULL COMMENT '短码',
    clicked_at  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '点击时间',
    ip          VARCHAR(45)  NULL     DEFAULT NULL COMMENT '访问者 IP',
    user_agent  VARCHAR(512) NULL     DEFAULT NULL COMMENT 'User-Agent',
    referer     VARCHAR(2048) NULL    DEFAULT NULL COMMENT '来源页面',
    PRIMARY KEY (id),
    KEY idx_short_code_clicked (short_code, clicked_at),
    KEY idx_clicked_at (clicked_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='点击记录表';
