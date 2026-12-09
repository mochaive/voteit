-- get_voter_stats (VOT-31)를 확인합니다. 실행: supabase test db
-- 사용자 1 = 투표자 B, 39 = 작성자, 40 = 투표하지 않은 사용자.
-- 질문 1 = 집계, 2 = 소수 그룹 합 5, 3 = 합 4, 4 = 합 1, 5 = 투표 없음, 6 = 투표 시점 값.
begin;
create extension if not exists pgtap with schema extensions;
select plan(20);

insert into auth.users (id, email)
select ('e3100000-0000-0000-0000-' || lpad(i::text, 12, '0'))::uuid, 'stats' || i || '@voteit.test'
from generate_series(1, 45) as u(i);

update public.profiles p
set nickname = 'private-voter-' || i,
    birth_year = extract(year from now())::integer - case
      when i <= 5 then 19 when i <= 10 then 20 when i <= 15 then 29
      when i <= 20 then 30 when i <= 25 then 39 when i <= 30 or i >= 36 then 40 end,
    gender = case when i <= 5 or i >= 16 then 'male'
                  when i <= 9 then 'female' when i = 10 then 'undisclosed' end,
    country = case when i <= 6 then 'US' when i <= 11 then 'CA' when i <= 16 then 'FR'
                   when i <= 21 then 'JP' when i <= 26 then 'KR' when i <= 31 then 'ZA'
                   when i <= 33 then 'AU' end
from generate_series(1, 38) as u(i)
where p.id = ('e3100000-0000-0000-0000-' || lpad(i::text, 12, '0'))::uuid;

insert into public.questions (id, author_id, title, interests)
select ('e3200000-0000-0000-0000-00000000000' || n)::uuid,
  'e3100000-0000-0000-0000-000000000039', '인구통계 확인 질문 ' || n, '{음식}'
from generate_series(1, 6) as q(n);

insert into public.options (id, question_id, position, label, direction)
select ('e3200000-0000-0000-000' || pos || '-00000000000' || n)::uuid,
  ('e3200000-0000-0000-0000-00000000000' || n)::uuid, pos, label, direction
from generate_series(1, 6) as q(n)
cross join (values (3, '둘 다', 'UP'), (1, '밥', 'LEFT'), (2, '면', 'RIGHT')) as o(pos, label, direction);

insert into public.votes (user_id, question_id, option_id)
select ('e3100000-0000-0000-0000-' || lpad(i::text, 12, '0'))::uuid,
  ('e3200000-0000-0000-0000-00000000000' || n)::uuid,
  ('e3200000-0000-0000-000' || (2 - i % 2) || '-00000000000' || n)::uuid
from (values (1, 38), (2, 10), (3, 9), (4, 10)) as q(n, voters)
cross join lateral generate_series(1, voters) as u(i)
where n <> 4 or i not between 6 and 9;

insert into public.votes (user_id, question_id, option_id)
select ('e3100000-0000-0000-0000-' || lpad(i::text, 12, '0'))::uuid,
  'e3200000-0000-0000-0000-000000000006', 'e3200000-0000-0000-0001-000000000006'
from generate_series(42, 45) as u(i);

-- 다른 계정 B로 로그인: 본인 프로필은 보지만, RPC는 개인 데이터 없이 모두의 표를 집계합니다.
set local role authenticated;
select set_config('request.jwt.claims', '{"sub":"e3100000-0000-0000-0000-000000000001","role":"authenticated"}', true);
select is(public.get_voter_stats('e3200000-0000-0000-0000-000000000001') -> 'locked', 'false'::jsonb,
  'voter B: 투표자는 집계를 볼 수 있다');
select is(array(
    select d ->> 'dimension' from jsonb_array_elements(
      public.get_voter_stats('e3200000-0000-0000-0000-000000000001') -> 'dimensions') d
  ), array['age', 'gender', 'country'], 'dimensions: 연령, 성별, 국가 순으로 반환한다');
select is(array(
    select (g ->> 'key') || ':' || (g ->> 'participant_count')
    from jsonb_array_elements(public.get_voter_stats('e3200000-0000-0000-0000-000000000001') #> '{dimensions,0,groups}') g
  ), array['teens_or_under:5', '20s:10', '30s:10', '40s_plus:8', 'unknown:5'],
  'age: 19/20, 29/30, 39/40 경계와 미입력 그룹을 정확히 집계한다');
select is(public.get_voter_stats('e3200000-0000-0000-0000-000000000001') #> '{dimensions,0,groups,0,counts}',
  '[{"option_id":"e3200000-0000-0000-0001-000000000001","count":3},
    {"option_id":"e3200000-0000-0000-0002-000000000001","count":2},
    {"option_id":"e3200000-0000-0000-0003-000000000001","count":0}]'::jsonb,
  'options: 표가 없는 선택지도 position 순으로 0표를 반환한다');
select is(array(
    select (g ->> 'key') || ':' || (g ->> 'participant_count')
    from jsonb_array_elements(public.get_voter_stats('e3200000-0000-0000-0000-000000000001') #> '{dimensions,2,groups}') g
  ), array['US:6', 'CA:5', 'FR:5', 'JP:5', 'KR:5', 'other:7', 'unknown:5'],
  'country: 참여 수 내림차순과 코드 오름차순으로 상위 5개, 나머지는 합산, 미입력은 별도');
select ok(public.get_voter_stats('e3200000-0000-0000-0000-000000000001')::text !~
    'e3100000-|private-voter-|"(id|user_id|birth_year|nickname|voter_birth_year|voter_gender|voter_country)"',
  'voter B: RPC 응답에 사용자 ID, 닉네임 또는 출생연도가 없다');
select results_eq(
  $$select id, birth_year, gender, country from public.profiles$$,
  $$values ('e3100000-0000-0000-0000-000000000001'::uuid, extract(year from now())::integer - 19, 'male'::text, 'US'::text)$$,
  'voter B: 직접 프로필을 조회해도 다른 계정의 정보는 보이지 않는다');

-- 합이 5 이상이면 소수 그룹의 이름만, 1~4이면 차원 전체를 숨깁니다.
select is((public.get_voter_stats('e3200000-0000-0000-0000-000000000002') #> '{dimensions,1,groups}') - 0,
  '[{"key":"female","suppressed":true},{"key":"undisclosed","suppressed":true}]'::jsonb,
  'suppression: 4명/1명 그룹은 이름만 반환하며, 빈 그룹은 생략한다 (합 5)');
select is(public.get_voter_stats('e3200000-0000-0000-0000-000000000003') #> '{dimensions,1}',
  '{"dimension":"gender","hidden":true,"groups":[]}'::jsonb,
  'hidden: 소수 그룹 인원 합 4이면 차원 전체를 숨긴다');
select is(public.get_voter_stats('e3200000-0000-0000-0000-000000000004') #> '{dimensions,1}',
  '{"dimension":"gender","hidden":true,"groups":[]}'::jsonb,
  'hidden: 소수 그룹 인원 합 1이어도 차원 전체를 숨긴다');

select set_config('request.jwt.claims', '{"sub":"e3100000-0000-0000-0000-000000000039","role":"authenticated"}', true);
select is(public.get_voter_stats('e3200000-0000-0000-0000-000000000005'),
  '{"locked":false,"dimensions":[{"dimension":"age","hidden":false,"groups":[]},
   {"dimension":"gender","hidden":false,"groups":[]},{"dimension":"country","hidden":false,"groups":[]}]}'::jsonb,
  'author: 투표하지 않은 작성자도 빈 집계를 볼 수 있다');

select set_config('request.jwt.claims', '{"sub":"e3100000-0000-0000-0000-000000000040","role":"authenticated"}', true);
select is(public.get_voter_stats('e3200000-0000-0000-0000-000000000001'), '{"locked":true}'::jsonb,
  'locked: 작성자가 아닌 미투표자는 잠김만 받는다');
select ok(public.get_voter_stats('e3200000-0000-0000-0000-000000000099') is null,
  'missing: 없는 질문은 null을 반환한다');

select set_config('request.jwt.claims', '', true);
select throws_ok($$select public.get_voter_stats('e3200000-0000-0000-0000-000000000001')$$,
  '42501', '로그인이 필요합니다', 'no session: 호출자를 확인할 수 없으면 거부한다');
set local role anon;
select throws_ok($$select public.get_voter_stats('e3200000-0000-0000-0000-000000000001')$$,
  '42501', 'permission denied for function get_voter_stats', 'anon: 실행 권한이 없다');

reset role;
select ok(
  (select prosecdef and proconfig @> array['search_path=""'] from pg_proc
   where oid = 'public.get_voter_stats(uuid)'::regprocedure),
  'definer: security definer이고 search_path가 빈 값이다');

-- 사용자 41이 프로필 없이 투표하고 나중에 값을 채워도 최초 투표 값은 바뀌지 않습니다.
set local role authenticated;
select set_config('request.jwt.claims', '{"sub":"e3100000-0000-0000-0000-000000000041","role":"authenticated"}', true);
insert into public.votes (question_id, option_id, voter_birth_year, voter_gender, voter_country)
values ('e3200000-0000-0000-0000-000000000006', 'e3200000-0000-0000-0001-000000000006', 2000, 'female', 'GB');
update public.profiles set birth_year = 2000, gender = 'male', country = 'KR'
where id = 'e3100000-0000-0000-0000-000000000041';
select results_eq(
  $$select birth_year, gender, country from public.profiles$$,
  $$values (2000, 'male'::text, 'KR'::text)$$,
  'snapshot: 투표 후 본인 프로필이 실제로 갱신된다');
select is(array(
    select (d ->> 'dimension') || ':' || (g ->> 'key') || ':' || (g ->> 'participant_count')
    from jsonb_array_elements(public.get_voter_stats('e3200000-0000-0000-0000-000000000006') -> 'dimensions') d
    cross join lateral jsonb_array_elements(d -> 'groups') g
  ), array['age:unknown:5', 'gender:unknown:5', 'country:unknown:5'],
  'snapshot: 입력한 투표 값과 이후 프로필 수정에 관계없이 투표 시점 미입력 값으로 집계한다');
select is_empty(
  $$select voter_birth_year, voter_gender, voter_country from public.votes
    where user_id = 'e3100000-0000-0000-0000-000000000001'$$,
  'votes RLS: 다른 계정의 투표 시점 프로필 값은 조회할 수 없다');

-- 프로필을 채운 뒤 같은 계정으로 새 질문에 투표하면 현재 프로필 값이 저장됩니다.
insert into public.votes (question_id, option_id)
values ('e3200000-0000-0000-0000-000000000005', 'e3200000-0000-0000-0001-000000000005');
select results_eq(
  $$select voter_birth_year, voter_gender, voter_country from public.votes
    where question_id = 'e3200000-0000-0000-0000-000000000005'$$,
  $$select birth_year, gender, country from public.profiles$$,
  'snapshot: 로그인한 투표자의 새 투표에 본인 프로필 값이 저장된다');

reset role;
select * from finish();
rollback;
