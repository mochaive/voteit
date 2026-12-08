-- list_my_questions (PRD 7장, 11.3, #11)를 확인합니다. 실행: supabase test db
-- 작성자 W = 3333…(질문 2개), 다른 작성자 X = 5555…(질문 1개), 투표자 A = 1111…, B = 2222….
begin;
create extension if not exists pgtap with schema extensions;
select plan(8);

insert into auth.users (id, email) values
  ('11111111-1111-1111-1111-111111111111', 'a@voteit.test'),
  ('22222222-2222-2222-2222-222222222222', 'b@voteit.test'),
  ('33333333-3333-3333-3333-333333333333', 'w@voteit.test'),
  ('55555555-5555-5555-5555-555555555555', 'x@voteit.test');

set local role authenticated;

select set_config('request.jwt.claims', '{"sub":"33333333-3333-3333-3333-333333333333","role":"authenticated"}', true);
insert into public.questions (id, title, interests, created_at) values
  ('d1000000-0000-0000-0000-000000000000', '먼저 만든 질문', '{음식}', now() - interval '1 day'),
  ('d2000000-0000-0000-0000-000000000000', '나중에 만든 질문', '{게임}', now());
insert into public.options (id, question_id, position, label, direction) values
  ('d1000000-0000-0000-0000-000000000001', 'd1000000-0000-0000-0000-000000000000', 1, '예', 'LEFT'),
  ('d1000000-0000-0000-0000-000000000002', 'd1000000-0000-0000-0000-000000000000', 2, '아니요', 'RIGHT'),
  ('d2000000-0000-0000-0000-000000000001', 'd2000000-0000-0000-0000-000000000000', 1, '예', 'LEFT'),
  ('d2000000-0000-0000-0000-000000000002', 'd2000000-0000-0000-0000-000000000000', 2, '아니요', 'RIGHT');

select set_config('request.jwt.claims', '{"sub":"55555555-5555-5555-5555-555555555555","role":"authenticated"}', true);
insert into public.questions (id, title, interests) values ('d3000000-0000-0000-0000-000000000000', '남이 만든 질문', '{여행}');
insert into public.options (id, question_id, position, label, direction) values
  ('d3000000-0000-0000-0000-000000000001', 'd3000000-0000-0000-0000-000000000000', 1, '예', 'LEFT'),
  ('d3000000-0000-0000-0000-000000000002', 'd3000000-0000-0000-0000-000000000000', 2, '아니요', 'RIGHT');

select set_config('request.jwt.claims', '{"sub":"11111111-1111-1111-1111-111111111111","role":"authenticated"}', true);
insert into public.votes (question_id, option_id) values
  ('d1000000-0000-0000-0000-000000000000', 'd1000000-0000-0000-0000-000000000001'),
  ('d3000000-0000-0000-0000-000000000000', 'd3000000-0000-0000-0000-000000000001');
select set_config('request.jwt.claims', '{"sub":"22222222-2222-2222-2222-222222222222","role":"authenticated"}', true);
insert into public.votes (question_id, option_id)
  values ('d1000000-0000-0000-0000-000000000000', 'd1000000-0000-0000-0000-000000000002');

-- 작성자 (W) --------------------------------------------------------------------
select set_config('request.jwt.claims', '{"sub":"33333333-3333-3333-3333-333333333333","role":"authenticated"}', true);
select is(jsonb_array_length(public.list_my_questions()), 2, 'author: 내가 만든 질문 2개만 돌려준다');
select is(public.list_my_questions() -> 0 ->> 'title', '나중에 만든 질문', 'author: 최신순이다');
select is((public.list_my_questions() -> 1 ->> 'participant_count')::int, 2, 'author: 남의 투표까지 센 참여 수');
select is((public.list_my_questions() -> 0 ->> 'participant_count')::int, 0, 'author: 투표 없는 질문은 0명');
select is(
  (select count(*)::int from jsonb_array_elements(public.list_my_questions()) e where e ->> 'id' = 'd3000000-0000-0000-0000-000000000000'),
  0, 'author: 남이 만든 질문은 없다');

-- 질문이 없는 사람 (A) ------------------------------------------------------------
select set_config('request.jwt.claims', '{"sub":"11111111-1111-1111-1111-111111111111","role":"authenticated"}', true);
select is(public.list_my_questions(), '[]'::jsonb, 'none: 만든 질문이 없으면 빈 목록');

-- 로그인하지 않음 ----------------------------------------------------------------
select set_config('request.jwt.claims', '', true);
select throws_ok($$select public.list_my_questions()$$, '42501', null, 'no session: 호출자를 확인할 수 없으면 거부한다');
set local role anon;
select throws_ok($$select public.list_my_questions()$$, '42501', null, 'anon: 실행 권한이 없다');

reset role;
select * from finish();
rollback;
