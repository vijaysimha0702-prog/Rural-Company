create table if not exists services(id int primary key, name varchar(90), price int);
create table if not exists jobs(id varchar(36) primary key, items varchar(2000), address varchar(200), slot varchar(30), total int, status varchar(20), payment varchar(25), active_slot varchar(30) unique);
alter table jobs add column if not exists no_call boolean not null default false;
alter table jobs add column if not exists rating integer check(rating between 1 and 5);

alter table jobs add column if not exists latitude double precision;
alter table jobs add column if not exists longitude double precision;
alter table jobs add column if not exists payment_method varchar(25);

alter table jobs add column if not exists customer_name varchar(100);
alter table jobs add column if not exists customer_mobile varchar(20);
