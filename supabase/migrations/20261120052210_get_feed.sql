-- PRD 5.3, 11.3: get_feed(limit, exclude_ids, focus_question_id). 담당: 이동현 (#6)
--
-- security invoker입니다. RLS에 따라 호출자 본인의 votes·skips·profiles만 보입니다.
-- 반환 타입이 public.questions이므로 앱은 `*, options(*)`로 선택지를 함께 받습니다.

create function public.get_feed(
  "limit" integer default 20,
  exclude_ids uuid[] default '{}',
  focus_question_id uuid default null
)
returns setof public.questions
language sql
stable
security invoker
set search_path = ''
as $$
  select q.*
  from public.questions q
  where q.author_id <> (select auth.uid())                        -- 내 질문 제외 (D2)
    and not exists (
      select 1 from public.votes v
      where v.question_id = q.id and v.user_id = (select auth.uid())
    )
    and not exists (
      select 1 from public.skips s
      where s.question_id = q.id and s.user_id = (select auth.uid())
    )
    and q.id <> all (coalesce(get_feed.exclude_ids, '{}'))
  order by
    -- focus_question_id는 exclude_ids가 비어 있을 때(첫 묶음)만 맨 앞에 둡니다.
    (
      get_feed.focus_question_id is not null
      and cardinality(coalesce(get_feed.exclude_ids, '{}')) = 0
      and q.id = get_feed.focus_question_id
    ) desc,
    -- 내 관심사와 겹치는 태그 수가 많은 순 (D3: 겹치지 않아도 나옵니다)
    cardinality(array(
      select unnest(q.interests)
      intersect
      select unnest(p.interests) from public.profiles p where p.id = (select auth.uid())
    )) desc,
    -- 겹치는 수가 같으면 최신순
    q.created_at desc,
    q.id
  limit greatest(coalesce(get_feed."limit", 20), 0);
$$;

-- Supabase가 새 함수에 자동으로 주는 실행 권한을 회수하고 로그인한 사용자에게만 줍니다.
revoke all on function public.get_feed(integer, uuid[], uuid) from public, anon;
grant execute on function public.get_feed(integer, uuid[], uuid) to authenticated;
