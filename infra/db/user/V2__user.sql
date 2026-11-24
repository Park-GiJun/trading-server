-- 회원과 회원 이벤트 (docs/design/F001-core-trading-loop.md §5.1).
-- email 은 앞뒤 공백을 떼고 소문자로 바꾼 값만 들어온다. 비밀번호는 해시(Argon2id)만 둔다.

CREATE TABLE app_user (
    user_id       VARCHAR(36)  NOT NULL,
    email         VARCHAR(254) NOT NULL,
    password_hash VARCHAR(255) NOT NULL,
    display_name  VARCHAR(50)  NOT NULL,
    status        VARCHAR(16)  NOT NULL,
    created_at    TIMESTAMPTZ  NOT NULL,
    CONSTRAINT pk_app_user PRIMARY KEY (user_id),
    CONSTRAINT uq_app_user_email UNIQUE (email),
    CONSTRAINT chk_app_user_user_id CHECK (user_id ~ '^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$'),
    CONSTRAINT chk_app_user_email CHECK (email = lower(email) AND email ~ '^[^@[:space:]]+@[^@[:space:]]+$'),
    CONSTRAINT chk_app_user_password_hash CHECK (btrim(password_hash) <> ''),
    CONSTRAINT chk_app_user_display_name CHECK (btrim(display_name) <> ''),
    CONSTRAINT chk_app_user_status CHECK (status IN ('ACTIVE', 'SUSPENDED'))
);

-- append-only. seq 는 회원마다 1부터 증가한다.
CREATE TABLE user_event (
    user_id     VARCHAR(36) NOT NULL,
    seq         BIGINT      NOT NULL,
    event_type  VARCHAR(16) NOT NULL,
    occurred_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT pk_user_event PRIMARY KEY (user_id, seq),
    CONSTRAINT fk_user_event_user FOREIGN KEY (user_id) REFERENCES app_user (user_id),
    CONSTRAINT chk_user_event_seq CHECK (seq >= 1),
    CONSTRAINT chk_user_event_type CHECK (event_type IN ('REGISTERED', 'SUSPENDED'))
);
