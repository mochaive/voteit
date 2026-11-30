-- PRD 6장, 11.3: create_question(title, interests, options). 담당: 정근주 (#9)
--
-- security invoker입니다. 호출자의 권한과 RLS(questions_insert_author, options_insert_author)로 저장합니다.
-- 질문과 선택지를 한 함수(= 한 트랜잭션) 안에서 넣으므로, 질문만 저장되고 선택지가 빠지는 일이 없습니다 (PRD 6.4).
-- 선택지 방향은 PRD 2.1 규칙(입력 순서대로 LEFT, RIGHT, UP, DOWN)으로 정합니다.
-- 길이 조건은 PRD 6.3과 같습니다: 질문 5~80자(테이블 check), 선택지 2~4개, 선택지마다 1~20자, 선택지 중복 없음.
-- 돌려주는 값: 새 질문의 id.

create function public.create_question(title text, interests text[], options text[])
returns uuid
language plpgsql
set search_path = ''
as $$
declare
  caller uuid := auth.uid();
  directions text[] := array['LEFT', 'RIGHT', 'UP', 'DOWN'];
  option_count integer := coalesce(cardinality(create_question.options), 0);
  new_id uuid;
begin
  if caller is null then
    raise exception '로그인이 필요합니다' using errcode = '42501';
  end if;

  if option_count not between 2 and 4 then
    raise exception '선택지는 2~4개여야 합니다' using errcode = 'check_violation';
  end if;

  if exists (
    select 1 from unnest(create_question.options) as o(label)
    where o.label is null or char_length(btrim(o.label)) not between 1 and 20
  ) then
    raise exception '선택지는 1~20자여야 합니다' using errcode = 'check_violation';
  end if;

  if (select count(distinct btrim(o.label)) from unnest(create_question.options) as o(label)) <> option_count then
    raise exception '같은 선택지가 있습니다' using errcode = 'check_violation';
  end if;

  insert into public.questions (author_id, title, interests)
  values (caller, btrim(create_question.title), create_question.interests)
  returning id into new_id;

  insert into public.options (question_id, position, label, direction)
  select new_id, o.position, btrim(o.label), directions[o.position::integer]
  from unnest(create_question.options) with ordinality as o(label, position);

  return new_id;
end;
$$;

revoke all on function public.create_question(text, text[], text[]) from public, anon;
grant execute on function public.create_question(text, text[], text[]) to authenticated;
