alter table tbl_chat_message add column if not exists updated_datetime timestamp;
alter table tbl_get_together add column if not exists together_tastes varchar(255);

create table if not exists tbl_file_chat (
                                             id bigint not null primary key,
                                             message_id bigint not null,
                                             constraint fk_file_chat_file foreign key (id) references tbl_file(id),
                                             constraint fk_file_chat_message foreign key (message_id) references tbl_chat_message(id)
);
create index if not exists idx_file_chat_message on tbl_file_chat (message_id);