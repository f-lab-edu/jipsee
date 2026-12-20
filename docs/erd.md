# Jipsee ERD

이 문서의 스키마는 V19 적용 뒤 기준

## 개요

```mermaid
erDiagram
    rent_deal["rent_deal (전월세 거래)"] {
        bigint id PK
    }
    sale_deal["sale_deal (매매 거래)"] {
        bigint id PK
    }
    deal_group["deal_group (거래 묶음 검색용 요약)"] {
        char sigungu_code PK
        varchar legal_dong_name PK
        varchar lot_number PK
    }
    collect_status["collect_status (데이터 출처별 마지막 수집 시각)"] {
        varchar source PK
    }
```

- `rent_deal`, `sale_deal`, `collect_status`에 created_at, updated_at을 둠. 두 컬럼은 MySQL 기본값으로 채우며, JPA 엔티티는 BaseEntity가 같은 값을 넣음. `deal_group`은 매일 전체 재생성하는 파생 테이블이라 두지 않음

## 거래 묶음

> 같은 지번의 거래를 건물 하나로 보는 검색 단위. `deal_group`에 저장함

- 묶음 키는 (sigungu_code, legal_dong_name, lot_number)이며 검색 단위는 요약 테이블 `deal_group`에 저장함. `dailyRentCollectJob`과 `dailySaleCollectJob`의 `dealGroupRefreshStep`이 일일 수집 뒤 `deal_group_new`를 전체 재생성하고 `rename table`로 교체하므로 검색 결과는 최대 하루 늦게 반영됨(ADR 0010)
- `deal_group`의 컬럼과 인덱스는 아래 `deal_group` 절 참조
- 묶음 id 문자열 형식은 `{sigungu_code}-{legal_dong_name}-{lot_number}`이며 예는 `11440-망원동-123-4`
- lot_number가 NULL인 거래는 묶음을 이루지 않으며 같은 법정동 주변 거래 조회에만 포함
- 묶음 이름은 묶음 안에서 글자(한글, 영문)가 있는 house_name 중 계약일이 가장 늦은 거래의 값이며, 계약일이 같으면 rent_deal을 우선하고 그다음 id가 큰 행을 사용함. 글자 있는 이름이 없으면 NULL
- 지번 주소는 `{시군구명} {legal_dong_name} {lot_number}`이며 시군구명은 bjd.csv에서 조회
- 2단계에서 건축물대장 표제부 `building_register`를 건물 id 문자열로 연결함. 거래 테이블과 묶음 키는 바꾸지 않음(ADR 0013)

## rent_deal

> 전월세 거래

```mermaid
erDiagram
    rent_deal {
        bigint id PK "거래 ID, auto_increment이며 재수집하면 다시 발급함"
        char sigungu_code "시군구코드 5자리 (sggCd)"
        varchar legal_dong_name "법정동명 (umdNm)"
        varchar lot_number "지번 원본 값, N, N-M이 아닌 값도 있음, 값이 없으면 null (jibun)"
        varchar house_name "연립다세대명 (mhouseNm), 값이 없으면 NULL"
        smallint build_year "건축연도 (buildYear), 값이 없으면 NULL"
        decimal exclusive_area "전용면적, 단위 ㎡ (excluUseAr)"
        smallint floor "층, 지하 N층은 -N (floor), 값이 없으면 NULL"
        date deal_date "계약일 (dealYear, dealMonth, dealDay)"
        int deposit "보증금, 단위 만원 (deposit)"
        int monthly_rent "월세, 단위 만원, 전세 거래는 0 (monthlyRent)"
        int previous_deposit "이전 계약 보증금, 단위 만원 (preDeposit), 값이 없으면 NULL"
        int previous_monthly_rent "이전 계약 월세, 단위 만원 (preMonthlyRent), 값이 없으면 NULL"
        varchar contract_term "계약기간 (contractTerm), 값이 없으면 NULL"
        varchar contract_type "계약 구분, 값은 신규 또는 갱신 (contractType), 값이 없으면 NULL"
        varchar renewal_right_used "갱신요구권 사용 여부 (useRRRight), 값이 없으면 NULL"
        datetime created_at "행 생성 시각, MySQL 기본값 CURRENT_TIMESTAMP로 채움"
        datetime updated_at "행 수정 시각, MySQL 기본값 CURRENT_TIMESTAMP와 ON UPDATE CURRENT_TIMESTAMP로 채움"
    }
```

- 유니크 제약을 두지 않음. 원본에 거래 ID가 없고 값이 같은 행이 있기 때문임
- INDEX(sigungu_code, deal_date)를 재수집할 때 삭제할 행을 찾는 데 사용함
- INDEX(sigungu_code, legal_dong_name, lot_number, deal_date)를 묶음의 거래 이력, 같은 법정동 주변 거래 조회, `deal_group` 갱신 집계에 사용함(V17)
- FULLTEXT(house_name) ngram은 V17에서 추가했으나 검색이 `deal_group`으로 이동해 V19에서 삭제함

## sale_deal

> 매매 거래

```mermaid
erDiagram
    sale_deal {
        bigint id PK "거래 ID, auto_increment이며 재수집하면 다시 발급함"
        char sigungu_code "시군구코드 5자리 (sggCd)"
        varchar legal_dong_name "법정동명 (umdNm)"
        varchar lot_number "지번 원본 값, N, N-M이 아닌 값도 있음, 값이 없으면 null (jibun)"
        varchar house_name "단지명 (mhouseNm), 값이 없으면 NULL"
        smallint build_year "건축연도 (buildYear), 값이 없으면 NULL"
        decimal exclusive_area "전용면적, 단위 ㎡ (excluUseAr)"
        smallint floor "층, 지하 N층은 -N (floor), 값이 없으면 NULL"
        date deal_date "계약일 (dealYear, dealMonth, dealDay)"
        int deal_amount "거래금액, 단위 만원 (dealAmount)"
        varchar cancellation_type "해제 여부, 해제된 거래는 O (cdealType), 해제되지 않은 거래는 NULL"
        date cancellation_date "해제 사유 발생일, 원본 YY.MM.DD를 20YY-MM-DD로 변환 (cdealDay), 값이 없으면 NULL"
        datetime created_at "행 생성 시각, MySQL 기본값 CURRENT_TIMESTAMP로 채움"
        datetime updated_at "행 수정 시각, MySQL 기본값 CURRENT_TIMESTAMP와 ON UPDATE CURRENT_TIMESTAMP로 채움"
    }
```

- 유니크 제약을 두지 않음. 원본에 거래 ID가 없고 값이 같은 행이 있기 때문임
- INDEX(sigungu_code, deal_date)를 재수집할 때 삭제할 행을 찾는 데 사용함
- INDEX(sigungu_code, legal_dong_name, lot_number, deal_date)를 묶음의 거래 이력, 같은 법정동 주변 거래 조회, `deal_group` 갱신 집계에 사용함(V17)
- FULLTEXT(house_name) ngram은 V17에서 추가했으나 검색이 `deal_group`으로 이동해 V19에서 삭제함

## deal_group

> 거래 묶음 검색용 요약. 일일 수집 뒤 전체 재생성

```mermaid
erDiagram
    deal_group {
        char sigungu_code PK "시군구코드 5자리, rent_deal, sale_deal과 같은 값"
        varchar legal_dong_name PK "법정동명"
        varchar lot_number PK "지번 원본 값, 거래 테이블은 null을 허용하나 null 거래는 묶음에서 제외하므로 NOT NULL"
        varchar name "건물명, 글자(한글, 영문)가 있는 house_name 중 가장 늦은 거래의 값, 없으면 NULL"
        varchar display_name "표시 이름, 거래 이름 name이 없고 건물 id가 일치하는 building_register 행들에서 비어 있지 않은 name이 한 가지뿐일 때만 그 값, 그 외 NULL (2단계, V22)"
        date last_deal_date "전월세와 매매 전체에서 가장 늦은 계약일, 해제된 매매 포함"
        date latest_new_jeonse_date "신규 전세(monthly_rent 0, contract_type 신규) 중 가장 늦은 계약일, 없으면 NULL"
    }
```

- 외래 키를 두지 않음. 거래 테이블에서 매일 파생해 만드는 테이블이며 상세와 이력은 거래 테이블을 직접 조회함(ADR 0010)
- (2단계) 표시 이름 컬럼 `display_name`을 추가함. 거래 이름 `name`이 없고 건물 id가 같은 `building_register` 행들에서 비어 있지 않은 `name`이 한 가지뿐일 때만 그 값을 저장함. 검색 FULLTEXT는 `name`을 유지하고, 재생성 쿼리가 `building_register`를 조인함(ADR 0013)
- PRIMARY KEY(sigungu_code, legal_dong_name, lot_number)는 묶음 id의 구성 값과 같으며 지역 단독 검색에 접두사로 사용함. 별도 B-tree 인덱스는 없음
- FULLTEXT(name) ngram을 이름 단어 검색에 사용함(V18). 불용어 OFF 세션 값으로 인덱스를 생성하므로 `A동`, `in` 같은 단어도 검색됨
- 갱신은 `create table deal_group_new like deal_group`으로 만든 뒤 rent_deal과 sale_deal에서 `insert ... select`하고 `rename table`로 교체한 다음 이전 테이블을 삭제함. 이름은 테이블별 group by에서 계약일, 출처(rent_deal 우선), id를 고정 폭으로 이어 붙인 문자열의 max로 선택함

## collect_status

> 데이터 출처별 마지막 수집 시각

```mermaid
erDiagram
    collect_status {
        varchar source PK "데이터 출처, 값은 RENT_DEAL, SALE_DEAL 중 하나"
        datetime loaded_at "마지막 수집 시각, 화면의 기준 월은 이 값의 월로 표시함"
        datetime created_at "행 생성 시각, MySQL 기본값 CURRENT_TIMESTAMP로 채움"
        datetime updated_at "행 수정 시각, MySQL 기본값 CURRENT_TIMESTAMP와 ON UPDATE CURRENT_TIMESTAMP로 채움"
    }
```

- 데이터명, 제공 기관, 갱신 주기, 원본 링크는 변하지 않는 값이므로 저장하지 않음

## 개요 (2단계)

V19 기준 스키마에는 없는 테이블. V16에서 삭제했으며 2단계에서 다시 생성

```mermaid
erDiagram
    user["user (사용자 정보)"] {
        bigint id PK
    }
    restricted_account["restricted_account (탈퇴한 이용 제한 사용자)"] {
        varchar provider PK
        varchar provider_user_id PK
    }
    user ||--o{ chat : "사용자 1명에 대화 N개"
    chat["chat (챗봇 대화)"] {
        bigint id PK
        bigint user_id FK
    }
    chat ||--o{ chat_message : "대화 1개에 메시지 N개"
    chat_message["chat_message (챗봇 대화 메시지)"] {
        bigint id PK
        bigint chat_id FK
    }
    law ||--o{ law_article : "법령 1개에 조문 N개"
    law["law (법령)"] {
        char id PK
    }
    law_article["law_article (법령 조문)"] {
        char law_id PK, FK
        int article_number PK
        int branch_number PK
    }
    building_register["building_register (건축물대장 표제부 동)"] {
        varchar management_register_key PK
    }
```

- 2단계 테이블에는 created_at, updated_at을 둠. 두 컬럼은 MySQL 기본값으로 채우며, JPA 엔티티는 BaseEntity가 같은 값을 넣음
- `collect_status.source`에 `LAW`, `BUILDING_REGISTER` 값을 추가함. LAW 행은 데이터 출처 카드에만 사용하며, 챗봇 답변의 기준일에는 law.effective_date를 사용함. BUILDING_REGISTER 행은 데이터 출처 카드와 챗봇 출처의 기준 월에 사용함

## user (2단계)

> 사용자 정보

```mermaid
erDiagram
    user {
        bigint id PK "사용자 ID, 자동으로 증가함"
        varchar provider "로그인 수단, 값은 GOOGLE"
        varchar provider_user_id "로그인 수단이 발급한 사용자 고유 ID"
        datetime created_at "가입 시각, MySQL 기본값 CURRENT_TIMESTAMP로 채움"
        datetime restricted_at "이용 제한 시각, 제한하지 않은 사용자는 NULL"
        datetime updated_at "행 수정 시각, MySQL 기본값 CURRENT_TIMESTAMP와 ON UPDATE CURRENT_TIMESTAMP로 채움"
    }
```

- UNIQUE(provider, provider_user_id)이며 provider_user_id는 대소문자를 구분함
- 탈퇴하면 행을 하드 삭제함
- 운영자가 이용을 제한하면 restricted_at에 시각을 기록하고, 제한을 풀면 NULL로 되돌림. 제한 사유는 로그에 남김

## restricted_account (2단계)

> 탈퇴한 이용 제한 사용자. 재가입으로 제한을 피하지 못하게 60일 동안 보관함

```mermaid
erDiagram
    restricted_account {
        varchar provider PK "로그인 수단, 값은 GOOGLE"
        varchar provider_user_id PK "로그인 수단이 발급한 사용자 고유 ID"
        datetime restricted_at "이용 제한 시각, 탈퇴 시점의 user.restricted_at을 옮김"
        datetime created_at "탈퇴 시각, MySQL 기본값 CURRENT_TIMESTAMP로 채움"
        datetime updated_at "행 수정 시각, MySQL 기본값 CURRENT_TIMESTAMP와 ON UPDATE CURRENT_TIMESTAMP로 채움"
    }
```

- 이용 제한된 사용자가 탈퇴하면 user 행을 삭제하기 전에 이 테이블에 행을 넣음
- 가입할 때 (provider, provider_user_id)가 이 테이블에 있으면 가입을 거부함
- 매일 한 번 created_at이 60일을 넘은 행을 삭제함

## chat (2단계)

> 챗봇 대화

```mermaid
erDiagram
    user ||--o{ chat : "사용자 1명에 대화 N개"
    chat {
        bigint id PK "대화 ID, 자동으로 증가함"
        bigint user_id FK "사용자 ID"
        varchar building_id "건물 id, {sigungu_code}-{legal_dong_name}-{lot_number} 형식 (거래 묶음 id), S2에서 들어온 대화만 값이 있고 나머지는 NULL, 최대 80자"
        varchar title "대화 제목, 첫 질문의 앞 40자"
        datetime created_at "대화 시작 시각, MySQL 기본값 CURRENT_TIMESTAMP로 채움"
        datetime updated_at "행 수정 시각, MySQL 기본값 CURRENT_TIMESTAMP와 ON UPDATE CURRENT_TIMESTAMP로 채움"
    }
```

- 사용자가 삭제하거나 탈퇴할 때까지 보관함
- building_id에 외래 키를 두지 않음. 건물은 매일 전체 재생성하는 파생 테이블 `deal_group`의 행이라 참조 대상이 될 수 없음
- user_id FK에 ON DELETE CASCADE를 걸어, 탈퇴하면 대화도 함께 삭제함
- 대화 목록은 chat_message.id 최댓값의 역순으로 정렬함. id는 작성 순서대로 증가하고 chat_id 인덱스에 함께 저장되어 있어, 테이블 행을 읽지 않고 인덱스만으로 구할 수 있음

## chat_message (2단계)

> 챗봇 대화 메시지

```mermaid
erDiagram
    chat ||--o{ chat_message : "대화 1개에 메시지 N개"
    chat_message {
        bigint id PK "메시지 ID, 자동으로 증가하며 대화 안의 순서로 사용함"
        bigint chat_id FK "대화 ID"
        varchar role "작성자, 값은 USER, ASSISTANT 중 하나"
        text content "메시지 본문, 질문은 최대 1,000자이고 답변은 max_tokens 1024 이내"
        json sources "답변 출처 ChatSource 배열, ASSISTANT만 값이 있음"
        json buildings "답변에 나온 건물 링크 ChatBuildingLink 배열, ASSISTANT만 값이 있음"
        varchar model "답변한 모델 id, 최대 40자, ASSISTANT만 값이 있음"
        int input_token_count "LLM 입력 토큰 수, 분류 호출과 본 호출을 합산함, ASSISTANT만 값이 있음"
        int output_token_count "LLM 출력 토큰 수, 분류 호출과 본 호출을 합산함, ASSISTANT만 값이 있음"
        int cache_read_token_count "캐시 읽기 토큰 수 (cached_tokens), 분류 호출과 본 호출을 합산함, ASSISTANT만 값이 있음"
        int cache_write_token_count "캐시 쓰기 토큰 수 (cache_write_tokens), 회차별 사용량을 읽지 못하면 NULL, ASSISTANT만 값이 있음"
        decimal cost "OpenRouter 사용량의 cost, decimal(12,8), 분류 호출과 본 호출을 합산함, 회차별 사용량을 읽지 못하면 NULL, ASSISTANT만 값이 있음"
        datetime created_at "작성 시각, MySQL 기본값 CURRENT_TIMESTAMP로 채움"
        datetime updated_at "행 수정 시각, MySQL 기본값 CURRENT_TIMESTAMP와 ON UPDATE CURRENT_TIMESTAMP로 채움"
    }
```

- chat_id FK에 ON DELETE CASCADE를 걸어, 대화를 삭제하면 메시지도 함께 삭제함
- 인덱스는 PK와 FK 인덱스만 둠. 대화의 메시지는 chat_id 인덱스로 찾고 id 순서로 정렬함
- sources와 buildings는 표시 전용 문자열이고 조회 조건이 되지 않아 JSON으로 저장함. 개정으로 조문이 지워져도 기록은 그대로 표시함
- cost는 기록만 하고 비용 상한은 두지 않음. cache_write_token_count와 cost는 호출 회차마다 원본 사용량을 읽는 어드바이저가 호출되지 않으면 NULL

## law (2단계)

> 법령

```mermaid
erDiagram
    law {
        char id PK "법령ID 6자리, 001248은 주택임대차보호법, 004950은 주택임대차보호법 시행령, 014450은 전세사기피해자 지원 및 주거안정에 관한 특별법, 001706은 민법"
        varchar name "법령명 한글, 최대 100자 (법령명_한글)"
        char law_key "법령키, 법령ID(6), 공포일자(8), 공포번호(5)를 이어 붙인 19자리 (법령키)"
        char effective_date "시행일자, YYYYMMDD 형식 (시행일자), 변경 감지와 답변 기준일 표시에 사용함"
        datetime loaded_at "적재 시각"
        datetime created_at "행 생성 시각, MySQL 기본값 CURRENT_TIMESTAMP로 채움"
        datetime updated_at "행 수정 시각, MySQL 기본값 CURRENT_TIMESTAMP와 ON UPDATE CURRENT_TIMESTAMP로 채움"
    }
```

- 법령 4건을 고정으로 저장함
- 본문 응답에 법령일련번호가 없으므로 law_key를 변경 감지에 사용함

## law_article (2단계)

> 법령 조문

```mermaid
erDiagram
    law ||--o{ law_article : "법령 1개에 조문 N개"
    law_article {
        char law_id PK, FK "법령ID 6자리"
        int article_number PK "조문번호, 제N조의M에서 N (조문번호)"
        int branch_number PK "조문가지번호, 제N조의M에서 M (조문가지번호), 가지가 없으면 0"
        varchar title "조문제목, 최대 100자 (조문제목), 삭제 조문은 빈 값"
        text content "조문내용과 항, 호, 목의 본문을 줄바꿈으로 이어 붙인 원문, 최대 2,539자와 5,883바이트"
        datetime created_at "행 생성 시각, MySQL 기본값 CURRENT_TIMESTAMP로 채움"
        datetime updated_at "행 수정 시각, MySQL 기본값 CURRENT_TIMESTAMP와 ON UPDATE CURRENT_TIMESTAMP로 채움"
    }
```

- FULLTEXT 인덱스를 두지 않음. 챗봇이 목차에서 조문을 골라 PK로 조회하기 때문임
- 조문여부가 조문인 행만 저장하며, 장과 절 같은 전문 행은 제외함
- 민법은 제618조부터 제654조까지만 저장함
- 삭제 조문은 민법 제651조처럼 원본 그대로 저장함
- API 응답의 law_key 또는 effective_date가 저장된 값과 다르면 해당 law_id의 law_article 행 전체를 삭제하고 다시 적재하며, law 갱신까지 한 트랜잭션으로 처리함
- 파싱한 조문이 0건이면 교체하지 않고 Step을 실패시켜 웹훅으로 알림. 로그만 남기면 최신화 실패를 알 수 없기 때문임
- name과 title은 2026-10-27 실측 최댓값(법령명 25자, 조문제목 36자)보다 길게 varchar(100)으로 정함. content 최대 길이는 같은 실측 기준이며, 길이를 초과하면 적재에 실패하고 로그를 남김

## building_register (2단계)

> 건축물대장 표제부 동. `V22__building_register.sql`로 생성

```mermaid
erDiagram
    building_register {
        varchar management_register_key PK "관리 건축물대장 PK (mgmBldrgstPk), 최대 22자, 중복 없음"
        varchar building_id "건물 id, {sigungu_code}-{legal_dong_name}-{lot_number} 형식 (거래 묶음 id), 최대 80자, NOT NULL, 변환할 수 없는 행과 deal_group에 없는 건물 id의 행은 저장하지 않음"
        char sigungu_code "시군구코드 5자리 (sigunguCd), 법정동 단위 교체 조건"
        char legal_dong_code "법정동코드 중 뒤 5자리 (bjdongCd), 법정동 단위 교체 조건"
        char plat_gb_cd "대지구분, 0은 대지, 1은 산, 2는 블록 (platGbCd), 원본 필지 키"
        char bun "번, 앞을 0으로 채운 4자리 (bun), 원본 필지 키"
        char ji "지, 앞을 0으로 채운 4자리 (ji), 원본 필지 키"
        varchar name "건물명 (bldNm), 최대 200자, 값이 없으면 NULL"
        varchar dong_name "동 명칭 (dongNm), 최대 100자, 값이 없으면 NULL"
        varchar etc_purpose "기타용도 (etcPurps), 최대 100자, 값이 없으면 NULL"
        varchar structure_name "구조 코드명 (strctCdNm), 최대 50자, 값이 없으면 NULL"
        char use_approval_date "사용승인일, YYYYMMDD 형식의 원본 값 (useAprDay), 값이 없으면 NULL"
        int household_count "세대 수 (hhldCnt)"
        int above_ground_floor_count "지상 층수 (grndFlrCnt)"
        int underground_floor_count "지하 층수 (ugrndFlrCnt)"
        int passenger_elevator_count "승용 승강기 수 (rideUseElvtCnt)"
        int indoor_self_propelled_parking_count "옥내 자주식 주차 대수 (indrAutoUtcnt)"
        decimal total_floor_area "연면적, 단위 ㎡, decimal(14,4) (totArea)"
        char seismic_design_applied "내진설계 적용 여부, 0은 적용하지 않음, 1은 적용함 (rserthqkDsgnApplyYn), 값이 없으면 NULL"
        datetime created_at "행 생성 시각, MySQL 기본값 CURRENT_TIMESTAMP로 채움"
        datetime updated_at "행 수정 시각, MySQL 기본값 CURRENT_TIMESTAMP와 ON UPDATE CURRENT_TIMESTAMP로 채움"
    }
```

- 필지 테이블과 거래의 필지 참조를 두지 않음. `building_id`가 `deal_group`의 묶음 id 문자열과 같으면 같은 건물이며 외래 키는 없음(ADR 0013)
- 인덱스는 `building_id`와 법정동 단위 삭제용 (`sigungu_code`, `legal_dong_code`)에 있음. `building_id` 컬럼은 NOT NULL이며, 변환할 수 없는 행과 `deal_group`에 없는 건물 id의 행은 저장하지 않음
- 월 1회 법정동 단위로 그 법정동의 행을 모두 삭제한 뒤 새로 삽입함. 한 건물 id에 동이 여러 행으로 저장되며 S2는 동마다 한 줄씩 최대 5동을 표시함
- 건물 id는 `sigunguCd`, `bjdongCd`, `platGbCd`, `bun`, `ji`를 변환해 구함(`docs/public-data-schema.md`의 건물 id 변환). 블록 지번(`platGbCd` 2)과 법정동 사전에 없는 행은 저장하지 않음
- 사용승인 연도는 `use_approval_date`의 앞 4자
- 정수 컬럼은 0과 값 없음을 구별하지 못함
- 수집은 실거래와 같은 JdbcTemplate을 사용함
