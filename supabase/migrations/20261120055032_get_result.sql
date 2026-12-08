-- PRD 2.2, 9장, 11.3: get_result(question_id). 담당: 이동현 (#7)
--
-- security definer입니다. 남의 votes·opinions를 세어야 하므로 RLS를 넘어서 읽습니다.
-- 그래서 AGENTS.md 5.4의 세 가지를 모두 적용합니다.
--   1. 함수 안에서 auth.uid()로 호출자를 확인합니다.
--   2. search_path를 ''로 둡니다.
--   3. 실행 권한은 authenticated에만 줍니다.
-- 돌려주는 값 (앱의 ResultAccess):
--   질문 없음  → null
--   권한 없음  → {"locked": true, "question": {...}}
--   권한 있음  → {"locked": false, "question": {...}, "counts": [...], "participant_count", "my_option_id", "opinion_count"}
-- question은 questions 행에 options(position 순)를 붙인 값입니다. 표 수·의견 내용·작성자는 잠김에서 돌려주지 않습니다.

create function public.get_result(question_id uuid)
returns jsonb
language plpgsql
stable
security definer
set search_path = ''
as $$
declare
  caller uuid := auth.uid();
  q public.questions;
  my_option uuid;
  question_json jsonb;
begin
  if caller is null then
    raise exception '로그인이 필요합니다' using errcode = '42501';
  end if;

  select * into q from public.questions where id = get_result.question_id;
  if not found then
    return null;
  end if;

  question_json := to_jsonb(q) || jsonb_build_object(
    'options',
    (select coalesce(jsonb_agg(to_jsonb(o) order by o.position), '[]'::jsonb)
     from public.options o where o.question_id = q.id)
  );

  select v.option_id into my_option
  from public.votes v
  where v.question_id = q.id and v.user_id = caller;

  -- PRD 2.2: 투표한 사람과 작성자만 결과를 봅니다. 권한이 없으면 오류 대신 잠김을 돌려줍니다.
  if my_option is null and q.author_id <> caller then
    return jsonb_build_object('locked', true, 'question', question_json);
  end if;

  return jsonb_build_object(
    'locked', false,
    'question', question_json,
    'counts', (
      select coalesce(jsonb_agg(jsonb_build_object('option_id', o.id, 'count', coalesce(c.n, 0)) order by o.position), '[]'::jsonb)
      from public.options o
      left join (
        select v.option_id, count(*) as n
        from public.votes v
        where v.question_id = q.id
        group by v.option_id
      ) c on c.option_id = o.id
      where o.question_id = q.id
    ),
    'participant_count', (select count(*) from public.votes v where v.question_id = q.id),
    'my_option_id', my_option,
    'opinion_count', (select count(*) from public.opinions op where op.question_id = q.id)
  );
end;
$$;

revoke all on function public.get_result(uuid) from public, anon;
grant execute on function public.get_result(uuid) to authenticated;
