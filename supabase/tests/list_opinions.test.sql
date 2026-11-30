-- list_opinions (PRD 2.2, 2.3, 9.2, 11.3, #10)를 확인합니다. 실행: supabase test db
-- 작성자 W = 3333…(투표 안 함), 투표자 A = 1111…, B = 2222…, 투표 안 한 C = 4444….
-- 질문 O(W 작성). A가 실명 의견 1개와 익명 의견 1개, C가 투표 없이 의견 1개를 남깁니다.
begin;
create extension if not exists pgtap with schema extensions;
select plan(14);

insert into auth.users (id, email) values
  ('11111111-1111-1111-1111-111111111111', 'a@voteit.test'),
  ('22222222-2222-2222-2222-222222222222', 'b@voteit.test'),
  ('33333333-3333-3333-3333-333333333333', 'w@voteit.test'),
  ('44444444-4444-4444-4444-444444444444', 'c@voteit.test');
update public.profiles set nickname = '에이' where id = '11111111-1111-1111-1111-111111111111';

set local role authenticated;

select set_config('request.jwt.claims', '{"sub":"33333333-3333-3333-3333-333333333333","role":"authenticated"}', true);
insert into public.questions (id, title, interests) values
  ('f1000000-0000-0000-0000-000000000000', '의견 확인 질문', '{음식}'),
  ('f2000000-0000-0000-0000-000000000000', '의견 많은 질문', '{게임}');
insert into public.options (id, question_id, position, label, direction) values
  ('f1000000-0000-0000-0000-000000000001', 'f1000000-0000-0000-0000-000000000000', 1, '밥', 'LEFT'),
  ('f1000000-0000-0000-0000-000000000002', 'f1000000-0000-0000-0000-000000000000', 2, '면', 'RIGHT'),
  ('f2000000-0000-0000-0000-000000000001', 'f2000000-0000-0000-0000-000000000000', 1, '예', 'LEFT'),
  ('f2000000-0000-0000-0000-000000000002', 'f2000000-0000-0000-0000-000000000000', 2, '아니요', 'RIGHT');

select set_config('request.jwt.claims', '{"sub":"11111111-1111-1111-1111-111111111111","role":"authenticated"}', true);
insert into public.votes (question_id, option_id) values
  ('f1000000-0000-0000-0000-000000000000', 'f1000000-0000-0000-0000-000000000001'),
  ('f2000000-0000-0000-0000-000000000000', 'f2000000-0000-0000-0000-000000000001');
insert into public.opinions (question_id, option_id, body, is_anonymous, created_at) values
  ('f1000000-0000-0000-0000-000000000000', 'f1000000-0000-0000-0000-000000000001', '실명 의견', false, now() - interval '2 minutes'),
  ('f1000000-0000-0000-0000-000000000000', null, '익명 의견', true, now() - interval '1 minute');
insert into public.opinions (question_id, body, is_anonymous, created_at)
  select 'f2000000-0000-0000-0000-000000000000', '의견 ' || n, false, now() - make_interval(secs => n)
  from generate_series(1, 101) as n;

select set_config('request.jwt.claims', '{"sub":"22222222-2222-2222-2222-222222222222","role":"authenticated"}', true);
insert into public.votes (question_id, option_id)
  values ('f1000000-0000-0000-0000-000000000000', 'f1000000-0000-0000-0000-000000000002');

select set_config('request.jwt.claims', '{"sub":"44444444-4444-4444-4444-444444444444","role":"authenticated"}', true);
insert into public.opinions (question_id, body, is_anonymous, created_at)
  values ('f1000000-0000-0000-0000-000000000000', '투표 전 의견', true, now());

-- 다른 투표자 (B) ------------------------------------------------------------------
select set_config('request.jwt.claims', '{"sub":"22222222-2222-2222-2222-222222222222","role":"authenticated"}', true);
select is(jsonb_array_length(public.list_opinions('f1000000-0000-0000-0000-000000000000')), 3,
  'voter: 투표한 사람은 의견 3개를 모두 본다');
select is(public.list_opinions('f1000000-0000-0000-0000-000000000000') -> 0 ->> 'body', '투표 전 의견',
  'voter: 최신순이다');
select is(public.list_opinions('f1000000-0000-0000-0000-000000000000') -> 1 ->> 'body', '익명 의견',
  'voter: 두 번째는 익명 의견');
select is(public.list_opinions('f1000000-0000-0000-0000-000000000000') -> 1 ? 'user_id', false,
  'anonymous: 익명 의견에는 user_id 키가 없다');
select is(public.list_opinions('f1000000-0000-0000-0000-000000000000') -> 1 ? 'nickname', false,
  'anonymous: 익명 의견에는 nickname 키가 없다');
select is(
  (select count(*)::int from jsonb_array_elements(public.list_opinions('f1000000-0000-0000-0000-000000000000')) e
   where e ? 'user_id'),
  1, 'anonymous: 작성자 정보가 있는 항목은 실명 의견 하나뿐이다');
select is(public.list_opinions('f1000000-0000-0000-0000-000000000000') -> 2 ->> 'nickname', '에이',
  'named: 실명 의견에는 닉네임이 있다');
select is(public.list_opinions('f1000000-0000-0000-0000-000000000000') -> 2 ->> 'option_id',
  'f1000000-0000-0000-0000-000000000001', 'named: 연결한 선택지가 있다');

-- 작성자 (W, 투표 안 함) ---------------------------------------------------------
select set_config('request.jwt.claims', '{"sub":"33333333-3333-3333-3333-333333333333","role":"authenticated"}', true);
select is(jsonb_array_length(public.list_opinions('f1000000-0000-0000-0000-000000000000')), 3,
  'author: 작성자는 투표하지 않아도 의견을 본다');
select is(jsonb_array_length(public.list_opinions('f2000000-0000-0000-0000-000000000000')), 100,
  'author: 최대 100개');

-- 투표 안 한 사람 (C) ----------------------------------------------------------
select set_config('request.jwt.claims', '{"sub":"44444444-4444-4444-4444-444444444444","role":"authenticated"}', true);
select is(public.list_opinions('f1000000-0000-0000-0000-000000000000'), '[]'::jsonb,
  'locked: 권한이 없으면 빈 목록 (자기 의견이 있어도)');
select is(public.list_opinions('f9000000-0000-0000-0000-000000000000'), '[]'::jsonb,
  'missing: 없는 질문은 빈 목록');

-- 로그인하지 않음 ----------------------------------------------------------------
select set_config('request.jwt.claims', '', true);
select throws_ok($$select public.list_opinions('f1000000-0000-0000-0000-000000000000')$$, '42501', null,
  'no session: 호출자를 확인할 수 없으면 거부한다');
set local role anon;
select throws_ok($$select public.list_opinions('f1000000-0000-0000-0000-000000000000')$$, '42501', null,
  'anon: 실행 권한이 없다');

reset role;
select * from finish();
rollback;
