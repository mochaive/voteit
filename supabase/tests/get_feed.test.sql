-- get_feed (PRD 5.3, 11.3, #6)를 확인합니다. 실행: supabase test db
-- 사용자 A = 1111…(관심사 음식·게임), B = 2222…(질문 작성자).
-- B의 질문과 A 기준 예상 순서:
--   f1 {음식,게임} 11-01  겹침 2  → 1번
--   f2 {음식}      11-03  겹침 1  → 2번 (겹침이 같으면 최신순)
--   f3 {게임}      11-02  겹침 1  → 3번
--   f4 {여행}      11-05  겹침 0  → 4번 (겹치지 않아도 나옴, D3)
--   f5 {음식}      A가 투표       → 제외
--   f6 {음식}      A가 건너뜀     → 제외
--   fa {음식}      A가 작성       → 제외 (D2)
begin;
create extension if not exists pgtap with schema extensions;
select plan(12);

insert into auth.users (id, email) values
  ('11111111-1111-1111-1111-111111111111', 'a@voteit.test'),
  ('22222222-2222-2222-2222-222222222222', 'b@voteit.test');

set local role authenticated;

-- A: 관심사 저장, 질문 하나 작성 -------------------------------------------------
select set_config('request.jwt.claims', '{"sub":"11111111-1111-1111-1111-111111111111","role":"authenticated"}', true);
update public.profiles set nickname = 'A', interests = '{음식,게임}'
  where id = '11111111-1111-1111-1111-111111111111';
insert into public.questions (id, title, interests, created_at) values
  ('fa000000-0000-0000-0000-000000000000', 'A가 만든 질문', '{음식}', '2026-11-06');

-- B: 질문 작성 ------------------------------------------------------------------
select set_config('request.jwt.claims', '{"sub":"22222222-2222-2222-2222-222222222222","role":"authenticated"}', true);
insert into public.questions (id, title, interests, created_at) values
  ('f1000000-0000-0000-0000-000000000000', '질문 하나입니다', '{음식,게임}', '2026-11-01'),
  ('f2000000-0000-0000-0000-000000000000', '질문 둘입니다', '{음식}', '2026-11-03'),
  ('f3000000-0000-0000-0000-000000000000', '질문 셋입니다', '{게임}', '2026-11-02'),
  ('f4000000-0000-0000-0000-000000000000', '질문 넷입니다', '{여행}', '2026-11-05'),
  ('f5000000-0000-0000-0000-000000000000', '질문 다섯입니다', '{음식}', '2026-11-04'),
  ('f6000000-0000-0000-0000-000000000000', '질문 여섯입니다', '{음식}', '2026-11-04');
insert into public.options (id, question_id, position, label, direction) values
  ('f5000000-0000-0000-0000-000000000001', 'f5000000-0000-0000-0000-000000000000', 1, '예', 'LEFT'),
  ('f5000000-0000-0000-0000-000000000002', 'f5000000-0000-0000-0000-000000000000', 2, '아니요', 'RIGHT');

-- A: f5 투표, f6 건너뛰기 -----------------------------------------------------------
select set_config('request.jwt.claims', '{"sub":"11111111-1111-1111-1111-111111111111","role":"authenticated"}', true);
insert into public.votes (question_id, option_id)
  values ('f5000000-0000-0000-0000-000000000000', 'f5000000-0000-0000-0000-000000000001');
insert into public.skips (question_id) values ('f6000000-0000-0000-0000-000000000000');

-- 대상과 순서 -------------------------------------------------------------------
select is(
  array(select id from public.get_feed()),
  array['f1000000-0000-0000-0000-000000000000', 'f2000000-0000-0000-0000-000000000000',
        'f3000000-0000-0000-0000-000000000000', 'f4000000-0000-0000-0000-000000000000']::uuid[],
  'order: 투표·건너뛰기·내 질문을 빼고, 겹치는 관심사 수 → 최신순으로 돌려준다'
);
select is(
  array(select id from public.get_feed(exclude_ids => '{f2000000-0000-0000-0000-000000000000}')),
  array['f1000000-0000-0000-0000-000000000000', 'f3000000-0000-0000-0000-000000000000',
        'f4000000-0000-0000-0000-000000000000']::uuid[],
  'exclude_ids: 들고 있는 질문은 결과에서 빠진다'
);
select is(
  array(select id from public.get_feed("limit" => 2)),
  array['f1000000-0000-0000-0000-000000000000', 'f2000000-0000-0000-0000-000000000000']::uuid[],
  'limit: 최대 limit개만 돌려준다'
);

-- focus_question_id ---------------------------------------------------------------
select is(
  array(select id from public.get_feed(focus_question_id => 'f4000000-0000-0000-0000-000000000000')),
  array['f4000000-0000-0000-0000-000000000000', 'f1000000-0000-0000-0000-000000000000',
        'f2000000-0000-0000-0000-000000000000', 'f3000000-0000-0000-0000-000000000000']::uuid[],
  'focus: exclude_ids가 비어 있으면 focus 질문을 맨 앞에 둔다'
);
select is(
  array(select id from public.get_feed(
    exclude_ids => '{f1000000-0000-0000-0000-000000000000}',
    focus_question_id => 'f4000000-0000-0000-0000-000000000000')),
  array['f2000000-0000-0000-0000-000000000000', 'f3000000-0000-0000-0000-000000000000',
        'f4000000-0000-0000-0000-000000000000']::uuid[],
  'focus: exclude_ids가 있으면(다음 묶음) focus를 무시한다'
);
select is(
  array(select id from public.get_feed(focus_question_id => 'f5000000-0000-0000-0000-000000000000')),
  array['f1000000-0000-0000-0000-000000000000', 'f2000000-0000-0000-0000-000000000000',
        'f3000000-0000-0000-0000-000000000000', 'f4000000-0000-0000-0000-000000000000']::uuid[],
  'focus: 이미 투표한 질문은 focus여도 나오지 않는다'
);

-- 중복 투표·건너뛰기 ----------------------------------------------------------------
-- 앱(SupabaseFeedRepository)은 23505를 성공으로 처리합니다 (PRD 5.5 3-b).
select throws_ok(
  $$insert into public.votes (question_id, option_id)
    values ('f5000000-0000-0000-0000-000000000000', 'f5000000-0000-0000-0000-000000000002')$$,
  '23505', null, 'vote: 같은 질문에 다시 투표하면 unique_violation(23505)이 난다'
);
select is(
  (select count(*) from public.votes
   where user_id = '11111111-1111-1111-1111-111111111111'
     and question_id = 'f5000000-0000-0000-0000-000000000000'),
  1::bigint,
  'vote: 같은 질문에 두 번 투표해도 행이 하나만 남는다'
);
select throws_ok(
  $$insert into public.skips (question_id) values ('f6000000-0000-0000-0000-000000000000')$$,
  '23505', null, 'skip: 같은 질문을 다시 건너뛰면 unique_violation(23505)이 난다'
);

-- 다른 사용자 기준 -------------------------------------------------------------------
select set_config('request.jwt.claims', '{"sub":"22222222-2222-2222-2222-222222222222","role":"authenticated"}', true);
select is(
  array(select id from public.get_feed()),
  array['fa000000-0000-0000-0000-000000000000']::uuid[],
  'invoker: B에게는 B의 질문이 빠지고, A의 투표·건너뛰기가 영향을 주지 않는다'
);

-- 권한 --------------------------------------------------------------------------
reset role;
select ok(
  not has_function_privilege('anon', 'public.get_feed(integer, uuid[], uuid)', 'execute'),
  'grant: anon은 get_feed를 실행할 수 없다'
);
select ok(
  has_function_privilege('authenticated', 'public.get_feed(integer, uuid[], uuid)', 'execute'),
  'grant: authenticated는 get_feed를 실행할 수 있다'
);

select * from finish();
rollback;
