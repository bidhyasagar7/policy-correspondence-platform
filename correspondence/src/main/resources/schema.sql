CREATE TABLE IF NOT EXISTS letters(id uuid primary key, policy_number text not null, recipient text not null, body text not null, status text not null, creator text not null, object_key text);
CREATE TABLE IF NOT EXISTS audit(id bigserial primary key, letter_id uuid not null, actor text not null, action text not null, created_at timestamptz default now());
CREATE TABLE IF NOT EXISTS outbox(id uuid primary key, payload text not null, published boolean default false);
