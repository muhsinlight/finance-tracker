alter table categories
    add column pay_url varchar(2048);

alter table payments
    add column pay_url varchar(2048);
