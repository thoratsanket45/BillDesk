-- BillDesk Multi-Tenant SaaS Billing Schema

CREATE TABLE business (
    id                  BIGSERIAL PRIMARY KEY,
    name                VARCHAR(150) NOT NULL,
    business_type       VARCHAR(50)  NOT NULL,
    owner_name          VARCHAR(120) NOT NULL,
    phone               VARCHAR(20)  NOT NULL,
    address             TEXT         NOT NULL,
    gstin               VARCHAR(15),
    default_gst_percent NUMERIC(5,2) NOT NULL DEFAULT 0.00 CHECK (default_gst_percent >= 0 AND default_gst_percent <= 100),
    next_bill_seq       BIGINT       NOT NULL DEFAULT 1 CHECK (next_bill_seq >= 1),
    active              BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at          TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at          TIMESTAMPTZ  NOT NULL DEFAULT NOW()
);

CREATE TABLE app_user (
    id            BIGSERIAL PRIMARY KEY,
    business_id   BIGINT       REFERENCES business(id) ON DELETE CASCADE,
    email         VARCHAR(180) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    full_name     VARCHAR(120) NOT NULL,
    role          VARCHAR(20)  NOT NULL CHECK (role IN ('OWNER', 'STAFF', 'ADMIN')),
    enabled       BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at    TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at    TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    CONSTRAINT chk_admin_no_business CHECK (
        NOT (role = 'ADMIN' AND business_id IS NOT NULL)
    )
);

CREATE INDEX idx_app_user_business_id ON app_user(business_id);

CREATE TABLE password_reset_token (
    id         BIGSERIAL PRIMARY KEY,
    user_id    BIGINT      NOT NULL REFERENCES app_user(id) ON DELETE CASCADE,
    token_hash VARCHAR(64) NOT NULL UNIQUE,
    expires_at TIMESTAMPTZ NOT NULL,
    used_at    TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_password_reset_user_id ON password_reset_token(user_id);

CREATE TABLE subscription (
    id           BIGSERIAL PRIMARY KEY,
    business_id  BIGINT      NOT NULL UNIQUE REFERENCES business(id) ON DELETE CASCADE,
    status       VARCHAR(20) NOT NULL CHECK (status IN ('INACTIVE', 'ACTIVE', 'EXPIRED', 'CANCELLED')),
    plan_name    VARCHAR(50) NOT NULL DEFAULT 'MONTHLY_499',
    amount_paise INTEGER     NOT NULL DEFAULT 49900 CHECK (amount_paise > 0),
    starts_at    TIMESTAMPTZ,
    ends_at      TIMESTAMPTZ,
    created_at   TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at   TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_subscription_status_ends_at ON subscription(status, ends_at);

CREATE TABLE payment (
    id                  BIGSERIAL PRIMARY KEY,
    business_id         BIGINT       NOT NULL REFERENCES business(id) ON DELETE CASCADE,
    subscription_id     BIGINT       REFERENCES subscription(id) ON DELETE SET NULL,
    razorpay_order_id   VARCHAR(64)  NOT NULL UNIQUE,
    razorpay_payment_id VARCHAR(64)  UNIQUE,
    razorpay_signature  VARCHAR(255),
    amount_paise        INTEGER      NOT NULL CHECK (amount_paise > 0),
    currency            VARCHAR(10)  NOT NULL DEFAULT 'INR',
    status              VARCHAR(20)  NOT NULL CHECK (status IN ('CREATED', 'PAID', 'FAILED')),
    paid_at             TIMESTAMPTZ,
    created_at          TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at          TIMESTAMPTZ  NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_payment_business_id ON payment(business_id);
CREATE INDEX idx_payment_status ON payment(status);

CREATE TABLE item (
    id          BIGSERIAL PRIMARY KEY,
    business_id BIGINT        NOT NULL REFERENCES business(id) ON DELETE CASCADE,
    name        VARCHAR(150)  NOT NULL,
    price       NUMERIC(12,2) NOT NULL CHECK (price >= 0),
    gst_percent NUMERIC(5,2)  NOT NULL DEFAULT 0.00 CHECK (gst_percent >= 0 AND gst_percent <= 100),
    active      BOOLEAN       NOT NULL DEFAULT TRUE,
    created_at  TIMESTAMPTZ   NOT NULL DEFAULT NOW(),
    updated_at  TIMESTAMPTZ   NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_item_business_id_active ON item(business_id, active);

CREATE TABLE customer (
    id          BIGSERIAL PRIMARY KEY,
    business_id BIGINT       NOT NULL REFERENCES business(id) ON DELETE CASCADE,
    name        VARCHAR(150) NOT NULL,
    phone       VARCHAR(20)  NOT NULL,
    created_at  TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at  TIMESTAMPTZ  NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_customer_business_id ON customer(business_id);
CREATE INDEX idx_customer_business_phone ON customer(business_id, phone);

CREATE TABLE bill (
    id                 BIGSERIAL PRIMARY KEY,
    business_id        BIGINT        NOT NULL REFERENCES business(id) ON DELETE CASCADE,
    customer_id        BIGINT        REFERENCES customer(id) ON DELETE SET NULL,
    customer_name      VARCHAR(150)  NOT NULL,
    customer_phone     VARCHAR(20),
    bill_sequence      BIGINT        NOT NULL,
    bill_number        VARCHAR(20)   NOT NULL,
    bill_date          DATE          NOT NULL,
    subtotal           NUMERIC(12,2) NOT NULL CHECK (subtotal >= 0),
    discount_amount    NUMERIC(12,2) NOT NULL DEFAULT 0.00 CHECK (discount_amount >= 0),
    tax_amount         NUMERIC(12,2) NOT NULL CHECK (tax_amount >= 0),
    total_amount       NUMERIC(12,2) NOT NULL CHECK (total_amount >= 0),
    notes              VARCHAR(500),
    created_by_user_id BIGINT        REFERENCES app_user(id) ON DELETE SET NULL,
    created_at         TIMESTAMPTZ   NOT NULL DEFAULT NOW(),
    updated_at         TIMESTAMPTZ   NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_bill_business_seq UNIQUE (business_id, bill_sequence),
    CONSTRAINT uq_bill_business_num UNIQUE (business_id, bill_number)
);

CREATE INDEX idx_bill_business_date ON bill(business_id, bill_date DESC);
CREATE INDEX idx_bill_business_customer ON bill(business_id, customer_id);

CREATE TABLE bill_line (
    id            BIGSERIAL PRIMARY KEY,
    business_id   BIGINT        NOT NULL REFERENCES business(id) ON DELETE CASCADE,
    bill_id       BIGINT        NOT NULL REFERENCES bill(id) ON DELETE CASCADE,
    item_id       BIGINT        REFERENCES item(id) ON DELETE SET NULL,
    description   VARCHAR(200)  NOT NULL,
    quantity      NUMERIC(10,2) NOT NULL CHECK (quantity > 0),
    unit_price    NUMERIC(12,2) NOT NULL CHECK (unit_price >= 0),
    gst_percent   NUMERIC(5,2)  NOT NULL CHECK (gst_percent >= 0 AND gst_percent <= 100),
    line_subtotal NUMERIC(12,2) NOT NULL CHECK (line_subtotal >= 0),
    line_tax      NUMERIC(12,2) NOT NULL CHECK (line_tax >= 0),
    line_total    NUMERIC(12,2) NOT NULL CHECK (line_total >= 0),
    created_at    TIMESTAMPTZ   NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_bill_line_business_id ON bill_line(business_id);
CREATE INDEX idx_bill_line_bill_id ON bill_line(bill_id);
