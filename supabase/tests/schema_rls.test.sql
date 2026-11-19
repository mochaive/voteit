-- PRD 11.1 제약, PRD 11.2 RLS, 가입 트리거를 확인합니다. 실행: supabase test db
-- 사용자 A = 1111…, B = 2222…. 질문 QA(A 작성) = a…01, QB(B 작성) = b…01.
begin;
create extension if not exists pgtap with schema extensions;
select plan(51);

-- 가입 ------------------------------------------------------------------------
-- 테스트 연결(postgres)은 supabase_auth_admin으로 바꿀 수 없으므로 postgres로 auth.users에 넣습니다.
-- supabase_auth_admin 경로(실제 GoTrue 가입)는 PR 본문의 curl 확인으로 봅니다.
insert into auth.users (id, email) values
  ('11111111-1111-1111-1111-111111111111', 'a@voteit.test'),
  ('22222222-2222-2222-2222-222222222222', 'b@voteit.test');

select is(
  (select count(*) from public.profiles
   where id in ('11111111-1111-1111-1111-111111111111', '22222222-2222-2222-2222-222222222222')
     and nickname is null),
  2::bigint,
  'signup: 가입하면 nickname이 null인 profiles 행이 생긴다'
);

-- 준비: A와 B가 질문을 하나씩 만듭니다 ------------------------------------------
set local role authenticated;
select set_config('request.jwt.claims', '{"sub":"11111111-1111-1111-1111-111111111111","role":"authenticated"}', true);
insert into public.questions (id, title, interests)
  values ('a0000000-0000-0000-0000-000000000001', '점심 메뉴', '{음식,학교생활}');  -- 제목 5자, 관심사 2개
insert into public.options (id, question_id, position, label, direction) values
  ('a0000000-0000-0000-0000-000000000011', 'a0000000-0000-0000-0000-000000000001', 1, '밥', 'LEFT'),
  ('a0000000-0000-0000-0000-000000000012', 'a0000000-0000-0000-0000-000000000001', 2, '면', 'RIGHT');

select set_config('request.jwt.claims', '{"sub":"22222222-2222-2222-2222-222222222222","role":"authenticated"}', true);
insert into public.questions (id, title, interests)
  values ('b0000000-0000-0000-0000-000000000001', repeat('가', 80), '{게임}');  -- 제목 80자, 관심사 1개
insert into public.options (id, question_id, position, label, direction) values
  ('b0000000-0000-0000-0000-000000000011', 'b0000000-0000-0000-0000-000000000001', 1, '예', 'LEFT'),
  ('b0000000-0000-0000-0000-000000000012', 'b0000000-0000-0000-0000-000000000001', 2, '아니요', 'RIGHT');

-- 쓰기: A가 자기 이름으로 추가합니다 ---------------------------------------------
select set_config('request.jwt.claims', '{"sub":"11111111-1111-1111-1111-111111111111","role":"authenticated"}', true);
select lives_ok(
  $$insert into public.votes (question_id, option_id)
    values ('b0000000-0000-0000-0000-000000000001', 'b0000000-0000-0000-0000-000000000011')$$,
  'write: A는 자기 이름으로 투표를 추가할 수 있다'
);
select lives_ok(
  $$insert into public.skips (question_id) values ('b0000000-0000-0000-0000-000000000001')$$,
  'write: A는 자기 이름으로 건너뛰기를 추가할 수 있다'
);
select lives_ok(
  $$insert into public.opinions (question_id, option_id, body, is_anonymous)
    values ('b0000000-0000-0000-0000-000000000001', 'b0000000-0000-0000-0000-000000000011', repeat('의', 300), true)$$,
  'write: A는 자기 이름으로 의견(300자)을 추가할 수 있다'
);

-- 읽기: B는 A의 행을 읽을 수 없습니다 -------------------------------------------
select set_config('request.jwt.claims', '{"sub":"22222222-2222-2222-2222-222222222222","role":"authenticated"}', true);
select is((select count(*) from public.votes where user_id = '11111111-1111-1111-1111-111111111111'), 0::bigint,
  'read: B는 A의 votes를 읽을 수 없다');
select is((select count(*) from public.skips where user_id = '11111111-1111-1111-1111-111111111111'), 0::bigint,
  'read: B는 A의 skips를 읽을 수 없다');
select is((select count(*) from public.opinions where user_id = '11111111-1111-1111-1111-111111111111'), 0::bigint,
  'read: B는 A의 opinions를 읽을 수 없다');
select is((select count(*) from public.profiles where id = '11111111-1111-1111-1111-111111111111'), 0::bigint,
  'read: B는 A의 profiles를 읽을 수 없다');
select is((select count(*) from public.profiles), 1::bigint,
  'read: B는 profiles에서 자기 행 하나만 읽는다');
select is((select count(*) from public.questions where id = 'a0000000-0000-0000-0000-000000000001'), 1::bigint,
  'read: B는 A의 질문을 읽을 수 있다');
select is((select count(*) from public.options where question_id = 'a0000000-0000-0000-0000-000000000001'), 2::bigint,
  'read: B는 A의 선택지를 읽을 수 있다');
with u as (
  update public.profiles set nickname = 'hacked' where id = '11111111-1111-1111-1111-111111111111' returning 1
)
select is(count(*), 0::bigint, 'write: B는 A의 profiles를 수정할 수 없다') from u;

-- 읽기: A는 자기 행을 읽습니다 ---------------------------------------------------
select set_config('request.jwt.claims', '{"sub":"11111111-1111-1111-1111-111111111111","role":"authenticated"}', true);
select is((select count(*) from public.votes), 1::bigint, 'read: A는 자기 votes를 읽는다');
select is((select count(*) from public.skips), 1::bigint, 'read: A는 자기 skips를 읽는다');
select is((select count(*) from public.opinions), 1::bigint, 'read: A는 자기 opinions를 읽는다');
select is((select nickname from public.profiles where id = '11111111-1111-1111-1111-111111111111'), null,
  'read: A는 자기 profiles를 읽고, B의 수정 시도 뒤에도 nickname은 null이다');
with u as (
  update public.profiles set nickname = '에이', interests = '{음식}'
  where id = '11111111-1111-1111-1111-111111111111' returning 1
)
select is(count(*), 1::bigint, 'write: A는 자기 profiles를 수정할 수 있다') from u;

-- 쓰기: B는 A의 이름으로 추가하거나 A의 질문에 선택지를 더할 수 없습니다 ------------
select set_config('request.jwt.claims', '{"sub":"22222222-2222-2222-2222-222222222222","role":"authenticated"}', true);
select throws_ok(
  $$insert into public.votes (user_id, question_id, option_id)
    values ('11111111-1111-1111-1111-111111111111', 'a0000000-0000-0000-0000-000000000001', 'a0000000-0000-0000-0000-000000000011')$$,
  '42501', null, 'write: B는 A의 이름으로 투표를 추가할 수 없다');
select throws_ok(
  $$insert into public.skips (user_id, question_id)
    values ('11111111-1111-1111-1111-111111111111', 'a0000000-0000-0000-0000-000000000001')$$,
  '42501', null, 'write: B는 A의 이름으로 건너뛰기를 추가할 수 없다');
select throws_ok(
  $$insert into public.opinions (user_id, question_id, body, is_anonymous)
    values ('11111111-1111-1111-1111-111111111111', 'a0000000-0000-0000-0000-000000000001', '대리 작성', false)$$,
  '42501', null, 'write: B는 A의 이름으로 의견을 추가할 수 없다');
select throws_ok(
  $$insert into public.options (question_id, position, label, direction)
    values ('a0000000-0000-0000-0000-000000000001', 3, '끼어들기', 'UP')$$,
  '42501', null, 'write: B는 A의 질문에 선택지를 추가할 수 없다');
select throws_ok(
  $$insert into public.questions (author_id, title, interests)
    values ('11111111-1111-1111-1111-111111111111', '대리 작성 질문', '{기술}')$$,
  '42501', null, 'write: B는 A를 작성자로 질문을 추가할 수 없다');
select throws_ok(
  $$update public.votes set option_id = 'b0000000-0000-0000-0000-000000000012'
    where user_id = '11111111-1111-1111-1111-111111111111'$$,
  '42501', null, 'write: B는 votes를 수정할 수 없다');
select throws_ok(
  $$delete from public.votes where user_id = '11111111-1111-1111-1111-111111111111'$$,
  '42501', null, 'write: B는 votes를 삭제할 수 없다');
select throws_ok(
  $$update public.opinions set body = '수정' where user_id = '11111111-1111-1111-1111-111111111111'$$,
  '42501', null, 'write: B는 opinions를 수정할 수 없다');
select throws_ok(
  $$delete from public.opinions where user_id = '11111111-1111-1111-1111-111111111111'$$,
  '42501', null, 'write: B는 opinions를 삭제할 수 없다');

-- 쓰기: 작성자 본인도 투표와 의견을 수정·삭제할 수 없습니다 --------------------------
select set_config('request.jwt.claims', '{"sub":"11111111-1111-1111-1111-111111111111","role":"authenticated"}', true);
select throws_ok(
  $$update public.votes set option_id = 'b0000000-0000-0000-0000-000000000012'$$,
  '42501', null, 'write: A는 자기 votes를 수정할 수 없다');
select throws_ok($$delete from public.votes$$, '42501', null, 'write: A는 자기 votes를 삭제할 수 없다');
select throws_ok($$update public.opinions set body = '수정'$$, '42501', null, 'write: A는 자기 opinions를 수정할 수 없다');
select throws_ok($$delete from public.opinions$$, '42501', null, 'write: A는 자기 opinions를 삭제할 수 없다');

-- anon은 아무 테이블도 읽을 수 없습니다 --------------------------------------------
set local role anon;
select set_config('request.jwt.claims', '', true);
select throws_ok($$select 1 from public.profiles$$, '42501', null, 'anon: profiles를 읽을 수 없다');
select throws_ok($$select 1 from public.questions$$, '42501', null, 'anon: questions를 읽을 수 없다');
select throws_ok($$select 1 from public.options$$, '42501', null, 'anon: options를 읽을 수 없다');
select throws_ok($$select 1 from public.votes$$, '42501', null, 'anon: votes를 읽을 수 없다');
select throws_ok($$select 1 from public.skips$$, '42501', null, 'anon: skips를 읽을 수 없다');
select throws_ok($$select 1 from public.opinions$$, '42501', null, 'anon: opinions를 읽을 수 없다');

-- 제약 (PRD 11.1) ---------------------------------------------------------------
-- RLS를 통과하는 작성자 A로 넣어, 제약만 거절 이유가 되게 합니다.
set local role authenticated;
select set_config('request.jwt.claims', '{"sub":"11111111-1111-1111-1111-111111111111","role":"authenticated"}', true);
select throws_ok($$insert into public.questions (title, interests) values ('네글자다', '{음식}')$$,
  '23514', null, 'constraint: title 4자는 거절된다');
select throws_ok($$insert into public.questions (title, interests) values (repeat('가', 81), '{음식}')$$,
  '23514', null, 'constraint: title 81자는 거절된다');
select throws_ok($$insert into public.questions (title, interests) values ('관심사 없음', '{}')$$,
  '23514', null, 'constraint: interests 0개는 거절된다');
select throws_ok($$insert into public.questions (title, interests) values ('관심사 셋', '{음식,게임,기술}')$$,
  '23514', null, 'constraint: interests 3개는 거절된다');
select throws_ok(
  $$insert into public.options (question_id, position, label, direction)
    values ('a0000000-0000-0000-0000-000000000001', 5, '다섯째', 'DOWN')$$,
  '23514', null, 'constraint: position 5는 거절된다');
select throws_ok(
  $$insert into public.options (question_id, position, label, direction)
    values ('a0000000-0000-0000-0000-000000000001', 1, '중복', 'UP')$$,
  '23505', null, 'constraint: (question_id, position) 중복은 거절된다');
select throws_ok(
  $$insert into public.options (question_id, position, label, direction)
    values ('a0000000-0000-0000-0000-000000000001', 3, '북쪽', 'NORTH')$$,
  '23514', null, 'constraint: direction은 LEFT·RIGHT·UP·DOWN만 허용된다');
select throws_ok(
  $$insert into public.votes (question_id, option_id)
    values ('b0000000-0000-0000-0000-000000000001', 'b0000000-0000-0000-0000-000000000012')$$,
  '23505', null, 'constraint: 같은 질문에 두 번 투표할 수 없다');
select throws_ok(
  $$insert into public.skips (question_id) values ('b0000000-0000-0000-0000-000000000001')$$,
  '23505', null, 'constraint: 같은 질문을 두 번 건너뛸 수 없다');
select throws_ok(
  $$insert into public.opinions (question_id, body, is_anonymous)
    values ('b0000000-0000-0000-0000-000000000001', '', true)$$,
  '23514', null, 'constraint: body 0자는 거절된다');
select throws_ok(
  $$insert into public.opinions (question_id, body, is_anonymous)
    values ('b0000000-0000-0000-0000-000000000001', repeat('의', 301), true)$$,
  '23514', null, 'constraint: body 301자는 거절된다');
select throws_ok(
  $$insert into public.votes (question_id, option_id)
    values ('a0000000-0000-0000-0000-000000000001', 'b0000000-0000-0000-0000-000000000011')$$,
  '23503', null, 'constraint: 투표의 option_id는 같은 질문의 선택지여야 한다');
select throws_ok(
  $$insert into public.opinions (question_id, option_id, body, is_anonymous)
    values ('a0000000-0000-0000-0000-000000000001', 'b0000000-0000-0000-0000-000000000011', '엉뚱한 선택지', true)$$,
  '23503', null, 'constraint: 의견의 option_id는 같은 질문의 선택지여야 한다');

-- 질문당 선택지 2개 이상: 커밋 시점 검사를 SET CONSTRAINTS로 앞당겨 확인합니다.
-- 이 뒤로는 검사가 즉시 실행되므로 이 두 테스트를 마지막에 둡니다.
select throws_ok(
  $t$do $d$ begin
    insert into public.questions (id, title, interests)
      values ('c0000000-0000-0000-0000-000000000001', '선택지 하나', '{여행}');
    insert into public.options (question_id, position, label, direction)
      values ('c0000000-0000-0000-0000-000000000001', 1, '혼자', 'LEFT');
    set constraints public.questions_min_two_options immediate;
  end $d$$t$,
  '23514', null, 'constraint: 선택지가 1개인 질문은 커밋할 수 없다');
select lives_ok(
  $t$do $d$ begin
    insert into public.questions (id, title, interests)
      values ('d0000000-0000-0000-0000-000000000001', '선택지 둘', '{여행}');
    insert into public.options (question_id, position, label, direction) values
      ('d0000000-0000-0000-0000-000000000001', 1, '산', 'LEFT'),
      ('d0000000-0000-0000-0000-000000000001', 2, '바다', 'RIGHT');
    set constraints public.questions_min_two_options immediate;
  end $d$$t$,
  'constraint: 선택지가 2개인 질문은 커밋할 수 있다');

select * from finish();
rollback;
