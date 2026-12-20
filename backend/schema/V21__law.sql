create table law (
    id char(6) primary key comment "법령ID. 6자리",
    name varchar(100) not null comment "법령명 한글 (법령명_한글)",
    law_key char(19) not null comment "법령키 (법령키). 법령ID(6), 공포일자(8), 공포번호(5)를 이어 붙인 값",
    effective_date char(8) not null comment "시행일자 (시행일자). YYYYMMDD",
    loaded_at datetime not null comment "적재 시각. 마지막으로 조문을 교체한 시각",
    created_at datetime not null default current_timestamp comment "생성 시각",
    updated_at datetime not null default current_timestamp on update current_timestamp comment "수정 시각"
) comment "법령";

create table law_article (
    law_id char(6) not null comment "법령ID",
    article_number int not null comment "조문번호 (조문번호). 제N조의M에서 N",
    branch_number int not null comment "조문가지번호 (조문가지번호). 제N조의M에서 M, 가지가 없으면 0",
    title varchar(100) not null comment "조문제목 (조문제목). 삭제 조문은 빈 값",
    content text not null comment "조문내용과 항, 호, 목의 본문을 줄바꿈으로 이어 붙인 원문",
    created_at datetime not null default current_timestamp comment "생성 시각",
    updated_at datetime not null default current_timestamp on update current_timestamp comment "수정 시각",
    primary key (law_id, article_number, branch_number),
    constraint fk_law_article_law foreign key (law_id) references law (id)
) comment "법령 조문";
