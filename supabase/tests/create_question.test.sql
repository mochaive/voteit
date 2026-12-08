-- create_question (PRD 6장, 11.3, #9)을 확인합니다. 실행: supabase test db
-- 작성자 A = 1111…, 다른 사용자 B = 2222….
begin;
create extension if not exists pgtap with schema extensions;
select plan(14);

insert into auth.users (id, email) values
  ('11111111-1111-1111-1111-111111111111', 'a@voteit.test'),
  ('22222222-2222-2222-2222-222222222222', 'b@voteit.test');

set local role authenticated;
select set_config('request.jwt.claims', '{"sub":"11111111-1111-1111-1111-111111111111","role":"authenticated"}', true);

-- 저장 -----------------------------------------------------------------------
select set_config('test.question_id',
  public.create_question('  점심 메뉴 골라 주세요  ', '{음식}', array[' 밥 ', '면', '빵', '죽'])::text, true);

select is((select count(*)::int from public.questions where id = current_setting('test.question_id')::uuid), 1,
  'create: 질문이 저장된다');
select is((select title from public.questions where id = current_setting('test.question_id')::uuid), '점심 메뉴 골라 주세요',
  'create: 질문 앞뒤 공백을 지운다');
select is((select author_id from public.questions where id = current_setting('test.question_id')::uuid),
  '11111111-1111-1111-1111-111111111111'::uuid, 'create: 작성자는 호출자다');
select is((select count(*)::int from public.options where question_id = current_setting('test.question_id')::uuid), 4,
  'create: 선택지 4개가 저장된다');
select is(
  (select string_agg(label || ':' || direction, ',' order by position) from public.options
   where question_id = current_setting('test.question_id')::uuid),
  '밥:LEFT,면:RIGHT,빵:UP,죽:DOWN',
  'create: 입력 순서대로 PRD 2.1 방향을 붙이고 공백을 지운다');

-- 2개·3개 방향
select set_config('test.two', public.create_question('둘 중 하나', '{게임,기술}', array['예', '아니요'])::text, true);
select set_config('test.three', public.create_question('셋 중 하나', '{여행}', array['산', '바다', '도시'])::text, true);
select is(
  (select string_agg(direction, ',' order by position) from public.options
   where question_id = current_setting('test.two')::uuid),
  'LEFT,RIGHT', 'create: 선택지 2개는 LEFT, RIGHT');
select is(
  (select string_agg(direction, ',' order by position) from public.options
   where question_id = current_setting('test.three')::uuid),
  'LEFT,RIGHT,UP', 'create: 선택지 3개는 LEFT, RIGHT, UP');

-- 입력 검사: 실패하면 질문도 남지 않는다 --------------------------------------
select throws_ok($$ select public.create_question('하나만 있음', '{음식}', array['예']) $$,
  '23514', null, 'reject: 선택지 1개');
select throws_ok($$ select public.create_question('다섯 개 있음', '{음식}', array['1', '2', '3', '4', '5']) $$,
  '23514', null, 'reject: 선택지 5개');
select throws_ok($$ select public.create_question('빈 선택지', '{음식}', array['예', '  ']) $$,
  '23514', null, 'reject: 빈 선택지');
select throws_ok($$ select public.create_question('긴 선택지', '{음식}', array['예', repeat('가', 21)]) $$,
  '23514', null, 'reject: 20자 넘는 선택지');
select throws_ok($$ select public.create_question('중복 선택지', '{음식}', array['예', ' 예 ']) $$,
  '23514', null, 'reject: 같은 선택지');
select throws_ok($$ select public.create_question('짧음', '{음식}', array['예', '아니요']) $$,
  '23514', null, 'reject: 질문 5자 미만 (테이블 check)');

-- 로그인하지 않으면 호출할 수 없다 -------------------------------------------
set local role anon;
select throws_ok($$ select public.create_question('비로그인 질문', '{음식}', array['예', '아니요']) $$,
  '42501', null, 'anon: 실행 권한이 없다');

reset role;
select * from finish();
rollback;
