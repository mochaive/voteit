-- PRD 2.2, 2.3, 9.2, 11.3: list_opinions(question_id). 담당: 정근주 (#10)
--
-- security definer입니다. opinions의 RLS는 본인 행만 보여 주므로, 남의 의견을 읽으려면 RLS를 넘어서야 합니다.
-- 그래서 AGENTS.md 5.4의 세 가지를 모두 적용합니다.
--   1. 함수 안에서 auth.uid()로 호출자를 확인합니다.
--   2. search_path를 ''로 둡니다.
--   3. 실행 권한은 authenticated에만 줍니다.
-- 권한: 결과와 같습니다 (PRD 2.2). 그 질문에 투표한 사람 또는 질문 작성자만 목록을 받습니다.
--       권한이 없거나 질문이 없으면 빈 배열을 돌려줍니다.
-- 돌려주는 값 (앱의 List<Opinion>): 최신순, 최대 100개.
--   [{"id", "question_id", "option_id", "body", "is_anonymous", "created_at", "user_id", "nickname"}, ...]
--   익명 의견에는 "user_id"와 "nickname" 키가 아예 없습니다 (PRD 2.3).

create function public.list_opinions(question_id uuid)
returns jsonb
language plpgsql
stable
security definer
set search_path = ''
as $$
declare
  caller uuid := auth.uid();
  q public.questions;
begin
  if caller is null then
    raise exception '로그인이 필요합니다' using errcode = '42501';
  end if;

  select * into q from public.questions where id = list_opinions.question_id;
  if not found then
    return '[]'::jsonb;
  end if;

  -- PRD 2.2: 의견 목록은 결과와 같은 권한을 따릅니다.
  if q.author_id <> caller and not exists (
    select 1 from public.votes v where v.question_id = q.id and v.user_id = caller
  ) then
    return '[]'::jsonb;
  end if;

  return coalesce((
    select jsonb_agg(item order by item_created_at desc, item_id desc)
    from (
      select
        op.created_at as item_created_at,
        op.id as item_id,
        jsonb_build_object(
          'id', op.id,
          'question_id', op.question_id,
          'option_id', op.option_id,
          'body', op.body,
          'is_anonymous', op.is_anonymous,
          'created_at', op.created_at
        ) || case
          when op.is_anonymous then '{}'::jsonb
          else jsonb_build_object('user_id', op.user_id, 'nickname', p.nickname)
        end as item
      from public.opinions op
      join public.profiles p on p.id = op.user_id
      where op.question_id = q.id
      order by op.created_at desc, op.id desc
      limit 100
    ) latest
  ), '[]'::jsonb);
end;
$$;

revoke all on function public.list_opinions(uuid) from public, anon;
grant execute on function public.list_opinions(uuid) to authenticated;
