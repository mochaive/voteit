-- PRD 7장, 11.3: list_my_questions(). 담당: 정근주 (#11)
--
-- security definer입니다. 질문별 참여 수를 세려면 남의 votes를 읽어야 하므로 RLS를 넘어서 읽습니다.
-- 그래서 AGENTS.md 5.4의 세 가지를 모두 적용합니다.
--   1. 함수 안에서 auth.uid()로 호출자를 확인합니다. 호출자가 작성한 질문만 돌려줍니다.
--   2. search_path를 ''로 둡니다.
--   3. 실행 권한은 authenticated에만 줍니다.
-- 돌려주는 값 (앱의 List<MyQuestion>): 최신순.
--   [{"id", "title", "participant_count", "created_at"}, ...]
-- 표 수, 투표한 사람, 의견은 돌려주지 않습니다.

create function public.list_my_questions()
returns jsonb
language plpgsql
stable
security definer
set search_path = ''
as $$
declare
  caller uuid := auth.uid();
begin
  if caller is null then
    raise exception '로그인이 필요합니다' using errcode = '42501';
  end if;

  return coalesce((
    select jsonb_agg(
      jsonb_build_object(
        'id', q.id,
        'title', q.title,
        'participant_count', (select count(*) from public.votes v where v.question_id = q.id),
        'created_at', q.created_at
      )
      order by q.created_at desc, q.id desc
    )
    from public.questions q
    where q.author_id = caller
  ), '[]'::jsonb);
end;
$$;

revoke all on function public.list_my_questions() from public, anon;
grant execute on function public.list_my_questions() to authenticated;
