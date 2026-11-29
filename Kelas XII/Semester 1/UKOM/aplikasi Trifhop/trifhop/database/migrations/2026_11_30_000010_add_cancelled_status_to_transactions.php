<?php

use Illuminate\Database\Migrations\Migration;
use Illuminate\Support\Facades\DB;
use Illuminate\Support\Facades\Schema;

return new class extends Migration
{
    public function up(): void
    {
        if (DB::getDriverName() !== 'sqlite') {
            DB::statement("ALTER TABLE transactions MODIFY status ENUM('pending','packed','sent','finished','cancelled') NOT NULL DEFAULT 'pending'");
            return;
        }

        Schema::disableForeignKeyConstraints();

        DB::statement(<<<'SQL'
CREATE TABLE transactions_new (
    "id" integer primary key autoincrement not null,
    "user_id" integer not null,
    "invoice_code" varchar not null,
    "total_price" numeric not null,
    "status" varchar check ("status" in ('pending', 'packed', 'sent', 'finished', 'cancelled')) not null default 'pending',
    "customer_name" varchar not null,
    "customer_phone" varchar not null,
    "shipping_address" text not null,
    "ordered_at" datetime not null,
    "packed_at" datetime,
    "sent_at" datetime,
    "finished_at" datetime,
    "created_at" datetime,
    "updated_at" datetime,
    "payment_status" varchar not null default 'UNPAID',
    "xendit_invoice_id" varchar,
    "xendit_external_id" varchar,
    "xendit_invoice_url" text,
    "paid_at" datetime,
    "midtrans_transaction_id" varchar,
    "midtrans_order_id" varchar,
    "midtrans_token" text,
    "midtrans_redirect_url" text,
    "midtrans_transaction_status" varchar,
    "client_order_id" varchar,
    "coupon_code" varchar,
    "discount_amount" integer not null default '0',
    "coupon_redeemed_at" datetime,
    "courier" varchar,
    "courier_service" varchar,
    "shipping_weight" integer,
    "tracking_number" varchar,
    "points_used" integer not null default '0',
    "points_discount" integer not null default '0',
    foreign key("user_id") references "users"("id") on delete cascade
)
SQL);

        $columns = implode(', ', [
            'id', 'user_id', 'invoice_code', 'total_price', 'status', 'customer_name',
            'customer_phone', 'shipping_address', 'ordered_at', 'packed_at', 'sent_at',
            'finished_at', 'created_at', 'updated_at', 'payment_status',
            'xendit_invoice_id', 'xendit_external_id', 'xendit_invoice_url', 'paid_at',
            'midtrans_transaction_id', 'midtrans_order_id', 'midtrans_token',
            'midtrans_redirect_url', 'midtrans_transaction_status', 'client_order_id',
            'coupon_code', 'discount_amount', 'coupon_redeemed_at', 'courier',
            'courier_service', 'shipping_weight', 'tracking_number', 'points_used',
            'points_discount',
        ]);

        DB::statement("INSERT INTO transactions_new ({$columns}) SELECT {$columns} FROM transactions");
        DB::statement('DROP TABLE transactions');
        DB::statement('ALTER TABLE transactions_new RENAME TO transactions');

        DB::statement('CREATE UNIQUE INDEX "transactions_invoice_code_unique" ON "transactions" ("invoice_code")');
        DB::statement('CREATE INDEX "transactions_xendit_external_id_index" ON "transactions" ("xendit_external_id")');
        DB::statement('CREATE UNIQUE INDEX "transactions_user_id_client_order_id_unique" ON "transactions" ("user_id", "client_order_id")');

        Schema::enableForeignKeyConstraints();
    }

    public function down(): void
    {
        if (DB::getDriverName() !== 'sqlite') {
            DB::statement("ALTER TABLE transactions MODIFY status ENUM('pending','packed','sent','finished') NOT NULL DEFAULT 'pending'");
            return;
        }

        if (DB::table('transactions')->where('status', 'cancelled')->exists()) {
            throw new RuntimeException('Tidak bisa rollback: masih ada pesanan berstatus cancelled.');
        }

        Schema::disableForeignKeyConstraints();

        DB::statement(<<<'SQL'
CREATE TABLE transactions_old (
    "id" integer primary key autoincrement not null,
    "user_id" integer not null,
    "invoice_code" varchar not null,
    "total_price" numeric not null,
    "status" varchar check ("status" in ('pending', 'packed', 'sent', 'finished')) not null default 'pending',
    "customer_name" varchar not null,
    "customer_phone" varchar not null,
    "shipping_address" text not null,
    "ordered_at" datetime not null,
    "packed_at" datetime,
    "sent_at" datetime,
    "finished_at" datetime,
    "created_at" datetime,
    "updated_at" datetime,
    "payment_status" varchar not null default 'UNPAID',
    "xendit_invoice_id" varchar,
    "xendit_external_id" varchar,
    "xendit_invoice_url" text,
    "paid_at" datetime,
    "midtrans_transaction_id" varchar,
    "midtrans_order_id" varchar,
    "midtrans_token" text,
    "midtrans_redirect_url" text,
    "midtrans_transaction_status" varchar,
    "client_order_id" varchar,
    "coupon_code" varchar,
    "discount_amount" integer not null default '0',
    "coupon_redeemed_at" datetime,
    "courier" varchar,
    "courier_service" varchar,
    "shipping_weight" integer,
    "tracking_number" varchar,
    "points_used" integer not null default '0',
    "points_discount" integer not null default '0',
    foreign key("user_id") references "users"("id") on delete cascade
)
SQL);

        $columns = implode(', ', [
            'id', 'user_id', 'invoice_code', 'total_price', 'status', 'customer_name',
            'customer_phone', 'shipping_address', 'ordered_at', 'packed_at', 'sent_at',
            'finished_at', 'created_at', 'updated_at', 'payment_status',
            'xendit_invoice_id', 'xendit_external_id', 'xendit_invoice_url', 'paid_at',
            'midtrans_transaction_id', 'midtrans_order_id', 'midtrans_token',
            'midtrans_redirect_url', 'midtrans_transaction_status', 'client_order_id',
            'coupon_code', 'discount_amount', 'coupon_redeemed_at', 'courier',
            'courier_service', 'shipping_weight', 'tracking_number', 'points_used',
            'points_discount',
        ]);

        DB::statement("INSERT INTO transactions_old ({$columns}) SELECT {$columns} FROM transactions");
        DB::statement('DROP TABLE transactions');
        DB::statement('ALTER TABLE transactions_old RENAME TO transactions');
        DB::statement('CREATE UNIQUE INDEX "transactions_invoice_code_unique" ON "transactions" ("invoice_code")');
        DB::statement('CREATE INDEX "transactions_xendit_external_id_index" ON "transactions" ("xendit_external_id")');
        DB::statement('CREATE UNIQUE INDEX "transactions_user_id_client_order_id_unique" ON "transactions" ("user_id", "client_order_id")');

        Schema::enableForeignKeyConstraints();
    }
};