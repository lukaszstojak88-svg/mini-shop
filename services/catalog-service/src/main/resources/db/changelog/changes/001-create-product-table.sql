--liquibase formatted sql

--changeset mini-shop:001-create-product-table
-- INCREMENT BY must equal allocationSize of the Hibernate sequence generator in Product.
CREATE SEQUENCE product_seq START WITH 1 INCREMENT BY 50;

CREATE TABLE product (
    id          BIGINT        NOT NULL DEFAULT nextval('product_seq'),
    name        VARCHAR(120)  NOT NULL,
    description VARCHAR(2000),
    price       NUMERIC(12, 2) NOT NULL,
    stock       INTEGER       NOT NULL,
    version     BIGINT        NOT NULL DEFAULT 0,
    created_at  TIMESTAMPTZ   NOT NULL DEFAULT now(),
    updated_at  TIMESTAMPTZ   NOT NULL DEFAULT now(),
    CONSTRAINT pk_product PRIMARY KEY (id),
    CONSTRAINT ck_product_price_range CHECK (price > 0 AND price <= 99999.99),
    CONSTRAINT ck_product_stock_non_negative CHECK (stock >= 0)
);

ALTER SEQUENCE product_seq OWNED BY product.id;

CREATE INDEX ix_product_name_lower ON product (lower(name));

--rollback DROP TABLE product;
--rollback DROP SEQUENCE IF EXISTS product_seq;
