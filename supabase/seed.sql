-- 시연·개발용 데이터 (#12). 담당: 정근주
--
-- 넣는 것
--   - 계정 23개: 질문 작성용 1개(voteit), 시연 계정 2개(demo1·demo2), 참여자 20개(voter1~20)
--     로그인할 수 있는 계정은 시연 계정 2개뿐입니다. 나머지는 비밀번호가 없습니다.
--   - 질문 36개: 선택지 2·3·4개가 12개씩, 관심사 8개가 각각 5~7번씩 나옵니다 (PRD 2.4)
--   - 모든 질문에 참여자 8명의 투표, 1~12번에 참여자 12명의 추가 투표와 시연용 인구통계
--     시연 계정은 질문 6개에만 투표했으므로 피드에 30개 가까이 남습니다.
--
-- 시연 계정 비밀번호
--   비밀번호는 저장소에 넣지 않습니다 (AGENTS.md 8장). 실행할 때 첫 줄에 직접 적습니다.
--     set voteit.demo_password = '여기에 비밀번호';
--   이 줄 없이 실행하면 시연 계정도 비밀번호 없이 만들어져 로그인할 수 없습니다 (NOTICE로 알립니다).
--
-- 실행
--   - 원격: Supabase 대시보드 → SQL Editor에 위 set 줄과 이 파일 전체를 붙여 넣고 Run
--   - 로컬: supabase db reset (config.toml의 [db.seed]가 이 파일을 실행합니다)
-- 여러 번 실행해도 됩니다. 이미 있는 행은 건너뜁니다. 지우고 다시 넣으려면 supabase/cleanup.sql을 먼저 실행합니다.

-- Supabase CLI와 psql에서 모두 임시 테이블과 질문·선택지를 한 트랜잭션에 둡니다.
do $seed$
begin

-- 계정 ------------------------------------------------------------------------

create temp table seed_accounts (
  id uuid primary key,
  email text not null,
  nickname text not null,
  interests text[] not null,
  age integer not null,
  gender text not null,
  country text not null,
  can_sign_in boolean not null
) on commit drop;

insert into seed_accounts (id, email, nickname, interests, age, gender, country, can_sign_in) values
  ('a0000000-0000-0000-0000-000000000001', 'voteit@voteit.app', 'voteit', '{학교생활}', 34, 'undisclosed', 'KR', false),
  ('a0000000-0000-0000-0000-000000000011', 'demo1@voteit.app', '시연1', '{학교생활,음식}', 24, 'female', 'KR', true),
  ('a0000000-0000-0000-0000-000000000012', 'demo2@voteit.app', '시연2', '{게임,기술,여행}', 34, 'male', 'US', true),
  ('a0000000-0000-0000-0000-000000000021', 'voter1@voteit.app', '새내기', '{학교생활}', 18, 'male', 'KR', false),
  ('a0000000-0000-0000-0000-000000000022', 'voter2@voteit.app', '먹보', '{음식}', 24, 'female', 'KR', false),
  ('a0000000-0000-0000-0000-000000000023', 'voter3@voteit.app', '연애박사', '{연애}', 34, 'undisclosed', 'KR', false),
  ('a0000000-0000-0000-0000-000000000024', 'voter4@voteit.app', '겜돌이', '{게임}', 44, 'male', 'KR', false),
  ('a0000000-0000-0000-0000-000000000025', 'voter5@voteit.app', '운동러', '{스포츠}', 18, 'female', 'KR', false),
  ('a0000000-0000-0000-0000-000000000026', 'voter6@voteit.app', '여행가', '{여행}', 24, 'undisclosed', 'US', false),
  ('a0000000-0000-0000-0000-000000000027', 'voter7@voteit.app', '패피', '{패션}', 34, 'male', 'US', false),
  ('a0000000-0000-0000-0000-000000000028', 'voter8@voteit.app', '개발자', '{기술}', 44, 'female', 'US', false);

insert into seed_accounts (id, email, nickname, interests, age, gender, country, can_sign_in)
select
  ('a0000000-0000-0000-0000-0000000000' || (20 + k)::text)::uuid,
  'voter' || k || '@voteit.app',
  '참여자' || k,
  '{학교생활}',
  (array[18, 24, 34, 44])[(k - 1) % 4 + 1],
  (array['male', 'female', 'undisclosed'])[(k - 1) % 3 + 1],
  (array['KR', 'US', 'JP', 'GB'])[(k - 1) / 5 + 1],
  false
from generate_series(9, 20) as v(k);

if coalesce(current_setting('voteit.demo_password', true), '') = '' then
  raise notice 'voteit.demo_password가 없어 시연 계정을 비밀번호 없이 만듭니다. 파일 머리 주석을 보세요.';
end if;

-- 이메일 확인을 마친 계정으로 만듭니다 (PRD 3.4: 이메일 확인 절차 없음).
-- 토큰 칸은 빈 문자열이어야 Supabase Auth가 계정을 읽을 수 있습니다.
insert into auth.users (
  instance_id, id, aud, role, email, encrypted_password, email_confirmed_at,
  raw_app_meta_data, raw_user_meta_data, created_at, updated_at,
  confirmation_token, email_change, email_change_token_new, recovery_token
)
select
  '00000000-0000-0000-0000-000000000000', a.id, 'authenticated', 'authenticated', a.email,
  case
    when a.can_sign_in and coalesce(current_setting('voteit.demo_password', true), '') <> ''
      then extensions.crypt(current_setting('voteit.demo_password', true), extensions.gen_salt('bf'))
  end,
  now(), '{"provider":"email","providers":["email"]}', '{}', now(), now(),
  '', '', '', ''
from seed_accounts a
on conflict (id) do nothing;

insert into auth.identities (provider_id, user_id, identity_data, provider, last_sign_in_at, created_at, updated_at)
select
  a.id::text, a.id,
  jsonb_build_object('sub', a.id::text, 'email', a.email, 'email_verified', true),
  'email', now(), now(), now()
from seed_accounts a
where a.can_sign_in
on conflict (provider_id, provider) do nothing;

-- profiles 행은 가입 트리거가 만듭니다. 다시 실행할 때 기존 입력값은 유지합니다.
update public.profiles p
set nickname = coalesce(p.nickname, a.nickname),
    interests = case when p.nickname is null then a.interests else p.interests end,
    birth_year = coalesce(p.birth_year, extract(year from now())::integer - a.age),
    gender = coalesce(p.gender, a.gender),
    country = coalesce(p.country, a.country)
from seed_accounts a
where p.id = a.id and (p.nickname is null or p.birth_year is null or p.gender is null or p.country is null);

-- 질문과 선택지 ------------------------------------------------------------------
-- n % 3 = 1 → 선택지 2개, 2 → 3개, 0 → 4개. 35번은 demo1, 36번은 demo2가 만든 질문입니다 (프로필 "내 질문" 탭).

create temp table seed_questions (
  n integer primary key,
  title text not null,
  interests text[] not null,
  labels text[] not null
) on commit drop;

insert into seed_questions (n, title, interests, labels) values
  (1, '공강 시간에는 어디에서 쉬는 게 좋을까요?', '{학교생활}', '{도서관,카페}'),
  (2, '팀 과제에서 가장 먼저 정할 것은?', '{학교생활}', '{역할 분담,마감 일정,소통 방법}'),
  (3, '시험 끝난 날 가장 먹고 싶은 메뉴는?', '{음식}', '{치킨,피자,떡볶이,초밥}'),
  (4, '연인과 여행할 때 더 중요한 것은?', '{연애,여행}', '{알찬 일정,여유로운 휴식}'),
  (5, '수업 필기는 어떻게 하나요?', '{학교생활,기술}', '{종이 노트,태블릿,노트북}'),
  (6, '동아리에서 함께 하고 싶은 운동은?', '{스포츠}', '{축구,농구,배드민턴,러닝}'),
  (7, '기념일 선물로 더 좋은 것은?', '{연애,패션}', '{직접 만든 선물,필요했던 물건}'),
  (8, '친구들과 밤새 하고 싶은 게임은?', '{게임}', '{협동 게임,경쟁 게임,보드게임}'),
  (9, '학교 축제에서 가장 기대되는 것은?', '{학교생활,음식}', '{가수 공연,푸드트럭,동아리 부스,체험 행사}'),
  (10, '다음 방학 여행지는 어디가 좋을까요?', '{여행}', '{바다,산}'),
  (11, '등교할 때 가장 자주 입는 옷은?', '{패션}', '{편한 캐주얼,깔끔한 셔츠,운동복}'),
  (12, '새 학기에 가장 먼저 도전하고 싶은 일은?', '{학교생활,스포츠}', '{동아리 가입,외국어 공부,앱 만들기,운동 시작}'),
  (13, '라면에 꼭 넣는 재료는?', '{음식}', '{계란,파}'),
  (14, '첫 데이트 장소로 어디가 좋을까요?', '{연애,음식}', '{영화관,맛집,전시회}'),
  (15, '가장 좋아하는 게임 장르는?', '{게임}', '{RPG,FPS,퍼즐,스포츠 게임}'),
  (16, '운동은 언제 하는 게 좋을까요?', '{스포츠}', '{아침,저녁}'),
  (17, '혼자 여행 가 본 적 있나요?', '{여행}', '{있어요,없어요,가 보고 싶어요}'),
  (18, '겨울 외투로 무엇을 고를까요?', '{패션}', '{패딩,코트,플리스,무스탕}'),
  (19, '휴대폰은 어떤 운영체제를 쓰나요?', '{기술}', '{안드로이드,iOS}'),
  (20, '시험 공부는 언제 시작하나요?', '{학교생활}', '{2주 전,1주 전,전날}'),
  (21, '야식으로 가장 땡기는 것은?', '{음식}', '{족발,치킨,라면,편의점 간식}'),
  (22, '연락은 어느 정도가 적당할까요?', '{연애}', '{자주,필요할 때만}'),
  (23, '게임은 어디에서 주로 하나요?', '{게임,기술}', '{PC,콘솔,모바일}'),
  (24, '직관하고 싶은 경기는?', '{스포츠}', '{야구,축구,농구,배구}'),
  (25, '여행 숙소로 더 좋은 곳은?', '{여행}', '{호텔,게스트하우스}'),
  (26, '신발은 무엇을 가장 자주 신나요?', '{패션,스포츠}', '{운동화,로퍼,슬리퍼}'),
  (27, 'AI 도구를 가장 많이 쓰는 곳은?', '{기술}', '{과제,코딩,번역,일상 대화}'),
  (28, '아침은 챙겨 먹나요?', '{음식}', '{먹어요,안 먹어요}'),
  (29, '고백은 어떻게 하는 게 좋을까요?', '{연애}', '{직접 만나서,편지로,메시지로}'),
  (30, '팀 게임에서 맡고 싶은 역할은?', '{게임}', '{공격,수비,지원,지휘}'),
  (31, '응원하는 팀이 지면 기분이 어떤가요?', '{스포츠}', '{하루 종일 우울,금방 괜찮아요}'),
  (32, '여행 사진은 어떻게 남기나요?', '{여행,기술}', '{휴대폰,카메라,안 찍어요}'),
  (33, '옷은 어디에서 주로 사나요?', '{패션}', '{온라인,오프라인 매장,중고 거래,빌려 입기}'),
  (34, '노트북을 산다면 무엇을 고를까요?', '{기술,게임}', '{가벼운 노트북,성능 좋은 노트북}'),
  (35, '학식 메뉴 중 최고는?', '{학교생활}', '{돈가스,제육볶음,카레}'),
  (36, '주말에 가장 하고 싶은 것은?', '{게임,여행}', '{게임,여행,운동,늦잠}');

create or replace function pg_temp.seed_question_id(n integer) returns uuid language sql immutable as $$
  select ('c0000000-0000-0000-0000-' || lpad(n::text, 12, '0'))::uuid
$$;
create or replace function pg_temp.seed_option_id(n integer, pos integer) returns uuid language sql immutable as $$
  select ('c0000000-0000-0000-' || lpad(pos::text, 4, '0') || '-' || lpad(n::text, 12, '0'))::uuid
$$;

insert into public.questions (id, author_id, title, interests, created_at)
select
  pg_temp.seed_question_id(q.n),
  case q.n
    when 35 then 'a0000000-0000-0000-0000-000000000011'::uuid
    when 36 then 'a0000000-0000-0000-0000-000000000012'::uuid
    else 'a0000000-0000-0000-0000-000000000001'::uuid
  end,
  q.title, q.interests,
  now() - make_interval(hours => 3 * q.n)
from seed_questions q
on conflict (id) do nothing;

-- PRD 2.1: 입력 순서대로 LEFT, RIGHT, UP, DOWN
insert into public.options (id, question_id, position, label, direction)
select
  pg_temp.seed_option_id(q.n, o.position::integer),
  pg_temp.seed_question_id(q.n),
  o.position, o.label,
  (array['LEFT', 'RIGHT', 'UP', 'DOWN'])[o.position::integer]
from seed_questions q
cross join lateral unnest(q.labels) with ordinality as o(label, position)
on conflict (id) do nothing;

-- 투표 ------------------------------------------------------------------------
-- 1~12번은 참여자 20명이 투표해 연령·성별·국가의 각 그룹이 5명 이상입니다.
-- 앞에서 프로필 값을 채웠으므로 신규 투표에 시연용 인구통계가 저장됩니다.

insert into public.votes (user_id, question_id, option_id, created_at)
select
  a.id,
  pg_temp.seed_question_id(q.n),
  pg_temp.seed_option_id(q.n, ((q.n * 7 + v.k * 3 + (v.k * v.k) % 5) % cardinality(q.labels)) + 1),
  now() - make_interval(hours => 3 * q.n) + make_interval(mins => 5 * v.k)
from seed_questions q
cross join lateral generate_series(1, case when q.n <= 12 then 20 else 8 end) as v(k)
join seed_accounts a on a.id = ('a0000000-0000-0000-0000-0000000000' || (20 + v.k)::text)::uuid
on conflict (user_id, question_id) do nothing;

-- 시연 계정: demo1은 1~6번, demo2는 7~12번에 투표합니다.
insert into public.votes (user_id, question_id, option_id, created_at)
select
  case when q.n <= 6 then 'a0000000-0000-0000-0000-000000000011'::uuid
       else 'a0000000-0000-0000-0000-000000000012'::uuid end,
  pg_temp.seed_question_id(q.n),
  pg_temp.seed_option_id(q.n, 1),
  now() - make_interval(hours => q.n)
from seed_questions q
where q.n between 1 and 12
on conflict (user_id, question_id) do nothing;

-- 의견 ------------------------------------------------------------------------
-- 고정 id를 써서 다시 실행해도 같은 의견이 두 번 들어가지 않게 합니다.

insert into public.opinions (id, user_id, question_id, option_id, body, is_anonymous, created_at)
values
  -- 시연 계정
  ('d0000000-0000-0000-0000-000000000001', 'a0000000-0000-0000-0000-000000000011',
   pg_temp.seed_question_id(1), pg_temp.seed_option_id(1, 1), '조용한 도서관에서 쉬어야 다음 수업에 집중이 잘 돼요.', false, now() - interval '50 minutes'),
  ('d0000000-0000-0000-0000-000000000002', 'a0000000-0000-0000-0000-000000000011',
   pg_temp.seed_question_id(3), pg_temp.seed_option_id(3, 1), '시험 끝나면 무조건 치킨이죠.', true, now() - interval '40 minutes'),
  ('d0000000-0000-0000-0000-000000000003', 'a0000000-0000-0000-0000-000000000012',
   pg_temp.seed_question_id(8), pg_temp.seed_option_id(8, 1), '협동 게임은 같이 이길 때 제일 재밌어요.', false, now() - interval '30 minutes'),
  ('d0000000-0000-0000-0000-000000000004', 'a0000000-0000-0000-0000-000000000012',
   pg_temp.seed_question_id(10), null, '둘 다 좋아서 고르기 어려웠어요.', true, now() - interval '20 minutes'),
  -- 시연 계정이 투표하지 않은 질문의 의견 (Result 잠김 확인용, PRD 7.3)
  ('d0000000-0000-0000-0000-000000000005', 'a0000000-0000-0000-0000-000000000011',
   pg_temp.seed_question_id(20), null, '저는 항상 전날 시작해서 후회해요.', true, now() - interval '10 minutes'),
  -- 참여자
  ('d0000000-0000-0000-0000-000000000101', 'a0000000-0000-0000-0000-000000000021',
   pg_temp.seed_question_id(1), pg_temp.seed_option_id(1, 2), '카페에서 친구들이랑 수다 떠는 게 최고예요.', false, now() - interval '5 hours'),
  ('d0000000-0000-0000-0000-000000000102', 'a0000000-0000-0000-0000-000000000022',
   pg_temp.seed_question_id(3), pg_temp.seed_option_id(3, 3), '매운 떡볶이로 스트레스를 풀어요.', true, now() - interval '9 hours'),
  ('d0000000-0000-0000-0000-000000000103', 'a0000000-0000-0000-0000-000000000026',
   pg_temp.seed_question_id(4), pg_temp.seed_option_id(4, 2), '여행은 쉬러 가는 거라고 생각해요.', false, now() - interval '12 hours'),
  ('d0000000-0000-0000-0000-000000000104', 'a0000000-0000-0000-0000-000000000025',
   pg_temp.seed_question_id(6), pg_temp.seed_option_id(6, 4), '러닝은 혼자서도 할 수 있어서 좋아요.', false, now() - interval '18 hours'),
  ('d0000000-0000-0000-0000-000000000105', 'a0000000-0000-0000-0000-000000000023',
   pg_temp.seed_question_id(7), null, '마음이 담겨 있으면 뭐든 좋아요.', true, now() - interval '21 hours'),
  ('d0000000-0000-0000-0000-000000000106', 'a0000000-0000-0000-0000-000000000024',
   pg_temp.seed_question_id(8), pg_temp.seed_option_id(8, 2), '이겨야 재밌죠!', false, now() - interval '1 day'),
  ('d0000000-0000-0000-0000-000000000107', 'a0000000-0000-0000-0000-000000000021',
   pg_temp.seed_question_id(9), pg_temp.seed_option_id(9, 3), '동아리 부스 구경하는 재미가 있어요.', true, now() - interval '27 hours'),
  ('d0000000-0000-0000-0000-000000000108', 'a0000000-0000-0000-0000-000000000028',
   pg_temp.seed_question_id(12), pg_temp.seed_option_id(12, 3), '이번 학기에는 꼭 앱 하나 출시하고 싶어요.', false, now() - interval '36 hours'),
  ('d0000000-0000-0000-0000-000000000109', 'a0000000-0000-0000-0000-000000000027',
   pg_temp.seed_question_id(18), pg_temp.seed_option_id(18, 2), '코트가 제일 단정해 보여요.', false, now() - interval '2 days'),
  ('d0000000-0000-0000-0000-000000000110', 'a0000000-0000-0000-0000-000000000028',
   pg_temp.seed_question_id(19), null, '둘 다 써 봤는데 장단점이 있어요.', true, now() - interval '3 days'),
  ('d0000000-0000-0000-0000-000000000111', 'a0000000-0000-0000-0000-000000000022',
   pg_temp.seed_question_id(21), pg_temp.seed_option_id(21, 3), '밤에는 라면 냄새를 이길 수 없어요.', false, now() - interval '3 days'),
  ('d0000000-0000-0000-0000-000000000112', 'a0000000-0000-0000-0000-000000000025',
   pg_temp.seed_question_id(24), pg_temp.seed_option_id(24, 1), '야구장 치킨이 진짜 맛있어요.', true, now() - interval '4 days'),
  ('d0000000-0000-0000-0000-000000000113', 'a0000000-0000-0000-0000-000000000021',
   pg_temp.seed_question_id(35), pg_temp.seed_option_id(35, 1), '돈가스 나오는 날은 줄이 길어요.', false, now() - interval '4 days'),
  ('d0000000-0000-0000-0000-000000000114', 'a0000000-0000-0000-0000-000000000024',
   pg_temp.seed_question_id(36), pg_temp.seed_option_id(36, 4), '주말엔 늦잠이 최고예요.', true, now() - interval '5 days')
on conflict (id) do nothing;

end;
$seed$;
