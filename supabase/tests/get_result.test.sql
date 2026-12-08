-- get_result (PRD 2.2, 9장, 11.3, #7)를 확인합니다. 실행: supabase test db
-- 작성자 W = 3333…, 투표자 A = 1111…(LEFT 투표), B = 2222…(RIGHT 투표), 투표 안 한 C = 4444….
-- 질문 R(W 작성, 선택지 3개), 투표 없는 질문 E(W 작성).
begin;
create extension if not exists pgtap with schema extensions;
select plan(18);

insert into auth.users (id, email) values
  ('11111111-1111-1111-1111-111111111111', 'a@voteit.test'),
  ('22222222-2222-2222-2222-222222222222', 'b@voteit.test'),
  ('33333333-3333-3333-3333-333333333333', 'w@voteit.test'),
  ('44444444-4444-4444-4444-444444444444', 'c@voteit.test');

set local role authenticated;

select set_config('request.jwt.claims', '{"sub":"33333333-3333-3333-3333-333333333333","role":"authenticated"}', true);
insert into public.questions (id, title, interests) values
  ('e1000000-0000-0000-0000-000000000000', '결과 확인 질문', '{음식}'),
  ('e2000000-0000-0000-0000-000000000000', '투표 없는 질문', '{게임}');
insert into public.options (id, question_id, position, label, direction) values
  ('e1000000-0000-0000-0000-000000000003', 'e1000000-0000-0000-0000-000000000000', 3, '둘 다', 'UP'),
  ('e1000000-0000-0000-0000-000000000001', 'e1000000-0000-0000-0000-000000000000', 1, '밥', 'LEFT'),
  ('e1000000-0000-0000-0000-000000000002', 'e1000000-0000-0000-0000-000000000000', 2, '면', 'RIGHT'),
  ('e2000000-0000-0000-0000-000000000001', 'e2000000-0000-0000-0000-000000000000', 1, '예', 'LEFT'),
  ('e2000000-0000-0000-0000-000000000002', 'e2000000-0000-0000-0000-000000000000', 2, '아니요', 'RIGHT');

select set_config('request.jwt.claims', '{"sub":"11111111-1111-1111-1111-111111111111","role":"authenticated"}', true);
insert into public.votes (question_id, option_id)
  values ('e1000000-0000-0000-0000-000000000000', 'e1000000-0000-0000-0000-000000000001');
insert into public.opinions (question_id, option_id, body, is_anonymous)
  values ('e1000000-0000-0000-0000-000000000000', null, '익명 의견입니다', true);

select set_config('request.jwt.claims', '{"sub":"22222222-2222-2222-2222-222222222222","role":"authenticated"}', true);
insert into public.votes (question_id, option_id)
  values ('e1000000-0000-0000-0000-000000000000', 'e1000000-0000-0000-0000-000000000002');

-- 투표한 사람 (A) -----------------------------------------------------------------
select set_config('request.jwt.claims', '{"sub":"11111111-1111-1111-1111-111111111111","role":"authenticated"}', true);
select is((public.get_result('e1000000-0000-0000-0000-000000000000') ->> 'locked')::boolean, false,
  'voter: 투표한 사람은 결과를 본다');
select is(public.get_result('e1000000-0000-0000-0000-000000000000') -> 'counts',
  '[{"option_id": "e1000000-0000-0000-0000-000000000001", "count": 1},
    {"option_id": "e1000000-0000-0000-0000-000000000002", "count": 1},
    {"option_id": "e1000000-0000-0000-0000-000000000003", "count": 0}]'::jsonb,
  'voter: 선택지별 표 수를 position 순으로 돌려주고, 표가 없는 선택지는 0이다');
select is((public.get_result('e1000000-0000-0000-0000-000000000000') ->> 'participant_count')::int, 2,
  'voter: 참여 수는 다른 사람의 투표까지 센다 (RLS를 넘어 집계)');
select is(public.get_result('e1000000-0000-0000-0000-000000000000') ->> 'my_option_id',
  'e1000000-0000-0000-0000-000000000001', 'voter: 내 선택을 돌려준다');
select is((public.get_result('e1000000-0000-0000-0000-000000000000') ->> 'opinion_count')::int, 1,
  'voter: 의견 수를 돌려준다');
select is(
  array(select o ->> 'position' from jsonb_array_elements(
    public.get_result('e1000000-0000-0000-0000-000000000000') -> 'question' -> 'options') o),
  array['1', '2', '3'],
  'voter: question.options는 position 순이다');

-- 다른 투표자 (B): 자기 선택만 보인다 --------------------------------------------------
select set_config('request.jwt.claims', '{"sub":"22222222-2222-2222-2222-222222222222","role":"authenticated"}', true);
select is(public.get_result('e1000000-0000-0000-0000-000000000000') ->> 'my_option_id',
  'e1000000-0000-0000-0000-000000000002', 'other account: B에게는 B의 선택이 보이고 A의 선택은 보이지 않는다');
select is(public.get_result('e1000000-0000-0000-0000-000000000000')::text like '%11111111-1111-1111-1111-111111111111%', false,
  'other account: 응답에 다른 사용자(익명 의견 작성자 A)의 ID가 없다');

-- 작성자 (W): 투표하지 않아도 본다 ---------------------------------------------------
select set_config('request.jwt.claims', '{"sub":"33333333-3333-3333-3333-333333333333","role":"authenticated"}', true);
select is((public.get_result('e1000000-0000-0000-0000-000000000000') ->> 'locked')::boolean, false,
  'author: 작성자는 투표하지 않아도 결과를 본다');
select ok(public.get_result('e1000000-0000-0000-0000-000000000000') -> 'my_option_id' = 'null'::jsonb,
  'author: 투표하지 않은 작성자의 my_option_id는 null이다');
select is((public.get_result('e2000000-0000-0000-0000-000000000000') ->> 'participant_count')::int, 0,
  'author: 투표가 없으면 참여 수 0');

-- 투표하지 않은 사람 (C): 잠김 ------------------------------------------------------
select set_config('request.jwt.claims', '{"sub":"44444444-4444-4444-4444-444444444444","role":"authenticated"}', true);
select is((public.get_result('e1000000-0000-0000-0000-000000000000') ->> 'locked')::boolean, true,
  'locked: 투표하지 않은 사람은 잠김을 받는다');
select is(
  (select array_agg(k order by k) from jsonb_object_keys(public.get_result('e1000000-0000-0000-0000-000000000000')) k),
  array['locked', 'question'],
  'locked: 잠김에는 표 수·참여 수·내 선택·의견 수가 없다');
select is(public.get_result('e1000000-0000-0000-0000-000000000000') -> 'question' ->> 'title', '결과 확인 질문',
  'locked: 질문 제목과 선택지는 돌려준다');

-- 질문 없음 ---------------------------------------------------------------------------
select ok(public.get_result('e9999999-0000-0000-0000-000000000000') is null,
  'not found: 없는 질문은 null');

-- 권한 --------------------------------------------------------------------------------
select set_config('request.jwt.claims', '{"role":"anon"}', true);
select throws_ok($$select public.get_result('e1000000-0000-0000-0000-000000000000')$$, '42501', null,
  'auth: auth.uid()가 없으면 거부한다');
reset role;
select ok(
  not has_function_privilege('anon', 'public.get_result(uuid)', 'execute'),
  'grant: anon은 get_result를 실행할 수 없다');
select ok(
  (select prosecdef and proconfig @> array['search_path=""'] from pg_proc where oid = 'public.get_result(uuid)'::regprocedure),
  'definer: security definer이고 search_path가 빈 값이다');

select * from finish();
rollback;
