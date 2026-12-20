create table building_register (
    management_register_key varchar(22) primary key comment "관리 건축물대장 PK (mgmBldrgstPk)",
    building_id varchar(80) not null comment "건물 id. {시군구코드}-{법정동명}-{지번} 형식이며 deal_group의 id와 동일한 문자열",
    sigungu_code char(5) not null comment "시군구코드 (sigunguCd). 법정동 단위 교체 조건",
    legal_dong_code char(5) not null comment "법정동코드 뒤 5자리 (bjdongCd). 법정동 단위 교체 조건",
    plat_gb_cd char(1) not null comment "대지구분 (platGbCd). 0: 대지, 1: 산, 2: 블록. 원본 필지 키",
    bun char(4) not null comment "번 (bun). 앞을 0으로 채운 4자리. 원본 필지 키",
    ji char(4) not null comment "지 (ji). 앞을 0으로 채운 4자리. 원본 필지 키",
    name varchar(200) comment "건물명 (bldNm). 값이 없으면 null",
    dong_name varchar(100) comment "동 명칭 (dongNm). 값이 없으면 null",
    etc_purpose varchar(100) comment "기타용도 (etcPurps). 값이 없으면 null",
    structure_name varchar(50) comment "구조 코드명 (strctCdNm). 값이 없으면 null",
    use_approval_date char(8) comment "사용승인일 (useAprDay). YYYYMMDD 원본 값. 값이 없으면 null",
    household_count int comment "세대 수 (hhldCnt). 값이 없으면 null",
    above_ground_floor_count int comment "지상 층수 (grndFlrCnt). 값이 없으면 null",
    underground_floor_count int comment "지하 층수 (ugrndFlrCnt). 값이 없으면 null",
    passenger_elevator_count int comment "승용 승강기 수 (rideUseElvtCnt). 값이 없으면 null",
    indoor_self_propelled_parking_count int comment "옥내 자주식 주차 대수 (indrAutoUtcnt). 값이 없으면 null",
    total_floor_area decimal(14, 4) comment "연면적 (totArea). 단위 ㎡. 값이 없으면 null",
    seismic_design_applied char(1) comment "내진설계 적용 여부 (rserthqkDsgnApplyYn). 0: 적용하지 않음, 1: 적용함. 값이 없으면 null",
    created_at datetime not null default current_timestamp comment "생성 시각",
    updated_at datetime not null default current_timestamp on update current_timestamp comment "수정 시각",
    index idx_building_register_building_id (building_id),
    index idx_building_register_legal_dong (sigungu_code, legal_dong_code)
) comment "건축물대장 표제부 동";

alter table deal_group
    add column display_name varchar(100) comment "표시 이름. 거래 이름(name)이 없고 건물 id가 일치하는 건축물대장 동들에서 비어 있지 않은 건물명이 한 가지일 때만 그 값. 그 외에는 null"
    after name;
