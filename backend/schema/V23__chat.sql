create table chat (
    id bigint primary key auto_increment comment "대화 ID",
    user_id bigint not null comment "사용자 ID",
    building_id varchar(80) comment "건물 id. {sigungu_code}-{legal_dong_name}-{lot_number} 형식. 건물 상세에서 시작한 대화만 값이 있음",
    title varchar(40) not null comment "대화 제목. 첫 질문의 앞 40자",
    created_at datetime not null default current_timestamp comment "대화 시작 시각",
    updated_at datetime not null default current_timestamp on update current_timestamp comment "수정 시각",
    constraint fk_chat_user foreign key (user_id) references user (id) on delete cascade
) comment "챗봇 대화";

create table chat_message (
    id bigint primary key auto_increment comment "메시지 ID. 대화 안의 순서로 사용",
    chat_id bigint not null comment "대화 ID",
    role varchar(10) not null comment "작성자. USER, ASSISTANT",
    content text not null comment "메시지 본문",
    sources json comment "답변 출처 배열. ASSISTANT만 값이 있음",
    buildings json comment "답변에 나온 건물 링크 배열. ASSISTANT만 값이 있음",
    model varchar(40) comment "답변한 모델 id. ASSISTANT만 값이 있음",
    input_token_count int comment "LLM 입력 토큰 수. 분류 호출과 본 호출 합산",
    output_token_count int comment "LLM 출력 토큰 수. 분류 호출과 본 호출 합산",
    cache_read_token_count int comment "캐시 읽기 토큰 수. 분류 호출과 본 호출 합산",
    cache_write_token_count int comment "캐시 쓰기 토큰 수. 회차별 사용량을 읽지 못하면 null",
    cost decimal(12, 8) comment "OpenRouter 사용량의 cost. 분류 호출과 본 호출 합산. 회차별 사용량을 읽지 못하면 null",
    created_at datetime not null default current_timestamp comment "작성 시각",
    updated_at datetime not null default current_timestamp on update current_timestamp comment "수정 시각",
    constraint fk_chat_message_chat foreign key (chat_id) references chat (id) on delete cascade
) comment "챗봇 대화 메시지";
