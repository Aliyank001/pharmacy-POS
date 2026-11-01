CREATE TABLE application_state (
    id integer PRIMARY KEY CHECK (id = 1),
    demo_seeded boolean NOT NULL DEFAULT false
);
INSERT INTO application_state (id, demo_seeded) VALUES (1, false);

CREATE TABLE admin_accounts (
    id uuid PRIMARY KEY,
    singleton_slot integer NOT NULL DEFAULT 1 UNIQUE CHECK (singleton_slot = 1),
    name varchar(100) NOT NULL,
    email varchar(254) NOT NULL UNIQUE,
    cnic_hash varchar(64) NOT NULL UNIQUE,
    masked_cnic varchar(15) NOT NULL,
    password_hash varchar(100) NOT NULL,
    CHECK (email = lower(email))
);

CREATE TABLE medicines (
    id uuid PRIMARY KEY,
    name varchar(150) NOT NULL,
    generic_name varchar(150) NOT NULL,
    strength varchar(60) NOT NULL,
    dosage_form varchar(60) NOT NULL,
    manufacturer varchar(150) NOT NULL,
    active boolean NOT NULL
);
CREATE INDEX idx_medicines_name ON medicines (lower(name));

CREATE TABLE stock_batches (
    id uuid PRIMARY KEY,
    medicine_id uuid NOT NULL REFERENCES medicines(id),
    batch_number varchar(60) NOT NULL,
    expiry_date date NOT NULL,
    quantity bigint NOT NULL CHECK (quantity BETWEEN 0 AND 1000000000),
    purchase_price numeric(10,2) NOT NULL CHECK (purchase_price >= 0),
    sale_price numeric(10,2) NOT NULL CHECK (sale_price >= 0),
    UNIQUE (medicine_id, batch_number)
);
CREATE INDEX idx_batches_fefo ON stock_batches (medicine_id, expiry_date, batch_number);

CREATE TABLE sales (
    id uuid PRIMARY KEY,
    invoice_number varchar(50) NOT NULL UNIQUE,
    created_at timestamp with time zone NOT NULL,
    total numeric(20,2) NOT NULL CHECK (total >= 0),
    cash_received numeric(20,2) NOT NULL CHECK (cash_received >= total),
    change_amount numeric(20,2) NOT NULL CHECK (change_amount = cash_received - total)
);
CREATE INDEX idx_sales_created_at ON sales (created_at);

CREATE TABLE sale_lines (
    sale_id uuid NOT NULL REFERENCES sales(id),
    line_position integer NOT NULL,
    medicine_id uuid NOT NULL REFERENCES medicines(id),
    medicine_name varchar(150) NOT NULL,
    strength varchar(60) NOT NULL,
    batch_id uuid NOT NULL REFERENCES stock_batches(id),
    batch_number varchar(60) NOT NULL,
    quantity bigint NOT NULL CHECK (quantity > 0),
    unit_price numeric(10,2) NOT NULL CHECK (unit_price >= 0),
    line_total numeric(20,2) NOT NULL CHECK (line_total = unit_price * quantity),
    PRIMARY KEY (sale_id, line_position)
);

CREATE TABLE sale_cart_items (
    sale_id uuid NOT NULL REFERENCES sales(id),
    item_position integer NOT NULL,
    medicine_id uuid NOT NULL REFERENCES medicines(id),
    quantity bigint NOT NULL CHECK (quantity BETWEEN 1 AND 1000000),
    PRIMARY KEY (sale_id, item_position),
    UNIQUE (sale_id, medicine_id)
);

CREATE TABLE stock_movements (
    id uuid PRIMARY KEY,
    batch_id uuid NOT NULL REFERENCES stock_batches(id),
    medicine_id uuid NOT NULL REFERENCES medicines(id),
    type varchar(30) NOT NULL CHECK (type IN ('MANUAL_STOCK_IN', 'SALE')),
    quantity bigint NOT NULL,
    balance_after bigint NOT NULL CHECK (balance_after >= 0),
    recorded_at timestamp with time zone NOT NULL,
    note varchar(500) NOT NULL,
    sale_id uuid REFERENCES sales(id) DEFERRABLE INITIALLY DEFERRED,
    CHECK ((type = 'SALE' AND quantity < 0 AND sale_id IS NOT NULL)
        OR (type = 'MANUAL_STOCK_IN' AND quantity > 0 AND sale_id IS NULL))
);
CREATE INDEX idx_movements_medicine_time ON stock_movements (medicine_id, recorded_at DESC);
